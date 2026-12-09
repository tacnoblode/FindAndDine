package com.howellkeatingfonseca.findanddine.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.howellkeatingfonseca.findanddine.screens.AddEditRatingScreen
import com.howellkeatingfonseca.findanddine.screens.MapScreen
import com.howellkeatingfonseca.findanddine.screens.MyRatingsScreen
import com.howellkeatingfonseca.findanddine.screens.SplashScreen

@Composable
fun AppNavigation(navController: NavController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController as androidx.navigation.NavHostController,
        startDestination = "splash_screen",
        modifier = modifier
    ) {
        // TODO: Add the rest of the screens to the navigation list as they're finished
        composable("splash_screen") {
            SplashScreen(
                onTimeout = {
                    navController.navigate("home_screen") {
                        // Remove all the screens up to the home page, including the splash
                        popUpTo("splash_screen") {inclusive = true}
                    }
                },
                modifier = Modifier
            )
        }
        composable("home_screen") {
            MapScreen(
                onViewRating = { restaurantId -> navController.navigate("rating_form/$restaurantId") }
            )
        }
        composable("my_ratings_screen") {
            MyRatingsScreen(
                onAddClick = { navigateToTab(navController, "home_screen") },
                onRatingClick = { restaurantId -> navController.navigate("rating_form/$restaurantId") }
            )
        }
        composable("rating_form/{restaurantId}") { backStackEntry ->
            AddEditRatingScreen(
                restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: "",
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}