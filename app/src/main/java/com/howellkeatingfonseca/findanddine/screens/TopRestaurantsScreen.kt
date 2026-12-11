package com.howellkeatingfonseca.findanddine.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import com.howellkeatingfonseca.findanddine.ui.theme.FindAndDineTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


// Since the top 4 screen is just a shareable poster, it doesn't need its own full viewmodel

@Composable
fun TopRestaurantsScreen(
    topRestaurants: List<RatedRestaurant>,
    modifier: Modifier = Modifier,
    locationName: String? = null,
    dateText: String = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    },
    onBackClick: (() -> Unit)
) {
    // Required for the share button
    val context = LocalContext.current

    // Keep the top 4 only
    val topFour = remember(topRestaurants) { topRestaurants.take(4) }

    // Used for the 'The BEST Restaurants in (blank)' string at the top of the poster
    val resolvedLocation = locationName?.takeIf { it.isNotBlank() }
        ?: topFour.firstOrNull()?.restaurant?.city?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.top_restaurants_default_location)



    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 28.dp)
    ) {
        // The back button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }

            // The share button
            IconButton(
                onClick = {
                    val shareText = buildShareText(topFour,resolvedLocation,dateText)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent,null))
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.share)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // The actual poster content
        TopRestaurantsPoster(
            topRestaurants = topFour,
            locationName = resolvedLocation,
            dateText = dateText,
            modifier = Modifier.fillMaxWidth()
        )
    }

}

@Composable
fun TopRestaurantsPoster(
    modifier: Modifier = Modifier,
    topRestaurants: List<RatedRestaurant>,
    locationName: String,
    dateText: String,
) {

    Column(modifier = modifier) {
        // Wrap everything in a box so the Find & Dine logo can overlap the bottom-right corner part of the card
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 3.dp,
                        color = MaterialTheme.colorScheme.onBackground,
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.top_restaurants_header),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.onBackground)

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // If you don't have at least one restaurant rated, it shows a blank screen
                    if (topRestaurants.isEmpty()) {
                        Text(
                            text = stringResource(R.string.top_restaurants_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 48.dp)
                        )
                    } else {
                        // #1 Best Spot
                        BestRestaurantEntry(
                            ratedRestaurant = topRestaurants.first()
                        )

                        val runnersUp = topRestaurants.drop(1)
                        if (runnersUp.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                runnersUp.forEachIndexed { index, ratedRestaurant ->
                                    RunnerUpRestaurantEntry(
                                        rank = index + 2,
                                        ratedRestaurant = ratedRestaurant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Overlapping Find & Dine badge on the bottom-right border
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.findanddine),
                    contentDescription = stringResource(R.string.find_and_dine_logo),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.width(128.dp)
                )
            }
        }


        Spacer(
            modifier = modifier.height(16.dp)
        )
        Text(
            text = "Rated on Find & Dine, the food discovery & ranking app",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Light,
        )
    }
}

// The best restaurant card that takes up the whole screen
@Composable
private fun BestRestaurantEntry(
    ratedRestaurant: RatedRestaurant
) {
    val rating = ratedRestaurant.rating
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.rank_and_name, 1, ratedRestaurant.restaurant.name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        if (rating.note.isNotBlank()) {
            Text(
                text = stringResource(R.string.quoted_note, rating.note),
                style = MaterialTheme.typography.titleMedium,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        Text(
            text = starString(rating.stars),
            fontSize = 36.sp,
            letterSpacing = 4.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RunnerUpRestaurantEntry(
    rank: Int,
    ratedRestaurant: RatedRestaurant
) {
    val rating = ratedRestaurant.rating
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(R.string.rank_and_name, rank, ratedRestaurant.restaurant.name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (rating.note.isNotBlank()) {
            Text(
                text = stringResource(R.string.quoted_note, rating.note),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = starString(rating.stars),
            style = MaterialTheme.typography.titleMedium,
            letterSpacing = 2.sp
        )
    }
}

private fun starString(stars: Int): String {
    // Helper function to make a star rating with the filled & unfilled stars
    val clamped = stars.coerceIn(0, Rating.MAX_STARS)
    return "★".repeat(clamped) + "☆".repeat(Rating.MAX_STARS - clamped)
}


// Helper function to build out the top 4 screen but as text to share
private fun buildShareText(
    topRestaurants: List<RatedRestaurant>,
    locationName: String,
    dateText: String
): String = buildString {
    appendLine("The BEST Restaurants in $locationName ($dateText)")
    appendLine()
    topRestaurants.forEachIndexed { index, rated ->
        val rating = rated.rating
        appendLine("#${index + 1} ${rated.restaurant.name} — ${starString(rating.stars)}")
        if (rating.note.isNotBlank()) {
            appendLine("\"${rating.note}\"")
        }
        appendLine()
    }
    append("Rated on Find & Dine")
}


// Everything from here forward is just sample data for the preview





@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TopRestaurantsScreenPreview() {
    val sampleRestaurants = listOf(
        RatedRestaurant(
            restaurant = Restaurant(
                id = "1",
                name = "Lucky Noodle",
                address = "128 Oak Street",
                city = "Waterloo, Ontario",
                latitude = 0.0,
                longitude = 0.0
            ),
            rating = Rating(1, "1", 5, System.currentTimeMillis(), "I had the Lo Mein and it was fire", 1)
        ),
        RatedRestaurant(
            restaurant = Restaurant(
                id = "2",
                name = "Casa Taco",
                address = "45 King Street",
                city = "Waterloo, Ontario",
                latitude = 0.0,
                longitude = 0.0
            ),
            rating = Rating(2, "2", 4, System.currentTimeMillis(), "Get the fish tacos again. Ask for extra salsa.", 2)
        ),
        RatedRestaurant(
            restaurant = Restaurant(
                id = "3",
                name = "Corner Café",
                address = "12 University Ave",
                city = "Waterloo, Ontario",
                latitude = 0.0,
                longitude = 0.0
            ),
            rating = Rating(3, "3", 3, System.currentTimeMillis(), "Good coffee. The sandwich was just okay.", 3)
        ),
        RatedRestaurant(
            restaurant = Restaurant(
                id = "4",
                name = "Oak Street Deli",
                address = "90 Oak Street",
                city = "Waterloo, Ontario",
                latitude = 0.0,
                longitude = 0.0
            ),
            rating = Rating(4, "4", 3, System.currentTimeMillis(), "Good quality cold-cuts, though it is expensive.", 4)
        )
    )

    FindAndDineTheme {
        TopRestaurantsScreen(
            topRestaurants = sampleRestaurants,
            locationName = "Waterloo, Ontario",
            dateText = "2026-11-13",
            onBackClick = {}
        )
    }
}
