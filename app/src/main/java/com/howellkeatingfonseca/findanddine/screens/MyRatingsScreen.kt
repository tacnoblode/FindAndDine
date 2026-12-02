package com.howellkeatingfonseca.findanddine.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import kotlin.math.roundToInt

@Composable
fun MyRatingsScreen(
    onAddClick: () -> Unit,
    onRatingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RatingsViewModel = viewModel()
) {
    val listState = rememberLazyListState()
    val itemSpacing = 12.dp
    val itemSpacingPx = with(LocalDensity.current) { itemSpacing.toPx() }
    var draggedId by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(viewModel) {
        viewModel.loadRatings()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(itemSpacing)
        ) {
            item {
                RatingsHeader(viewModel)
            }

            if (viewModel.ratedRestaurants.isEmpty()) {
                item {
                    Text(
                        text = viewModel.starsFilter?.let { stringResource(R.string.no_ratings_for_filter, it) }
                            ?: stringResource(R.string.no_ratings),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }

            items(viewModel.ratedRestaurants, key = { it.rating.id }) { ratedRestaurant ->
                val rating = ratedRestaurant.rating
                val isDragged = draggedId == rating.id

                RatingCard(
                    ratedRestaurant = ratedRestaurant,
                    showDragHandle = viewModel.canReorder,
                    onClick = { onRatingClick(ratedRestaurant.restaurant.id) },
                    onLongClick = { viewModel.ratingToDelete = ratedRestaurant },
                    onMoveUp = { viewModel.moveUp(rating.id) },
                    onMoveDown = { viewModel.moveDown(rating.id) },
                    dragHandleModifier = Modifier.pointerInput(rating) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                draggedId = rating.id
                                dragOffset = 0f
                            },
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                dragOffset += amount
                            },
                            onDragEnd = {
                                val itemHeight = listState.layoutInfo.visibleItemsInfo
                                    .find { it.key == rating.id }?.size ?: 0
                                if (itemHeight > 0) {
                                    val positions = (dragOffset / (itemHeight + itemSpacingPx)).roundToInt()
                                    if (positions != 0) viewModel.moveRating(rating.id, rating.rank + positions)
                                }
                                draggedId = null
                                dragOffset = 0f
                            },
                            onDragCancel = {
                                draggedId = null
                                dragOffset = 0f
                            }
                        )
                    },
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffset else 0f
                            shadowElevation = if (isDragged) 8.dp.toPx() else 0f
                            shape = RoundedCornerShape(12.dp)
                        }
                )
            }
        }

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

    viewModel.ratingToDelete?.let { ratedRestaurant ->
        AlertDialog(
            onDismissRequest = { viewModel.ratingToDelete = null },
            title = { Text(stringResource(R.string.delete_rating)) },
            text = { Text(stringResource(R.string.delete_rating_message, ratedRestaurant.restaurant.name)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteRating(ratedRestaurant.rating.id) }) {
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

@Composable
private fun RatingsHeader(viewModel: RatingsViewModel) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.my_ratings),
            style = MaterialTheme.typography.headlineLarge
        )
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

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.filter_by_stars),
            style = MaterialTheme.typography.labelLarge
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
            viewModel.starsFilterOptions.forEach { stars ->
                StarsFilterChip(
                    label = stringResource(R.string.stars_chip, stars),
                    selected = viewModel.starsFilter == stars,
                    onClick = { viewModel.onStarsFilterChange(stars) }
                )
            }
        }

        Box {
            Surface(
                onClick = { sortMenuExpanded = true },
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
            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false }
            ) {
                viewModel.sortOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(sortOptionLabel(option)) },
                        onClick = {
                            viewModel.onSortOptionChange(option)
                            sortMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun StarsFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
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

@Composable
private fun sortOptionLabel(option: RatingSortOption): String {
    return stringResource(
        when (option) {
            RatingSortOption.PERSONAL_RANK -> R.string.sort_personal_rank
            RatingSortOption.STARS_HIGH_TO_LOW -> R.string.sort_stars_high_to_low
            RatingSortOption.STARS_LOW_TO_HIGH -> R.string.sort_stars_low_to_high
            RatingSortOption.NEWEST_VISIT -> R.string.sort_newest_visit
            RatingSortOption.OLDEST_VISIT -> R.string.sort_oldest_visit
            RatingSortOption.NAME -> R.string.sort_name
        }
    )
}

@Composable
fun RatingCard(
    ratedRestaurant: RatedRestaurant,
    showDragHandle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier
) {
    val rating = ratedRestaurant.rating
    val starsDescription = stringResource(R.string.stars_content_description, rating.stars, Rating.MAX_STARS)
    val moveUpLabel = stringResource(R.string.move_up)
    val moveDownLabel = stringResource(R.string.move_down)

    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.rank_and_name, rating.rank, ratedRestaurant.restaurant.name),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "★".repeat(rating.stars) + "☆".repeat(Rating.MAX_STARS - rating.stars),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = starsDescription }
                    )
                    Text(
                        text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(rating.visitDate)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (rating.note.isNotBlank()) {
                    Text(
                        text = rating.note,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            if (showDragHandle) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = dragHandleModifier
                        .padding(start = 8.dp)
                        .size(48.dp)
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true },
                                CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true }
                            )
                        }
                ) {
                    Icon(
                        Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.drag_to_reorder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
            showDragHandle = true,
            onClick = {},
            onLongClick = {},
            onMoveUp = {},
            onMoveDown = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
