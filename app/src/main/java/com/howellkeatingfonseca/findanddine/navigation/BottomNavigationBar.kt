package com.howellkeatingfonseca.findanddine.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.howellkeatingfonseca.findanddine.R

// The bottom navigation bar so we can switch between the Map, and the Ratings screen
@Composable
fun BottomNavigationBar(navController: NavController, currentRoute: String?) {
    NavigationBar {
        // Navigate to the home (map) screen
        NavigationBarItem(
            selected = currentRoute == "home_screen",
            onClick = { navigateToTab(navController, "home_screen") },
            icon = { Icon(Icons.Filled.Place, contentDescription = null) },
            label = { Text(stringResource(R.string.map)) }
        )
        // Navigate to ratings screen
        NavigationBarItem(
            selected = currentRoute == "my_ratings_screen",
            onClick = { navigateToTab(navController, "my_ratings_screen") },
            icon = { Icon(Icons.Filled.Star, contentDescription = null) },
            label = { Text(stringResource(R.string.my_ratings)) }
        )
    }
}

// Helper method to navigate to the route, restore the state and removes the back stack
// We dont need back stacking for this stuff, so we should avoid it, but we also want the keep the state
fun navigateToTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo("home_screen") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
