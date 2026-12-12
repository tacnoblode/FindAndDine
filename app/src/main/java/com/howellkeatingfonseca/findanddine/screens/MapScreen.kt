package com.howellkeatingfonseca.findanddine.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.core.app.ActivityCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.LOCATION_PERMISSIONS
import com.howellkeatingfonseca.findanddine.data.getDeviceLocation
import com.howellkeatingfonseca.findanddine.data.hasLocationPermission
import com.howellkeatingfonseca.findanddine.data.model.MapSpot
import com.howellkeatingfonseca.findanddine.data.model.PlaceSuggestion
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.viewmodels.LoadError
import com.howellkeatingfonseca.findanddine.viewmodels.LocationStatus
import com.howellkeatingfonseca.findanddine.viewmodels.MapViewModel

private const val DEFAULT_ZOOM = 14f

// The map gets 60% of the space under the search field and the list gets 40%
private const val MAP_WEIGHT = 1.5f
private val PIN_SIZE = 30.dp

// How far the pin is lifted above the centre when a restaurant is selected.
private val PIN_LIFT = 28.dp

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    onViewRating: (String) -> Unit = {},
    viewModel: MapViewModel = viewModel()
) {
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // True when Android won't show the location dialog again, so the banner opens Settings instead
    var permissionBlocked by remember { mutableStateOf(false) }

    // Shows the system "Allow location?" dialog and gets the answer
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            scope.launch { resolveLocation(context, viewModel) }
        } else {
            val activity = context.findActivity()
            permissionBlocked = activity != null && LOCATION_PERMISSIONS.none {
                ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
            }
            viewModel.useDefaultLocation(LocationStatus.PERMISSION_DENIED)
        }
    }

    // Goes back to the real location: fetches it, asks for the permission, or opens Settings
    val useMyLocation: () -> Unit = {
        when {
            hasLocationPermission(context) -> scope.launch { resolveLocation(context, viewModel) }
            permissionBlocked -> openAppSettings(context)
            else -> permissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    // When the map opens: use the location if we're allowed to, ask the first time,
    // and fall back to the default location if the user says no.
    LaunchedEffect(Unit) {
        if (viewModel.locationStatus == LocationStatus.FOUND) return@LaunchedEffect

        if (hasLocationPermission(context)) {
            resolveLocation(context, viewModel)
        } else if (viewModel.locationStatus == LocationStatus.UNKNOWN) {
            permissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(viewModel.cameraTarget, DEFAULT_ZOOM)
    }

    // Move the map whenever the view model asks for a new spot (search result, tapped row).
    // The zoom stays as the user left it.
    LaunchedEffect(viewModel.cameraTarget) {
        cameraPositionState.animate(CameraUpdateFactory.newLatLng(viewModel.cameraTarget))
    }

    // The pin stays in the middle of the map. When the user finishes dragging the map,
    // the spot under the pin becomes the new place to look around.
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) {
            viewModel.movePin(cameraPositionState.position.target)
        }
    }

    // Pick up rating changes made on other screens
    LaunchedEffect(viewModel) {
        viewModel.refreshRatings()
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Text(
            text = stringResource(R.string.find_and_dine),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
        )

        SearchField(
            text = viewModel.searchText,
            onTextChange = viewModel::onSearchTextChange,
            onSearch = {
                focusManager.clearFocus()
                viewModel.search()
            }
        )

        // Suggestions for what is being typed: tapping one moves the pin there
        if (viewModel.suggestions.isNotEmpty()) {
            SuggestionList(
                suggestions = viewModel.suggestions,
                onClick = {
                    focusManager.clearFocus()
                    viewModel.selectSuggestion(it)
                }
            )
        }

        // Banner shown when the app can't use the real location and falls back to Default Location
        if (viewModel.locationStatus == LocationStatus.PERMISSION_DENIED ||
            viewModel.locationStatus == LocationStatus.UNAVAILABLE
        ) {
            LocationBanner(
                status = viewModel.locationStatus,
                permissionBlocked = permissionBlocked,
                onAction = useMyLocation
            )
        }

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
                uiSettings = MapUiSettings(zoomControlsEnabled = false),
                onMapLongClick = viewModel::movePin
            ) {
                // Where the device really is
                viewModel.deviceLocation?.let { UserMarker(it) }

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
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 8.dp)
                    .background(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            // The pin: always in the middle of the map. Drag the map to move it.
            if (viewModel.locationStatus != LocationStatus.UNKNOWN) {
                CenterPin(
                    // On a selected restaurant, the pin sits on top of its pill
                    lifted = viewModel.selectedId != null,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Shown after the pin was moved, to go back to the real location
            if (viewModel.pinMoved) {
                FilledTonalButton(
                    onClick = useMyLocation,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(stringResource(R.string.my_location))
                }
            }

            // Waiting for the permission answer or the device location
            if (viewModel.isFindingLocation || viewModel.locationStatus == LocationStatus.UNKNOWN) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.finding_location),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else if (viewModel.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        NearbySpots(
            spots = viewModel.spots,
            selectedId = viewModel.selectedId,
            showEmptyMessage = viewModel.hasLoadedOnce && !viewModel.isLoading,
            loadError = viewModel.loadError,
            onRetry = viewModel::search,
            onSpotClick = { viewModel.select(it) },
            onViewRating = onViewRating,
            modifier = Modifier.weight(1f)
        )
    }
}

// Gets the device location and gives it to the view model. If there is none, the view model
// falls back to the default location.
private suspend fun resolveLocation(context: Context, viewModel: MapViewModel) {
    viewModel.startFindingLocation()
    val location = getDeviceLocation(context)
    if (location != null) {
        viewModel.useLocation(location)
    } else {
        viewModel.useDefaultLocation(LocationStatus.UNAVAILABLE)
    }
}

// Finds the Activity behind a Context (needed to ask Android about permission dialogs)
private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

// Opens this app's page in the phone settings, where the permission can be turned on
private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    )
    context.startActivity(intent)
}

// "Location is off. Showing restaurants near Kitchener."  [Allow]
@Composable
private fun LocationBanner(
    status: LocationStatus,
    permissionBlocked: Boolean,
    onAction: () -> Unit
) {
    val message = if (status == LocationStatus.PERMISSION_DENIED) {
        R.string.location_off_message
    } else {
        R.string.location_unavailable_message
    }
    val action = when {
        status == LocationStatus.UNAVAILABLE -> R.string.try_again
        permissionBlocked -> R.string.open_settings
        else -> R.string.allow_location
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            TextButton(onClick = onAction) {
                Text(stringResource(action))
            }
        }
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

// The suggestions under the search bar, one row each
@Composable
private fun SuggestionList(
    suggestions: List<PlaceSuggestion>,
    onClick: (PlaceSuggestion) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
    ) {
        Column {
            suggestions.forEachIndexed { index, suggestion ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClick(suggestion) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = suggestion.primaryText,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (suggestion.secondaryText.isNotEmpty()) {
                        Text(
                            text = suggestion.secondaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// The "You" dot: where the device really is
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

// The search pin, drawn on top of the map (not on it), so it stays in the middle while the map moves underneath.
// When a restaurant is selected, its pill is drawn above the centre, so the pin is lifted.
@Composable
private fun CenterPin(lifted: Boolean, modifier: Modifier = Modifier) {
    val lift by animateDpAsState(if (lifted) PIN_LIFT else 0.dp, label = "pinLift")

    Image(
        painter = painterResource(R.drawable.ic_map_pin),
        contentDescription = null,
        modifier = modifier
            .size(PIN_SIZE)
            .offset(y = -(PIN_SIZE * (10f / 24f)) - lift)
    )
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
    loadError: LoadError,
    onRetry: () -> Unit,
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

        val message = when {
            loadError == LoadError.NO_NETWORK -> stringResource(R.string.map_no_network)
            loadError == LoadError.FAILED -> stringResource(R.string.map_load_failed)
            spots.isEmpty() && showEmptyMessage -> stringResource(R.string.no_restaurants_found)
            else -> null
        }
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            // Only errors can be retried, "no restaurants" needs a different search instead
            if (loadError != LoadError.NONE) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.padding(start = 12.dp)
                ) {
                    Text(stringResource(R.string.try_again))
                }
            }
        }

        // A new set of restaurants (pin moved, new search) starts at the top of the list.
        val listState = rememberLazyListState()
        val spotIds = spots.map { it.restaurant.id }
        LaunchedEffect(spotIds) {
            listState.scrollToItem(0)
        }

        LazyColumn(state = listState) {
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
