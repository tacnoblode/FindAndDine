package com.howellkeatingfonseca.findanddine.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.model.RatedRestaurant
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.data.model.RatingSortOption
import com.howellkeatingfonseca.findanddine.data.model.Restaurant
import com.howellkeatingfonseca.findanddine.ui.theme.FindAndDineTheme
import com.howellkeatingfonseca.findanddine.viewmodels.RatingsViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun MyRatingsScreen(
    onAddClick: () -> Unit,
    onRatingClick: (String) -> Unit,
    onTopRatingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RatingsViewModel = viewModel()
) {
    // Loads the ratings from SQL
    LaunchedEffect(viewModel) {
        viewModel.loadRatings()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Creates a scrollable list of ratings
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                RatingsHeader(viewModel,onTopRatingsClick)
            }

            // Checks if there are no ratings, or no ratings in this filter, displays a message if none are found
            if (viewModel.ratedRestaurants.isEmpty()) {
                item {
                    val message = if (viewModel.starsFilter == null) {
                        stringResource(R.string.no_ratings)
                    } else {
                        stringResource(R.string.no_ratings_for_filter, viewModel.starsFilter!!)
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Creates a rating card for each of the rated restaurants
            items(viewModel.ratedRestaurants) { ratedRestaurant ->
                RatingCard(
                    ratedRestaurant = ratedRestaurant,
                    canReorder = viewModel.canReorder,
                    onClick = { onRatingClick(ratedRestaurant.restaurant.id) },
                    onLongClick = { viewModel.ratingToDelete = ratedRestaurant },
                    onMoveUp = { viewModel.moveUp(ratedRestaurant.rating.id) },
                    onMoveDown = { viewModel.moveDown(ratedRestaurant.rating.id) }
                )
            }
        }

        // Button to add a new rating
        FloatingActionButton(
            onClick = onAddClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_rating))
        }
    }

    // The confirmation dialog when the user wants to delete a rating
    val ratingToDelete = viewModel.ratingToDelete
    if (ratingToDelete != null) {
        AlertDialog(
            onDismissRequest = { viewModel.ratingToDelete = null },
            title = { Text(stringResource(R.string.delete_rating)) },
            text = { Text(stringResource(R.string.delete_rating_message, ratingToDelete.restaurant.name)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteRating(ratingToDelete.rating.id) }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.ratingToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}


// Rating header that shows the title, visisted count, the star filter and the sorting option
@Composable
fun RatingsHeader(viewModel: RatingsViewModel, onTopRatingsClick: () -> Unit) {
    var showSortMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.my_ratings),
                style = MaterialTheme.typography.headlineLarge
            )
            Button(
                onClick = {onTopRatingsClick()}
            ) {
                Text(stringResource(R.string.view_my_top_4))
            }
        }
        Text(
            text = stringResource(R.string.my_ratings_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = pluralStringResource(R.plurals.visited_spots, viewModel.totalRatings, viewModel.totalRatings),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Scrollable row for the star filtering options
        Text(
            text = stringResource(R.string.filter_by_stars),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StarsFilterChip(
                label = stringResource(R.string.all),
                selected = viewModel.starsFilter == null,
                onClick = { viewModel.onStarsFilterChange(null) }
            )
            // Loop through the star options and create a filter chip for each
            for (stars in viewModel.starsFilterOptions) {
                StarsFilterChip(
                    label = stringResource(R.string.stars_chip, stars),
                    selected = viewModel.starsFilter == stars,
                    onClick = { viewModel.onStarsFilterChange(stars) }
                )
            }
        }

        // Sorting selection button that shows the drop down
        Box(modifier = Modifier.padding(bottom = 4.dp)) {
            Surface(
                onClick = { showSortMenu = true },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sorted_by, sortOptionLabel(viewModel.sortOption)),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
            }
            // Drop down to change your sorting selection
            DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false }
            ) {
                for (option in viewModel.sortOptions) {
                    DropdownMenuItem(
                        text = { Text(sortOptionLabel(option)) },
                        onClick = {
                            viewModel.onSortOptionChange(option)
                            showSortMenu = false
                        }
                    )
                }
            }
        }
    }
}

// Creates a filter chip for each star rating
@Composable
fun StarsFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

// Helper composable to show the proper sorting label depending on whats selected
@Composable
fun sortOptionLabel(option: RatingSortOption): String {
    return when (option) {
        RatingSortOption.PERSONAL_RANK -> stringResource(R.string.sort_personal_rank)
        RatingSortOption.STARS_HIGH_TO_LOW -> stringResource(R.string.sort_stars_high_to_low)
        RatingSortOption.STARS_LOW_TO_HIGH -> stringResource(R.string.sort_stars_low_to_high)
        RatingSortOption.NEWEST_VISIT -> stringResource(R.string.sort_newest_visit)
        RatingSortOption.OLDEST_VISIT -> stringResource(R.string.sort_oldest_visit)
        RatingSortOption.NAME -> stringResource(R.string.sort_name)
    }
}

// Composable to show each rated restaurant
@Composable
fun RatingCard(
    ratedRestaurant: RatedRestaurant,
    canReorder: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val rating = ratedRestaurant.rating
    var showMoveMenu by remember { mutableStateOf(false) }

    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show the rank number and the restaurant
                Text(
                    text = stringResource(R.string.rank_and_name, rating.rank, ratedRestaurant.restaurant.name),
                    style = MaterialTheme.typography.titleMedium
                )
                // Show the star ratings out of 5, fills in the missing stars with ☆ depending on the rating and the max stars
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "★".repeat(rating.stars) + "☆".repeat(Rating.MAX_STARS - rating.stars),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(rating.visitDate)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Shows you your note if you have made one
                if (rating.note.isNotBlank()) {
                    Text(
                        text = rating.note,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Checks if the current filtering / sorting allows you to resort
            if (canReorder) {
                Box(modifier = Modifier.padding(start = 8.dp)) {
                    IconButton(onClick = { showMoveMenu = true }) {
                        Icon(
                            Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMoveMenu,
                        onDismissRequest = { showMoveMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.move_up)) },
                            onClick = {
                                onMoveUp()
                                showMoveMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.move_down)) },
                            onClick = {
                                onMoveDown()
                                showMoveMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RatingCardPreview() {
    FindAndDineTheme {
        RatingCard(
            ratedRestaurant = RatedRestaurant(
                Restaurant("1", "Lucky Noodle", "12 Oak Street", latitude = 0.0, longitude = 0.0),
                Rating(1, "1", 5, System.currentTimeMillis(), "I had the lo mein and it was fireeeee.", 1)
            ),
            canReorder = true,
            onClick = {},
            onLongClick = {},
            onMoveUp = {},
            onMoveDown = {}
        )
    }
}
