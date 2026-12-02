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

    val starsFilterOptions = (Rating.MIN_STARS..Rating.MAX_STARS).toList()

    val sortOptions = RatingSortOption.entries

    var ratedRestaurants by mutableStateOf<List<RatedRestaurant>>(emptyList())
        private set

    var totalRatings by mutableIntStateOf(0)
        private set

    var starsFilter by mutableStateOf<Int?>(null)
        private set

    var sortOption by mutableStateOf(RatingSortOption.PERSONAL_RANK)
        private set

    var ratingToDelete by mutableStateOf<RatedRestaurant?>(null)

    val canReorder: Boolean
        get() = sortOption == RatingSortOption.PERSONAL_RANK && starsFilter == null

    fun loadRatings() {
        ratedRestaurants = dbHelper.getRatedRestaurants(starsFilter, sortOption)
        totalRatings = if (starsFilter == null) ratedRestaurants.size else dbHelper.getRatedRestaurants().size
    }

    fun onStarsFilterChange(stars: Int?) {
        if (stars != null && stars !in Rating.MIN_STARS..Rating.MAX_STARS) return
        starsFilter = stars
        loadRatings()
    }

    fun onSortOptionChange(option: RatingSortOption) {
        sortOption = option
        loadRatings()
    }

    fun moveRating(id: Int, newRank: Int) {
        if (!canReorder) return
        dbHelper.moveRating(id, newRank)
        loadRatings()
    }

    fun moveUp(id: Int) {
        val rating = ratedRestaurants.find { it.rating.id == id }?.rating ?: return
        if (rating.rank > 1) moveRating(id, rating.rank - 1)
    }

    fun moveDown(id: Int) {
        val rating = ratedRestaurants.find { it.rating.id == id }?.rating ?: return
        if (rating.rank < ratedRestaurants.size) moveRating(id, rating.rank + 1)
    }

    fun deleteRating(id: Int) {
        dbHelper.deleteRating(id)
        ratingToDelete = null
        loadRatings()
    }
}
