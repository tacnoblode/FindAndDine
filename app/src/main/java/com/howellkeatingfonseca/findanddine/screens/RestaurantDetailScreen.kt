package com.howellkeatingfonseca.findanddine.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import com.howellkeatingfonseca.findanddine.ui.theme.FindAndDineTheme
import com.howellkeatingfonseca.findanddine.viewmodels.RestaurantDetailViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun RestaurantDetailScreen(
    restaurantId: String,
    onBackClick: () -> Unit,
    onEditRatingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RestaurantDetailViewModel = viewModel()
) {
    // Use the screen's key parameter to load the restaurant object in
    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    val restaurant = viewModel.restaurant
    val rating = viewModel.rating

    RestaurantDetailContent(
        restaurant = restaurant,
        rating = rating,
        isLoading = viewModel.isLoading,
        loadFailed = viewModel.loadFailed,
        onBackClick = onBackClick,
        onRetryClick = { viewModel.loadRestaurant(restaurantId) },
        onEditRatingClick = {
            restaurant?.let { onEditRatingClick(it.id) }
        },
        onDeleteRatingClick = { viewModel.showDeleteDialog = true },
        modifier = modifier
    )

    if (viewModel.showDeleteDialog && restaurant != null) {
        AlertDialog(
            onDismissRequest = { viewModel.showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_rating)) },
            text = { Text(stringResource(R.string.delete_rating_message, restaurant.name)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteRating() }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
fun RestaurantDetailContent(
    restaurant: Restaurant?,
    rating: Rating?,
    isLoading: Boolean,
    loadFailed: Boolean,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onEditRatingClick: () -> Unit,
    onDeleteRatingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        // The back button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            // Show this while loading the place
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            loadFailed || restaurant == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.restaurant_load_failed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onRetryClick) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }

            else -> {
                // Restaurant name & subtitle (cuisine · city)
                Text(
                    text = restaurant.name,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )


                // Subtitle formatting
                val subtitle = listOfNotNull(
                    restaurant.cuisine?.takeIf { it.isNotBlank() },
                    restaurant.city?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Restaurant info section
                Text(
                    text = stringResource(R.string.restaurant_info),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Restaurant address (if available)
                if (restaurant.address.isNotBlank()) {
                    Text(
                        text = restaurant.address,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Restaurant hours (if available)
                if (!restaurant.hours.isNullOrBlank()) {
                    Text(
                        text = restaurant.hours,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // My personal rating section
                Text(
                    text = stringResource(R.string.my_personal_rating),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = stringResource(R.string.only_you_can_see),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                PersonalRatingCard(rating = rating)

                Spacer(modifier = Modifier.height(24.dp))

                // "Edit my rating" or "Add my rating" button
                Button(
                    onClick = onEditRatingClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (rating != null) R.string.edit_my_rating else R.string.add_my_rating
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // "Delete Rating" button if available
                if (rating != null) {
                    TextButton(
                        onClick = onDeleteRatingClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 16.dp)
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.delete_my_rating),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalRatingCard(rating: Rating?) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        // If the user has a rating for this restaurant, show the rating details
        if (rating != null) {
            // Rated restaurant card, show rating details
            val formattedDate = DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(Date(rating.visitDate))

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = detailStarsText(rating.stars),
                    fontSize = 30.sp,
                    letterSpacing = 4.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.visited_on, formattedDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (rating.note.isNotBlank()) {
                    Text(
                        text = rating.note,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.private_note_caption),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // If the user doesn't have a rating, show a default card telling how they can create one
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.no_personal_rating_yet),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.no_personal_rating_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Helper function to make the star rating with filled + unfilled stars
private fun detailStarsText(stars: Int): String {
    val clamped = stars.coerceIn(0, Rating.MAX_STARS)
    return "★".repeat(clamped) + "☆".repeat(Rating.MAX_STARS - clamped)
}


// All previews under here

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun RestaurantDetailRatedPreview() {
    FindAndDineTheme {
        RestaurantDetailContent(
            restaurant = Restaurant(
                id = "1",
                name = "Lucky Noodle",
                address = "128 Oak Street",
                city = "Waterloo",
                cuisine = "Chinese",
                latitude = 0.0,
                longitude = 0.0,
                hours = "Open today · 11 am–10 pm"
            ),
            rating = Rating(
                id = 1,
                restaurantId = "1",
                stars = 5,
                visitDate = System.currentTimeMillis(),
                note = "I had the lo mein and it was fireeeee.",
                rank = 1
            ),
            isLoading = false,
            loadFailed = false,
            onBackClick = {},
            onRetryClick = {},
            onEditRatingClick = {},
            onDeleteRatingClick = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun RestaurantDetailUnratedPreview() {
    FindAndDineTheme {
        RestaurantDetailContent(
            restaurant = Restaurant(
                id = "2",
                name = "Oak Street Deli",
                address = "90 Oak Street",
                city = "Waterloo",
                cuisine = "Deli",
                latitude = 0.0,
                longitude = 0.0,
                hours = "Open today · 9 am–6 pm"
            ),
            rating = null,
            isLoading = false,
            loadFailed = false,
            onBackClick = {},
            onRetryClick = {},
            onEditRatingClick = {},
            onDeleteRatingClick = {}
        )
    }
}
