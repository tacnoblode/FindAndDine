package com.howellkeatingfonseca.findanddine.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import kotlinx.coroutines.tasks.await

// Syncs restaurant ratings to and from Firebase's Firestore
class FirestoreDataSource {
    // Gets a reference of the ratings collection in the Firestore
    private val ratings = FirebaseFirestore.getInstance().collection("ratings")

    // Upserts a rated restaurant, dont need to check if it exists or not which is nice
    fun saveRatings(ratedRestaurants: List<RatedRestaurant>) {
        for (ratedRestaurant in ratedRestaurants) {
            val restaurant = ratedRestaurant.restaurant
            val rating = ratedRestaurant.rating
            val data = hashMapOf(
                "name" to restaurant.name,
                "address" to restaurant.address,
                "city" to restaurant.city,
                "cuisine" to restaurant.cuisine,
                "latitude" to restaurant.latitude,
                "longitude" to restaurant.longitude,
                "hours" to restaurant.hours,
                "stars" to rating.stars,
                "visitDate" to rating.visitDate,
                "note" to rating.note,
                "rank" to rating.rank
            )
            ratings.document(restaurant.id).set(data)
        }
    }

    // Removes a rating by its restaurant id
    fun deleteRating(restaurantId: String) {
        ratings.document(restaurantId).delete()
    }

    // Fetches all ratings from firestore, and then sorts them by the rank
    suspend fun getRatings(): Result<List<RatedRestaurant>> = runCatching {
        val documents = ratings.get().await().documents
        documents.map { readRatedRestaurant(it) }.sortedBy { it.rating.rank }
    }

    // Helper method to convert the Firestore document back into its objects (Restaurant + Rating, then put them in a RatedRestaurant)
    private fun readRatedRestaurant(document: DocumentSnapshot): RatedRestaurant {
        val restaurant = Restaurant(
            id = document.id,
            name = document.getString("name") ?: "",
            address = document.getString("address") ?: "",
            city = document.getString("city"),
            cuisine = document.getString("cuisine"),
            latitude = document.getDouble("latitude") ?: 0.0,
            longitude = document.getDouble("longitude") ?: 0.0,
            hours = document.getString("hours")
        )
        val rating = Rating(
            restaurantId = document.id,
            stars = document.getLong("stars")?.toInt() ?: Rating.MIN_STARS,
            visitDate = document.getLong("visitDate") ?: 0L,
            note = document.getString("note") ?: "",
            rank = document.getLong("rank")?.toInt() ?: 0
        )
        return RatedRestaurant(restaurant, rating)
    }
}
