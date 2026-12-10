package com.howellkeatingfonseca.findanddine.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.data.FirestoreDataSource
import com.howellkeatingfonseca.findanddine.data.PlacesDataSource
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import com.howellkeatingfonseca.findanddine.data.model.ValidationResult
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class RestaurantDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val dbHelper = FindAndDineDatabaseHelper(application)
    private val placesDataSource = PlacesDataSource(application)
    private val firestoreDataSource = FirestoreDataSource()

    // In memory restaurant data list
    var restaurant by mutableStateOf<Restaurant?>(null)
        private set

    var rating by mutableStateOf<Rating?>(null)
        private set

    // Loading status when falling back to the google places api
    var isLoading by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    // Fields for the add/edit rating screen
    var stars by mutableIntStateOf(0)
        private set

    var visitDate by mutableLongStateOf(System.currentTimeMillis())
        private set

    var note by mutableStateOf("")
        private set

    // String resource of the error message index
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    // TOggle for showing the delete confirmation
    var showDeleteDialog by mutableStateOf(false)

    // Helper method to check if the user is editing a rating
    val isEditing: Boolean
        get() = rating != null

    // Loads a restaurant and its saved ratings to memory, falls back to Google Places API if its not cached
    fun loadRestaurant(restaurantId: String) {
        rating = dbHelper.getRatingForRestaurant(restaurantId)
        resetForm()

        // Check if the restaurant is already loaded into the local db
        val savedRestaurant = dbHelper.getRestaurant(restaurantId)
        if (savedRestaurant != null) {
            restaurant = savedRestaurant
            return
        }

        // Fetch the restaurant data from google places if not found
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

    // Updates the star counter for when updating or creating a rating
    fun onStarsChange(newStars: Int) {
        // Ensures that u cant send invalid star values
        if (newStars !in Rating.MIN_STARS..Rating.MAX_STARS) return
        stars = newStars
    }

    // Helper method that converts the UTC time into the device's local timezone
    fun onVisitDatePicked(pickedMillis: Long) {
        val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        picked.timeInMillis = pickedMillis

        val localDate = Calendar.getInstance()
        localDate.clear()
        localDate.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
        visitDate = localDate.timeInMillis
    }

    // Helper method to convert back to the UTC time zone so we can send it to the calendar component
    fun visitDateForPicker(): Long {
        val localDate = Calendar.getInstance()
        localDate.timeInMillis = visitDate

        val picker = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        picker.clear()
        picker.set(localDate.get(Calendar.YEAR), localDate.get(Calendar.MONTH), localDate.get(Calendar.DAY_OF_MONTH))
        return picker.timeInMillis
    }

    // Updates the review note
    fun onNoteChange(newNote: String) {
        note = newNote
    }

    // Runs the validation for the rating, shows the first error if it exists
    fun saveRating(): Boolean {
        val currentRestaurant = restaurant ?: return false
        errorMessage = null

        val validations = listOf(
            validateStars(stars),
            validateVisitDate(visitDate),
            validateNote(note)
        )

        val firstError = validations.firstOrNull { it is ValidationResult.Error }

        if (firstError is ValidationResult.Error) {
            errorMessage = firstError.messageId
            return false
        }

        // Make sure the restaurant exists in SQLite before saving a rating
        if (dbHelper.getRestaurant(currentRestaurant.id) == null) {
            dbHelper.insertRestaurant(currentRestaurant)
        }

        // Upsert the rating, create if doesnt exist, update if it exists
        val currentRating = rating
        if (currentRating == null) {
            dbHelper.insertRating(currentRestaurant.id, stars, visitDate, note.trim())
        } else {
            dbHelper.updateRating(currentRating.id, stars, visitDate, note.trim())
        }

        // Reload the saved rating state
        rating = dbHelper.getRatingForRestaurant(currentRestaurant.id)
        firestoreDataSource.saveRatings(dbHelper.getRatedRestaurants())
        return true
    }

    // Delets a rating from SQLite
    fun deleteRating() {
        val currentRating = rating ?: return
        dbHelper.deleteRating(currentRating.id)
        firestoreDataSource.deleteRating(currentRating.restaurantId)
        firestoreDataSource.saveRatings(dbHelper.getRatedRestaurants())
        rating = null
        showDeleteDialog = false
        resetForm()
    }

    // Validates that the user inputted proper stars
    private fun validateStars(stars: Int) =
        if (stars !in Rating.MIN_STARS..Rating.MAX_STARS) ValidationResult.Error(R.string.error_missing_stars)
        else ValidationResult.Success

    // Validates that the visit date is in the past
    private fun validateVisitDate(visitDate: Long) =
        if (visitDate > System.currentTimeMillis()) ValidationResult.Error(R.string.error_future_visit_date)
        else ValidationResult.Success

    // Validates that the note is not too long
    private fun validateNote(note: String) =
        if (note.trim().length > Rating.MAX_NOTE_LENGTH) ValidationResult.Error(R.string.error_note_too_long)
        else ValidationResult.Success

    // Resets the form
    private fun resetForm() {
        stars = rating?.stars ?: 0
        visitDate = rating?.visitDate ?: System.currentTimeMillis()
        note = rating?.note ?: ""
        errorMessage = null
    }
}
