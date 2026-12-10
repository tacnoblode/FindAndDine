package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.data.FirestoreDataSource
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.RatingSortOption
import kotlinx.coroutines.launch

class RatingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dbHelper = FindAndDineDatabaseHelper(application)
    private val firestoreDataSource = FirestoreDataSource()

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

    // Restores the ratings
    init {
        restoreRatings()
    }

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
        firestoreDataSource.saveRatings(dbHelper.getRatedRestaurants())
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
        val ratedRestaurant = ratedRestaurants.find { it.rating.id == id } ?: return
        dbHelper.deleteRating(id)
        firestoreDataSource.deleteRating(ratedRestaurant.restaurant.id)
        firestoreDataSource.saveRatings(dbHelper.getRatedRestaurants())
        ratingToDelete = null
        loadRatings()
    }

    // Restores the ratings from Firestore after we clean the emulator
    fun restoreRatings() {
        // Check if the db is empty
        if (dbHelper.getRatedRestaurants().isNotEmpty()) return

        // Fetch all the ratings from Firestore
        viewModelScope.launch {
            firestoreDataSource.getRatings().onSuccess { cloudRatings ->
                for (ratedRestaurant in cloudRatings) {
                    val restaurant = ratedRestaurant.restaurant
                    val rating = ratedRestaurant.rating

                    // Checks if we need to insert the restaurant
                    if (dbHelper.getRestaurant(restaurant.id) == null) {
                        dbHelper.insertRestaurant(restaurant)
                    }
                    // Insert the rating after the restaurant check
                    dbHelper.insertRating(restaurant.id, rating.stars, rating.visitDate, rating.note)
                }
                // Reload all the ratings
                loadRatings()
            }
        }
    }
}
