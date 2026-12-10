package com.howellkeatingfonseca.findanddine.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.howellkeatingfonseca.findanddine.R
import com.howellkeatingfonseca.findanddine.data.model.Rating
import com.howellkeatingfonseca.findanddine.viewmodels.RestaurantDetailViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun AddEditRatingScreen(
    restaurantId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RestaurantDetailViewModel = viewModel()
) {
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            }
            Text(
                text = if (viewModel.isEditing) stringResource(R.string.edit_rating) else stringResource(R.string.add_rating),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        val restaurant = viewModel.restaurant
        if (restaurant == null) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            if (viewModel.loadFailed) {
                Text(
                    text = stringResource(R.string.restaurant_load_failed),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = restaurant.name,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = restaurant.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Text(
                    text = stringResource(R.string.your_stars),
                    style = MaterialTheme.typography.labelLarge
                )
                StarSelector(
                    stars = viewModel.stars,
                    onStarsChange = { viewModel.onStarsChange(it) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.visit_date),
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(viewModel.visitDate)))
                }
            }

            OutlinedTextField(
                value = viewModel.note,
                onValueChange = { viewModel.onNoteChange(it) },
                label = { Text(stringResource(R.string.private_note)) },
                supportingText = {
                    Text(stringResource(R.string.note_length, viewModel.note.trim().length, Rating.MAX_NOTE_LENGTH))
                },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val errorMessage = viewModel.errorMessage
            if (errorMessage != null) {
                Text(
                    text = stringResource(errorMessage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onBackClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        if (viewModel.saveRating()) onBackClick()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.save))
                }
            }

            if (viewModel.isEditing) {
                TextButton(
                    onClick = { viewModel.showDeleteDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.delete_rating_button))
                }
            }

            if (viewModel.showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { viewModel.showDeleteDialog = false },
                    title = { Text(stringResource(R.string.delete_rating)) },
                    text = { Text(stringResource(R.string.delete_rating_message, restaurant.name)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteRating()
                                onBackClick()
                            }
                        ) {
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
    }

    if (showDatePicker) {
        VisitDatePicker(
            initialDate = viewModel.visitDateForPicker(),
            onDatePicked = { viewModel.onVisitDatePicked(it) },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
fun StarSelector(stars: Int, onStarsChange: (Int) -> Unit) {
    Row {
        for (star in Rating.MIN_STARS..Rating.MAX_STARS) {
            TextButton(onClick = { onStarsChange(star) }) {
                Text(
                    text = if (star <= stars) "★" else "☆",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitDatePicker(initialDate: Long, onDatePicked: (Long) -> Unit, onDismiss: () -> Unit) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDate)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val picked = datePickerState.selectedDateMillis
                    if (picked != null) onDatePicked(picked)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
