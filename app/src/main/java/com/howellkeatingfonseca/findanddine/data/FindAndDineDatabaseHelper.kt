package com.howellkeatingfonseca.findanddine.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.RatingSortOption
import com.howellkeatingfonseca.findanddine.data.model.Restaurant

class FindAndDineDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "find_and_dine.db", null, 1) {

    // Called when the local database does not exist yet
    override fun onCreate(db: SQLiteDatabase) {
        // Creates a new table for the restaurants
        db.execSQL(
            """
            CREATE TABLE restaurants (
                id TEXT PRIMARY KEY,
                name TEXT,
                address TEXT,
                city TEXT,
                cuisine TEXT,
                latitude REAL,
                longitude REAL,
                hours TEXT,
                is_favourite INTEGER
            )
            """.trimIndent()
        )
        // Creates a new table for the ratings
        db.execSQL(
            """
            CREATE TABLE ratings (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                restaurant_id TEXT UNIQUE,
                stars INTEGER,
                visit_date INTEGER,
                note TEXT,
                personal_rank INTEGER
            )
            """.trimIndent()
        )
    }

    // Recreates the database when we upgrade
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS ratings")
        db.execSQL("DROP TABLE IF EXISTS restaurants")
        onCreate(db)
    }

    // Inserts a new row into restaurants table
    fun insertRestaurant(restaurant: Restaurant) {
        // Create the writeableDatabase instance
        val db = writableDatabase
        // Add all the columns values
        val values = ContentValues().apply {
            put("id", restaurant.id)
            put("name", restaurant.name)
            put("address", restaurant.address)
            put("city", restaurant.city)
            put("cuisine", restaurant.cuisine)
            put("latitude", restaurant.latitude)
            put("longitude", restaurant.longitude)
            put("hours", restaurant.hours)
            put("is_favourite", if (restaurant.isFavourite) 1 else 0)
        }
        // Inserts it into the table
        db.insert("restaurants", null, values)
        // Close the database connection
        db.close()
    }

    fun updateRestaurant(restaurant: Restaurant) {
        // Creates the instance of the writeableDatabase
        val db = writableDatabase
        // Adds all the column's values
        val values = ContentValues().apply {
            put("name", restaurant.name)
            put("address", restaurant.address)
            put("city", restaurant.city)
            put("cuisine", restaurant.cuisine)
            put("latitude", restaurant.latitude)
            put("longitude", restaurant.longitude)
            put("hours", restaurant.hours)
            put("is_favourite", if (restaurant.isFavourite) 1 else 0)
        }
        // Updates the restaurants row based on the id
        db.update(
            "restaurants",
            values,
            "id = ?",
            arrayOf(restaurant.id)
        )
        // Closes the database connection
        db.close()
    }

    fun getRestaurant(id: String): Restaurant? {
        // Creates the readable database instance
        val db = readableDatabase
        // Finds the first restaurant with the given restaurant ID
        val cursor = db.rawQuery("SELECT * FROM restaurants WHERE id = ?", arrayOf(id))
        val restaurant = if (cursor.moveToFirst()) readRestaurant(cursor, 0) else null

        // Disposes the cursor which was used to find the restaurant
        cursor.close()
        // Closes the database connection
        db.close()
        // Returns a nullable restaurant, if it was found or not
        return restaurant
    }

    fun getAllRestaurants(): List<Restaurant> {
        // Creates an empty list of restaurants
        val restaurants = mutableListOf<Restaurant>()
        val db = readableDatabase
        // Creates a cursor so we can iterate all the restaurants
        val cursor = db.rawQuery("SELECT * FROM restaurants ORDER BY name COLLATE NOCASE", null)
        while (cursor.moveToNext()) {
            // Moves to next if it exists, Stores the restaurant in the list
            restaurants.add(readRestaurant(cursor, 0))
        }
        // Disposes the cursor
        cursor.close()
        // Closes the database connection
        db.close()
        return restaurants
    }

    fun deleteRestaurant(id: String) {
        // Checks if a rating exists for a restaurant, then we clean it up by deleting it
        getRatingForRestaurant(id)?.let { deleteRating(it.id) }
        val db = writableDatabase
        db.delete("restaurants", "id = ?", arrayOf(id))
        db.close()
    }

    fun insertRating(restaurantId: String, stars: Int, visitDate: Long, note: String) {
        val db = writableDatabase

        // Counts how many ratings already exist, we want to determine the next available rank
        val cursor = db.rawQuery("SELECT COUNT(*) FROM ratings", null)
        cursor.moveToFirst()
        val rank = cursor.getInt(0) + 1
        cursor.close()

        // Put all the new rating information into its columns
        val values = ContentValues().apply {
            put("restaurant_id", restaurantId)
            put("stars", stars)
            put("visit_date", visitDate)
            put("note", note)
            put("personal_rank", rank) // The next available rating rank
        }
        // Insert the new rating row
        db.insert("ratings", null, values)
        db.close()
    }

    fun updateRating(id: Int, stars: Int, visitDate: Long, note: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("stars", stars)
            put("visit_date", visitDate)
            put("note", note)
        }
        db.update(
            "ratings",
            values,
            "id = ?",
            arrayOf(id.toString())
        )
        db.close()
    }

    // Returns the saved rating for a specific restaurant, null if you havent rated it yet
    fun getRatingForRestaurant(restaurantId: String): Rating? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM ratings WHERE restaurant_id = ?", arrayOf(restaurantId))
        val rating = if (cursor.moveToFirst()) readRating(cursor, 0) else null

        cursor.close()
        db.close()
        return rating
    }

    // Returns all the restaurants you have rated, and joins on their rating
    fun getRatedRestaurants(starsFilter: Int? = null, sortOption: RatingSortOption = RatingSortOption.PERSONAL_RANK): List<RatedRestaurant> {
        val ratedRestaurants = mutableListOf<RatedRestaurant>()
        val db = readableDatabase

        // Only filter by stars if one was provided
        val where = if (starsFilter != null) "WHERE ratings.stars = ?" else ""

        // Map the chosen rating filter to an SQL where clause
        val orderBy = when (sortOption) {
            RatingSortOption.PERSONAL_RANK -> "ratings.personal_rank"
            RatingSortOption.STARS_HIGH_TO_LOW -> "ratings.stars DESC, ratings.personal_rank"
            RatingSortOption.STARS_LOW_TO_HIGH -> "ratings.stars, ratings.personal_rank"
            RatingSortOption.NEWEST_VISIT -> "ratings.visit_date DESC, ratings.personal_rank"
            RatingSortOption.OLDEST_VISIT -> "ratings.visit_date, ratings.personal_rank"
            RatingSortOption.NAME -> "restaurants.name COLLATE NOCASE, ratings.personal_rank"
        }

        // Create the actual query, and join the rating to the restaurants
        val cursor = db.rawQuery(
            """
            SELECT restaurants.*, ratings.* FROM ratings
            INNER JOIN restaurants ON ratings.restaurant_id = restaurants.id
            $where
            ORDER BY $orderBy
            """.trimIndent(),
            starsFilter?.let { arrayOf(it.toString()) }
        )
        // Populate a rating restaurant entity for each restaurant
        while (cursor.moveToNext()) {
            ratedRestaurants.add(
                RatedRestaurant(
                    readRestaurant(cursor, 0),
                    readRating(cursor, 9)
                )
            )
        }
        cursor.close()
        db.close()
        return ratedRestaurants
    }

    // Moves a rating in the personal ranking, and shifts everything around it accordingly
    fun moveRating(id: Int, newRank: Int) {
        val db = writableDatabase

        // Fetch the current rank and the total number of rankings
        val cursor = db.rawQuery(
            "SELECT personal_rank, (SELECT COUNT(*) FROM ratings) FROM ratings WHERE id = ?",
            arrayOf(id.toString())
        )
        if (cursor.moveToFirst()) {
            val oldRank = cursor.getInt(0)
            // Clamp the new rank so it stays in between 1 and the total rating count
            val targetRank = newRank.coerceIn(1, cursor.getInt(1))
            if (targetRank < oldRank) {
                // Move up in ranking, push all the other rankings down
                db.execSQL(
                    "UPDATE ratings SET personal_rank = personal_rank + 1 WHERE personal_rank >= ? AND personal_rank < ?",
                    arrayOf(targetRank, oldRank)
                )
            } else if (targetRank > oldRank) {
                // Move down in ranking, so push all the other rankings up
                db.execSQL(
                    "UPDATE ratings SET personal_rank = personal_rank - 1 WHERE personal_rank > ? AND personal_rank <= ?",
                    arrayOf(oldRank, targetRank)
                )
            }
            // Update the actual row with the new rank position
            db.execSQL("UPDATE ratings SET personal_rank = ? WHERE id = ?", arrayOf(targetRank, id))
        }
        cursor.close()
        db.close()
    }

    // Deletes a rating and shifts all the lower ranked ones up by 1, fixes an issue where the rating would have gaps after deleting one
    fun deleteRating(id: Int) {
        val db = writableDatabase
        val cursor = db.rawQuery("SELECT personal_rank FROM ratings WHERE id = ?", arrayOf(id.toString()))
        if (cursor.moveToFirst()) {
            val rank = cursor.getInt(0)
            db.delete("ratings", "id = ?", arrayOf(id.toString()))
            db.execSQL(
                "UPDATE ratings SET personal_rank = personal_rank - 1 WHERE personal_rank > ?",
                arrayOf(rank)
            )
        }
        cursor.close()
        db.close()
    }

    // Helper method to read a restaurants entirely from SQL into an object, removes so much duplicated code
    private fun readRestaurant(cursor: Cursor, start: Int): Restaurant {
        return Restaurant(
            cursor.getString(start),
            cursor.getString(start + 1),
            cursor.getString(start + 2),
            cursor.getString(start + 3),
            cursor.getString(start + 4),
            cursor.getDouble(start + 5),
            cursor.getDouble(start + 6),
            cursor.getString(start + 7),
            cursor.getInt(start + 8) == 1
        )
    }

    // Helper method to read a rating entirely from SQL into an object, removes so much duplicated code once again
    private fun readRating(cursor: Cursor, start: Int): Rating {
        return Rating(
            cursor.getInt(start),
            cursor.getString(start + 1),
            cursor.getInt(start + 2),
            cursor.getLong(start + 3),
            cursor.getString(start + 4),
            cursor.getInt(start + 5)
        )
    }
}
