package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.RatingSortOption

class RatingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dbHelper = FindAndDineDatabaseHelper(application)

    // The available star ratings, dynamic so we dont have to change it anywhere else besides the Ratings class
    val starsFilterOptions = (Rating.MIN_STARS..Rating.MAX_STARS).toList()
    val sortOptions = RatingSortOption.entries

    // The visible restaurants after the filtering and sorting
    var ratedRestaurants by mutableStateOf<List<RatedRestaurant>>(emptyList())
        private set

    // Total count of all ratings, not filtered ratings
    var totalRatings by mutableIntStateOf(0)
        private set

    // For the star selection filtering
    var starsFilter by mutableStateOf<Int?>(null)
        private set

    // For the sorting filtering, default to personal ranking
    var sortOption by mutableStateOf(RatingSortOption.PERSONAL_RANK)
        private set

    // Selected rating to delete once the confirmation dialog box is open
    var ratingToDelete by mutableStateOf<RatedRestaurant?>(null)

    // Makes sure the user doesnt try to reorder while filtering, causing a bug
    val canReorder: Boolean
        get() = sortOption == RatingSortOption.PERSONAL_RANK && starsFilter == null

    // Refreshes the filtered restaurants and the total rating count
    fun loadRatings() {
        ratedRestaurants = dbHelper.getRatedRestaurants(starsFilter, sortOption)
        totalRatings = dbHelper.getRatedRestaurants().size
    }

    // Updates the star filter, and then reloads the ratings with the new filter
    fun onStarsFilterChange(stars: Int?) {
        if (stars != null && stars !in Rating.MIN_STARS..Rating.MAX_STARS) return
        starsFilter = stars
        loadRatings()
    }

    // Updates the sorting option, and then reloads the ratings with the new sorting
    fun onSortOptionChange(option: RatingSortOption) {
        sortOption = option
        loadRatings()
    }

    // Method that actually calls the db to reorder the rating
    fun moveRating(id: Int, newRank: Int) {
        if (!canReorder) return
        dbHelper.moveRating(id, newRank)
        loadRatings()
    }

    // Shifts a rating up by 1
    fun moveUp(id: Int) {
        val rating = ratedRestaurants.find { it.rating.id == id }?.rating ?: return
        if (rating.rank > 1) moveRating(id, rating.rank - 1)
    }

    // Shifts a rating down by 1
    fun moveDown(id: Int) {
        val rating = ratedRestaurants.find { it.rating.id == id }?.rating ?: return
        if (rating.rank < ratedRestaurants.size) moveRating(id, rating.rank + 1)
    }

    // Deletes the rating from SQLite, removes the deletion state, and reloads the ratings
    fun deleteRating(id: Int) {
        dbHelper.deleteRating(id)
        ratingToDelete = null
        loadRatings()
    }
}
