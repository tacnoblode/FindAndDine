package com.howellkeatingfonseca.findanddine.data.model

// One restaurant on the map screen: the place, the user's rating (null = unvisited) and
// how far it is from the user in kilometres.
data class MapSpot(
    val restaurant: Restaurant,
    val rating: Rating?,
    val distanceKm: Double
)
