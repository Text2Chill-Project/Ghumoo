package org.kashi.ghumoo.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import org.kashi.ghumoo.presentation.screen.DiscoverScreen
import org.kashi.ghumoo.presentation.screen.LocationSearchScreen
import org.kashi.ghumoo.presentation.screen.MapScreen
import org.kashi.ghumoo.presentation.screen.SavedListsScreen
import org.kashi.ghumoo.presentation.viewmodel.PlacesStatus
import org.kashi.ghumoo.presentation.viewmodel.SavedPlacesViewModel
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesUiState
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel

@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: TouristPlacesViewModel,
    uiState: TouristPlacesUiState,
    savedPlacesViewModel: SavedPlacesViewModel,
    onPlaceClick: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Search.route
    ) {
        composable(Screen.Search.route) {
            LocationSearchScreen(
                onLocationSelected = { location ->
                    viewModel.searchTouristPlaces(location)
                    navController.navigate(Screen.Loading.route)
                },
                locationSuggestions = uiState.locationSuggestions,
                isSearchingLocations = uiState.isSearchingLocations,
                suggestionsQuery = uiState.suggestionsQuery,
                suggestionsError = uiState.suggestionsError,
                onSearchLocation = { query -> viewModel.searchLocations(query) },
                onSelectSuggestion = { suggestion ->
                    viewModel.selectLocation(suggestion)
                    navController.navigate(Screen.Loading.route)
                },
                onCurrentLocationClick = {
                    viewModel.searchCurrentLocation()
                    navController.navigate(Screen.Loading.route)
                }
            )
        }

        composable(Screen.Loading.route) {
            val status = uiState.placesStatus

            LaunchedEffect(status) {
                if (status == PlacesStatus.Success) {
                    viewModel.acknowledgePlacesStatus()
                    navController.navigate(Screen.Map.route) {
                        popUpTo(Screen.Loading.route) { inclusive = true }
                    }
                }
            }
            // Leaving this screen any other way (system back, top-bar back) stops the search.
            // On rotation the screen is disposed too, but it is still the current destination,
            // so the search keeps running and the recreated screen picks it up.
            DisposableEffect(Unit) {
                onDispose {
                    if (navController.currentDestination?.route != Screen.Loading.route) {
                        viewModel.cancelPlacesSearch()
                    }
                }
            }

            DiscoverScreen(
                status = status,
                onRetry = viewModel::retry,
                onCancel = {
                    viewModel.cancelPlacesSearch()
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Map.route) {
            MapScreen(
                touristPlaces = uiState.touristPlaces,
                selectedLocation = uiState.selectedLocation,
                attribution = uiState.attribution,
                onPlaceClick = onPlaceClick,
                onSaveList = { title ->
                    savedPlacesViewModel.saveList(
                        title = title,
                        location = uiState.selectedLocation,
                        places = uiState.touristPlaces
                    )
                    onMessage("Saved \"$title\" to your trips")
                }
            )
        }

        composable(Screen.SavedLists.route) {
            SavedListsScreen(
                viewModel = savedPlacesViewModel,
                onExploreMap = { savedList ->
                    viewModel.loadSavedPlacesOnMap(savedList)
                    navController.navigate(Screen.Map.route)
                },
                onPlaceClick = onPlaceClick,
                onMessage = onMessage
            )
        }
    }
}
