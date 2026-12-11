package com.howellkeatingfonseca.findanddine.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.howellkeatingfonseca.findanddine.data.FindAndDineDatabaseHelper
import com.howellkeatingfonseca.findanddine.screens.AddEditRatingScreen
import com.howellkeatingfonseca.findanddine.screens.MapScreen
import com.howellkeatingfonseca.findanddine.screens.MyRatingsScreen
import com.howellkeatingfonseca.findanddine.screens.RestaurantDetailScreen
import com.howellkeatingfonseca.findanddine.screens.SplashScreen
import com.howellkeatingfonseca.findanddine.screens.TopRestaurantsScreen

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
                onViewRating = { restaurantId ->
                    navController.navigate("restaurant_details_screen/${Uri.encode(restaurantId)}")
                }
            )
        }
        composable("my_ratings_screen") {
            MyRatingsScreen(
                onAddClick = { navigateToTab(navController, "home_screen") },
                onRatingClick = { restaurantId ->
                    navController.navigate("restaurant_details_screen/${Uri.encode(restaurantId)}")
                },
                onTopRatingsClick = {
                    navController.navigate("top_restaurants_screen");
                }
            )
        }
        composable(
            "rating_form/{restaurantId}",
            arguments = listOf(navArgument("restaurantId") { type = NavType.StringType })
        ) { backStackEntry ->
            AddEditRatingScreen(
                restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: "",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(
            "restaurant_details_screen/{restaurantId}",
            arguments = listOf(navArgument("restaurantId") { type = NavType.StringType })
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getString("restaurantId")

            if (restaurantId != null) {
                RestaurantDetailScreen(
                    restaurantId = restaurantId,
                    onBackClick = { navController.popBackStack() },
                    onEditRatingClick = { id ->
                        navController.navigate("rating_form/${Uri.encode(id)}")
                    }
                )
            }
        }
        composable("top_restaurants_screen") {
            // Get the top 4 restaurants from the database using context
            val context = LocalContext.current
            val topRestaurants = remember { FindAndDineDatabaseHelper(context).getRatedRestaurants().take(4) }

            TopRestaurantsScreen(
                topRestaurants = topRestaurants,
                onBackClick = {navController.popBackStack()}
            )
        }
    }
}