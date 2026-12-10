package com.howellkeatingfonseca.findanddine.data.model


// Relationship class, combines a restaurant with a rating
data class RatedRestaurant(
    val restaurant: Restaurant,
    val rating: Rating
)
