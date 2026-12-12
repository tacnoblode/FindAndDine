package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import android.location.Location
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.data.PlacesDataSource
import com.howellkeatingfonseca.findanddine.data.isOnline
import com.howellkeatingfonseca.findanddine.data.model.MapSpot
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import kotlinx.coroutines.launch

// Used to calculate the distance between the user and a restaurant
private const val METERS_PER_KM = 1000.0
// Longest search text accepted (stops very long or pasted text)
private const val MAX_SEARCH_LENGTH = 60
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

    // Called every time the user types: keeps the search text within the limit
    fun onSearchTextChange(text: String) {
        searchText = text.take(MAX_SEARCH_LENGTH)
    }

    // The screen calls this when it starts looking for the device location
    fun startFindingLocation() {
        isFindingLocation = true
    }

    // The screen calls one of these two once it knows if it has a location.
    fun useLocation(location: LatLng) {
        userLocation = location
        locationStatus = LocationStatus.FOUND
        isFindingLocation = false
        loadNearby()
    }

    // Fallback: the location can't be used, so look around the default location instead
    fun useDefaultLocation(reason: LocationStatus) {
        userLocation = DEFAULT_LOCATION
        locationStatus = reason
        isFindingLocation = false
        loadNearby()
    }

    // Restaurants around the user
    fun loadNearby() {
        runRequest(recenter = false) {
            placesDataSource.searchNearbyRestaurants(userLocation.latitude, userLocation.longitude)
        }
    }

    // Search for restaurants by name
    fun search() {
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
            isLoading = true
            loadError = LoadError.NONE
            if (!isOnline(getApplication<Application>())) {
                loadError = LoadError.NO_NETWORK
            } else {
                request()
                    .onSuccess { showResults(it, recenter) }
                    .onFailure {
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

    // Called when a marker or a list row is tapped: highlights it and moves the map to it
    fun select(spot: MapSpot) {
        selectedId = spot.restaurant.id
        cameraTarget = LatLng(spot.restaurant.latitude, spot.restaurant.longitude)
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
        selectedId = null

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
