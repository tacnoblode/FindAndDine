package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import android.location.Location
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.howellkeatingfonseca.findanddine.data.PlacesDataSource
import com.howellkeatingfonseca.findanddine.data.isOnline
import com.howellkeatingfonseca.findanddine.data.model.MapSpot
import com.howellkeatingfonseca.findanddine.data.model.PlaceSuggestion
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Used to calculate the distance between the user and a restaurant
private const val METERS_PER_KM = 1000.0
// Longest search text accepted (stops very long or pasted text)
private const val MAX_SEARCH_LENGTH = 60
// Suggestions start after this many letters, and after the user stops typing for a moment
private const val MIN_SUGGESTION_LENGTH = 2
private const val SUGGESTION_DELAY_MS = 300L
private const val MAX_SUGGESTIONS = 5
// Moving the pin less than this from the last search doesn't search again (saves requests)
private const val MIN_PIN_MOVE_METERS = 150.0
// How long to wait after the pin stops moving before searching again
private const val PIN_DELAY_MS = 1000L
// Used to set the default location of the map
private val DEFAULT_LOCATION = LatLng(43.4516, -80.4925)

// How the user's location was found, or why it wasn't
enum class LocationStatus {
    UNKNOWN,
    FOUND,
    PERMISSION_DENIED,
    UNAVAILABLE
}

// Why the last restaurant request failed
enum class LoadError {
    NONE,
    NO_NETWORK,
    FAILED
}

// Holds the state for the Map screen and loads the restaurants shown on it.
class MapViewModel(application: Application) : AndroidViewModel(application) {
    // Database: used to get ratings
    private val dbHelper = FindAndDineDatabaseHelper(application)
    // Places API: used to search for restaurants
    private val placesDataSource = PlacesDataSource(application)

    var searchText by mutableStateOf("")
        private set

    // The device location, or the default location if it can't be used
    var userLocation by mutableStateOf(DEFAULT_LOCATION)
        private set

    var locationStatus by mutableStateOf(LocationStatus.UNKNOWN)
        private set

    // True while the screen is waiting for the device location
    var isFindingLocation by mutableStateOf(false)
        private set

    // Where the device really is (null if we couldn't find it), shown as the "You" dot
    var deviceLocation by mutableStateOf<LatLng?>(null)
        private set

    // True once the user has moved the pin away from the location we found
    var pinMoved by mutableStateOf(false)
        private set

    var cameraTarget by mutableStateOf(DEFAULT_LOCATION)
        private set

    var spots by mutableStateOf<List<MapSpot>>(emptyList())
        private set

    // Place ID of the restaurant the user tapped
    var selectedId by mutableStateOf<String?>(null)
        private set

    // True while a Places request is running (shows the loading spinner)
    var isLoading by mutableStateOf(false)
        private set

    // True after the first request finishes, so "No restaurants found" isn't shown too early
    var hasLoadedOnce by mutableStateOf(false)
        private set

    // Why the last Places request failed, or NONE if it worked
    var loadError by mutableStateOf(LoadError.NONE)
        private set

    // Search suggestions shown under the search bar (cities, streets, restaurants...)
    var suggestions by mutableStateOf<List<PlaceSuggestion>>(emptyList())
        private set

    // Groups one typing session and the pick that ends it (needed by Google for billing)
    private var sessionToken = AutocompleteSessionToken.newInstance()
    private var suggestionJob: Job? = null

    // Where the list on screen was last searched, and the search waiting for the pin to settle
    private var lastSearchCenter: LatLng? = null
    private var pinJob: Job? = null

    // Called every time the user types: keeps the search text within the limit and
    // asks for new suggestions
    fun onSearchTextChange(text: String) {
        searchText = text.take(MAX_SEARCH_LENGTH)
        loadSuggestions()
    }

    private fun loadSuggestions() {
        suggestionJob?.cancel()
        val query = searchText.trim()
        if (query.length < MIN_SUGGESTION_LENGTH) {
            suggestions = emptyList()
            return
        }

        suggestionJob = viewModelScope.launch {
            // Wait a moment, so typing quickly doesn't send a request for every letter
            delay(SUGGESTION_DELAY_MS)
            if (!isOnline(getApplication<Application>())) {
                suggestions = emptyList()
                return@launch
            }
            placesDataSource
                .getSuggestions(query, userLocation.latitude, userLocation.longitude, sessionToken)
                .onSuccess { suggestions = it.take(MAX_SUGGESTIONS) }
                .onFailure { suggestions = emptyList() }
        }
    }

    // The user tapped a suggestion: move the pin there and show the restaurants around it
    fun selectSuggestion(suggestion: PlaceSuggestion) {
        pinJob?.cancel()
        suggestionJob?.cancel()
        suggestions = emptyList()
        // Empty text, so later pin moves load the nearby restaurants instead of searching
        // for the place name again
        searchText = ""

        viewModelScope.launch {
            isLoading = true
            loadError = LoadError.NONE
            val result = placesDataSource.getPlaceLocation(suggestion.placeId, sessionToken)
            // The session ends with the pick, so the next typing starts a new one
            sessionToken = AutocompleteSessionToken.newInstance()

            val location = result.getOrNull()
            if (location != null) {
                userLocation = location
                pinMoved = true
                loadNearby()
            } else {
                loadError = if (isOnline(getApplication<Application>())) {
                    LoadError.FAILED
                } else {
                    LoadError.NO_NETWORK
                }
                isLoading = false
            }
        }
    }

    // The screen calls this when it starts looking for the device location
    fun startFindingLocation() {
        isFindingLocation = true
    }

    // The screen calls one of these two once it knows if it has a location.
    fun useLocation(location: LatLng) {
        pinJob?.cancel()
        userLocation = location
        deviceLocation = location
        pinMoved = false
        locationStatus = LocationStatus.FOUND
        isFindingLocation = false
        loadNearby()
    }

    // Fallback: the location can't be used, so look around the default location instead
    fun useDefaultLocation(reason: LocationStatus) {
        pinJob?.cancel()
        userLocation = DEFAULT_LOCATION
        deviceLocation = null
        pinMoved = false
        locationStatus = reason
        isFindingLocation = false
        loadNearby()
    }

    // The pin moved (the map was dragged or long-pressed): look around the new spot instead.
    // To save requests, it waits for the pin to stop moving, and it skips tiny moves.
    // search() keeps the current search text, or loads the nearby restaurants if it is empty.
    fun movePin(location: LatLng) {
        pinJob?.cancel()
        // The pin is no longer on the selected restaurant
        selectedId = null
        userLocation = location
        cameraTarget = location

        pinJob = viewModelScope.launch {
            delay(PIN_DELAY_MS)
            val last = lastSearchCenter
            if (last != null && metersBetween(last, location) < MIN_PIN_MOVE_METERS) {
                return@launch
            }
            pinMoved = true
            search()
        }
    }

    // Restaurants around the user
    fun loadNearby() {
        runRequest(recenter = false) {
            placesDataSource.searchNearbyRestaurants(userLocation.latitude, userLocation.longitude)
        }
    }

    // Search for restaurants by name
    fun search() {
        suggestionJob?.cancel()
        suggestions = emptyList()
        val query = searchText.trim()

        if (query.isEmpty()) {
            loadNearby()
            return
        }
        runRequest(recenter = true) {
            placesDataSource.searchRestaurantsByText(query, userLocation.latitude, userLocation.longitude)
        }
    }

    // Runs a Places request in the background and updates the loading and error state.
    // Runs in the background so the screen doesn't freeze while waiting for Google.
    private fun runRequest(recenter: Boolean, request: suspend () -> Result<List<Restaurant>>) {
        viewModelScope.launch {
            val center = userLocation
            isLoading = true
            loadError = LoadError.NONE
            if (!isOnline(getApplication<Application>())) {
                loadError = LoadError.NO_NETWORK
            } else {
                request()
                    .onSuccess {
                        lastSearchCenter = center
                        showResults(it, recenter)
                    }
                    .onFailure {
                        // Written to Logcat (tag "MapViewModel") so the real reason can be read
                        Log.e("MapViewModel", "Places request failed", it)
                        // The connection may have dropped during the request
                        loadError = if (isOnline(getApplication<Application>())) {
                            LoadError.FAILED
                        } else {
                            LoadError.NO_NETWORK
                        }
                    }
            }
            isLoading = false
            hasLoadedOnce = true
        }
    }

    // Called when a marker or a list row is tapped: the pin moves to that restaurant and the
    // list reloads around it. The tapped restaurant stays highlighted.
    fun select(spot: MapSpot) {
        pinJob?.cancel()
        selectedId = spot.restaurant.id
        userLocation = LatLng(spot.restaurant.latitude, spot.restaurant.longitude)
        pinMoved = true
        // Move the map right away, without waiting for the new results
        cameraTarget = userLocation
        // Empty text, so the results match the list instead of an old search
        searchText = ""
        suggestions = emptyList()
        loadNearby()
    }

    // Ratings can change on other screens, so re-read them when the map is shown again
    fun refreshRatings() {
        spots = spots.map { it.copy(rating = dbHelper.getRatingForRestaurant(it.restaurant.id)) }
    }

    // Turns Places results into MapSpots (restaurant + rating + distance) and shows them.
    private fun showResults(restaurants: List<Restaurant>, recenter: Boolean) {
        spots = restaurants
            .map { restaurant ->
                MapSpot(
                    restaurant = restaurant,
                    rating = dbHelper.getRatingForRestaurant(restaurant.id),
                    distanceKm = kmFromUser(restaurant)
                )
            }
            .sortedBy { it.distanceKm }
        // Keep the tapped restaurant highlighted if it is still in the new results
        selectedId = selectedId?.takeIf { id -> restaurants.any { it.id == id } }

        // After a search, move the map to the results instead of staying on the user
        cameraTarget = if (recenter && restaurants.isNotEmpty()) {
            LatLng(
                restaurants.map { it.latitude }.average(),
                restaurants.map { it.longitude }.average()
            )
        } else {
            userLocation
        }
    }

    // Calculates the distance between two points in metres
    private fun metersBetween(from: LatLng, to: LatLng): Float {
        val result = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, result)
        return result[0]
    }

    // Calculates the distance between the user and a restaurant in kilometres
    private fun kmFromUser(restaurant: Restaurant): Double {
        val result = FloatArray(1)
        Location.distanceBetween(
            userLocation.latitude, userLocation.longitude,
            restaurant.latitude, restaurant.longitude,
            result
        )
        return result[0] / METERS_PER_KM
    }
}
