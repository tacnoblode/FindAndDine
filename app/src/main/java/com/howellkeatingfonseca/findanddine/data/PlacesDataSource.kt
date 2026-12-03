package com.howellkeatingfonseca.findanddine.data

import android.content.Context
import com.howellkeatingfonseca.findanddine.BuildConfig
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import com.google.android.libraries.places.api.net.SearchNearbyRequest
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import kotlinx.coroutines.tasks.await

class PlacesDataSource(context: Context) {

    private val placesClient: PlacesClient

    // Initialize the places client
    init {
        val appContext = context.applicationContext
        if (!Places.isInitialized()) Places.initializeWithNewPlacesApiEnabled(appContext,
            BuildConfig.MAPS_API_KEY)

        placesClient = Places.createClient(appContext)
    }


    suspend fun searchNearbyRestaurants(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = DEFAULT_RADIUS_METERS,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ) : Result<List<Restaurant>> = runCatching {
        val bounds = CircularBounds.newInstance(LatLng(latitude,longitude),radiusMeters)
        val request = SearchNearbyRequest.builder(bounds, RESTAURANT_FIELDS)
            .setIncludedTypes(listOf("restaurant"))
            .setMaxResultCount(maxResults)
            .build()

        val response = placesClient.searchNearby(request).await()
        response.places.mapNotNull {it.toRestaurant()}
    }

    suspend fun searchRestaurantsByText(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null,
        radiusMeters: Double = DEFAULT_RADIUS_METERS,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ) : Result<List<Restaurant>> = runCatching {
        val request = SearchByTextRequest.builder(query,RESTAURANT_FIELDS)
            .setIncludedType("restaurant")
            .setMaxResultCount(maxResults)

        // Only show results near the user if possible
        if (latitude != null && longitude != null) {
            request.locationBias =
                CircularBounds.newInstance(LatLng(latitude,longitude),radiusMeters)
        }

        val response = placesClient.searchByText(request.build()).await()
        response.places.mapNotNull {it.toRestaurant()}
    }

    suspend fun getRestaurantDetails(placeId: String) : Result<Restaurant?> = runCatching {
        val request = FetchPlaceRequest.newInstance(placeId,RESTAURANT_FIELDS)
        val response = placesClient.fetchPlace(request).await()
        response.place.toRestaurant()
    }


    // Maps Google Places API response places to our Restaurant objects
    internal fun Place.toRestaurant(): Restaurant? {
        val placeId = id ?: return null
        val coords = location ?: return null
        val city = addressComponents?.asList()
            ?.firstOrNull { component -> "locality" in component.types }
            ?.name
        val hoursText = openingHours?.weekdayText
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n")
        return Restaurant(
            id = placeId,
            name = displayName.orEmpty(),
            address = formattedAddress.orEmpty(),
            city = city,
            cuisine = primaryTypeDisplayName,
            latitude = coords.latitude,
            longitude = coords.longitude,
            hours = hoursText,
            isFavourite = false
        )
    }

    // Some internal parameters for the Places API
    companion object {
        private const val DEFAULT_RADIUS_METERS = 2000.0
        private const val DEFAULT_MAX_RESULTS = 20
        private val RESTAURANT_FIELDS = listOf(
            Place.Field.ID,
            Place.Field.DISPLAY_NAME,
            Place.Field.FORMATTED_ADDRESS,
            Place.Field.ADDRESS_COMPONENTS,
            Place.Field.PRIMARY_TYPE_DISPLAY_NAME,
            Place.Field.LOCATION,
            Place.Field.OPENING_HOURS
        )
    }
}