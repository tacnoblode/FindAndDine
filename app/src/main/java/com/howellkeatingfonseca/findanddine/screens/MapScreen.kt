package com.howellkeatingfonseca.findanddine.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.model.MapSpot
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.viewmodels.MapViewModel

private const val DEFAULT_ZOOM = 14f

// The map gets 60% of the space under the search field and the list gets 40%
private const val MAP_WEIGHT = 1.5f

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    onViewRating: (String) -> Unit = {},
    viewModel: MapViewModel = viewModel()
) {
    val focusManager = LocalFocusManager.current

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(viewModel.cameraTarget, DEFAULT_ZOOM)
    }

    // Move the map whenever the view model asks for a new spot (search result, tapped row)
    LaunchedEffect(viewModel.cameraTarget) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(viewModel.cameraTarget, DEFAULT_ZOOM)
        )
    }

    // Pick up rating changes made on other screens
    LaunchedEffect(viewModel) {
        viewModel.refreshRatings()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Text(
            text = stringResource(R.string.find_and_dine),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
        )

        SearchField(
            text = viewModel.searchText,
            onTextChange = { viewModel.searchText = it },
            onSearch = {
                focusManager.clearFocus()
                viewModel.search()
            }
        )

        Text(
            text = stringResource(R.string.near_you),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, bottom = 8.dp)
        )

        // Map with the user's dot and a pill for each restaurant
        Box(modifier = Modifier.weight(MAP_WEIGHT).fillMaxWidth()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(zoomControlsEnabled = false)
            ) {
                UserMarker(viewModel.userLocation)

                viewModel.spots.forEach { spot ->
                    RestaurantMarker(
                        spot = spot,
                        selected = spot.restaurant.id == viewModel.selectedId,
                        onClick = { viewModel.select(spot) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.personal_rating_legend),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 8.dp)
                    .background(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            if (viewModel.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        NearbySpots(
            spots = viewModel.spots,
            selectedId = viewModel.selectedId,
            showEmptyMessage = viewModel.hasLoadedOnce && !viewModel.isLoading,
            loadFailed = viewModel.loadFailed,
            onSpotClick = { viewModel.select(it) },
            onViewRating = onViewRating,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SearchField(
    text: String,
    onTextChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    )
}

// The "You" dot
@Composable
private fun UserMarker(location: LatLng) {
    MarkerComposable(
        keys = arrayOf<Any>(location),
        state = remember(location) { MarkerState(position = location) }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(MaterialTheme.colorScheme.onSurface, CircleShape)
            )
            Text(
                text = stringResource(R.string.you),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Every restaurant is a pill like "4 ★ · Casa Taco" (rated) or "Deli · Unvisited".
// The selected one is dark and is drawn on top of the others.
@Composable
private fun RestaurantMarker(spot: MapSpot, selected: Boolean, onClick: () -> Unit) {
    val restaurant = spot.restaurant
    val rating = spot.rating
    val position = LatLng(restaurant.latitude, restaurant.longitude)

    val label = if (rating != null) {
        stringResource(R.string.marker_rated, rating.stars, restaurant.name)
    } else {
        stringResource(R.string.marker_unvisited, restaurant.name)
    }

    MarkerComposable(
        keys = arrayOf<Any>(restaurant.id, label, selected),
        state = remember(position) { MarkerState(position = position) },
        zIndex = if (selected) 1f else 0f,
        onClick = {
            onClick()
            true
        }
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun NearbySpots(
    spots: List<MapSpot>,
    selectedId: String?,
    showEmptyMessage: Boolean,
    loadFailed: Boolean,
    onSpotClick: (MapSpot) -> Unit,
    onViewRating: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nearby_spots),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(R.string.nearest_first),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (spots.isEmpty()) {
            val message = when {
                loadFailed -> stringResource(R.string.map_load_failed)
                showEmptyMessage -> stringResource(R.string.no_restaurants_found)
                else -> null
            }
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            LazyColumn {
                items(spots, key = { it.restaurant.id }) { spot ->
                    SpotRow(
                        spot = spot,
                        selected = spot.restaurant.id == selectedId,
                        onClick = { onSpotClick(spot) },
                        onViewRating = { onViewRating(spot.restaurant.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotRow(
    spot: MapSpot,
    selected: Boolean,
    onClick: () -> Unit,
    onViewRating: () -> Unit
) {
    val rating = spot.rating

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = spot.restaurant.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.distance_km, spot.distanceKm),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (rating != null) {
                Text(
                    text = stringResource(R.string.visited_with_stars, starsText(rating.stars)),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(R.string.view_rating),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onViewRating)
                )
            } else {
                Text(
                    text = stringResource(R.string.unvisited_no_rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.rate_it),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onViewRating)
                )
            }
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 24.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

// 4 -> "★★★★☆"
private fun starsText(stars: Int): String =
    "★".repeat(stars) + "☆".repeat(Rating.MAX_STARS - stars)
