package org.kashi.ghumoo.presentation.navigation

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesUiState

@Composable
fun NavigationManager(
    navController: NavHostController,
    uiState: TouristPlacesUiState
) {
    // Handle automatic navigation based on state changes
    LaunchedEffect(uiState.isLoading, uiState.selectedLocation, uiState.touristPlaces) {
        when {
            uiState.isLoading -> {
                // Stay on loading screen
            }
            uiState.selectedLocation != null && uiState.touristPlaces.isNotEmpty() -> {
                // Navigate to map when data is loaded
                navController.navigate(Screen.Map.route) {
                    popUpTo(Screen.Loading.route) { inclusive = true }
                }
            }
        }
    }
}

fun navigateToSearch(navController: NavHostController) {
    navController.navigate(Screen.Search.route) {
        popUpTo(Screen.Search.route) { inclusive = true }
    }
}