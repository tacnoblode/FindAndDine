package com.howellkeatingfonseca.findanddine.data.model

// One line of the search suggestions, e.g. "Waterloo" / "ON, Canada"
data class PlaceSuggestion(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String
)
