package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.data.PlacesDataSource
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.RatingValidation
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class RestaurantDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val dbHelper = FindAndDineDatabaseHelper(application)
    private val placesDataSource = PlacesDataSource(application)

    var restaurant by mutableStateOf<Restaurant?>(null)
        private set

    var rating by mutableStateOf<Rating?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    var stars by mutableIntStateOf(0)
        private set

    var visitDate by mutableLongStateOf(System.currentTimeMillis())
        private set

    var note by mutableStateOf("")
        private set

    var validation by mutableStateOf<RatingValidation>(RatingValidation.Valid)
        private set

    var showDeleteDialog by mutableStateOf(false)

    val isEditing: Boolean
        get() = rating != null

    fun loadRestaurant(restaurantId: String) {
        rating = dbHelper.getRatingForRestaurant(restaurantId)
        resetForm()

        val savedRestaurant = dbHelper.getRestaurant(restaurantId)
        if (savedRestaurant != null) {
            restaurant = savedRestaurant
            return
        }

        viewModelScope.launch {
            isLoading = true
            loadFailed = false
            placesDataSource.getRestaurantDetails(restaurantId)
                .onSuccess {
                    restaurant = it
                    loadFailed = it == null
                }
                .onFailure { loadFailed = true }
            isLoading = false
        }
    }

    fun onStarsChange(newStars: Int) {
        if (newStars !in Rating.MIN_STARS..Rating.MAX_STARS) return
        stars = newStars
        revalidate()
    }

    fun onVisitDatePicked(pickedMillis: Long) {
        val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        picked.timeInMillis = pickedMillis

        val localDate = Calendar.getInstance()
        localDate.clear()
        localDate.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
        visitDate = localDate.timeInMillis
        revalidate()
    }

    fun visitDateForPicker(): Long {
        val localDate = Calendar.getInstance()
        localDate.timeInMillis = visitDate

        val picker = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        picker.clear()
        picker.set(localDate.get(Calendar.YEAR), localDate.get(Calendar.MONTH), localDate.get(Calendar.DAY_OF_MONTH))
        return picker.timeInMillis
    }

    fun onNoteChange(newNote: String) {
        note = newNote
        revalidate()
    }

    fun validateRating(): RatingValidation {
        return when {
            stars !in Rating.MIN_STARS..Rating.MAX_STARS -> RatingValidation.MissingStars
            visitDate > System.currentTimeMillis() -> RatingValidation.FutureVisitDate
            note.trim().length > Rating.MAX_NOTE_LENGTH -> RatingValidation.NoteTooLong
            else -> RatingValidation.Valid
        }
    }

    fun saveRating(): Boolean {
        val currentRestaurant = restaurant ?: return false

        validation = validateRating()
        if (validation != RatingValidation.Valid) return false

        if (dbHelper.getRestaurant(currentRestaurant.id) == null) {
            dbHelper.insertRestaurant(currentRestaurant)
        }

        val currentRating = rating
        if (currentRating == null) {
            dbHelper.insertRating(currentRestaurant.id, stars, visitDate, note.trim())
        } else {
            dbHelper.updateRating(currentRating.id, stars, visitDate, note.trim())
        }

        rating = dbHelper.getRatingForRestaurant(currentRestaurant.id)
        return true
    }

    fun deleteRating() {
        val currentRating = rating ?: return
        dbHelper.deleteRating(currentRating.id)
        rating = null
        showDeleteDialog = false
        resetForm()
    }

    private fun revalidate() {
        if (validation != RatingValidation.Valid) {
            validation = validateRating()
        }
    }

    private fun resetForm() {
        stars = rating?.stars ?: 0
        visitDate = rating?.visitDate ?: System.currentTimeMillis()
        note = rating?.note ?: ""
        validation = RatingValidation.Valid
    }
}
