package org.kashi.ghumoo.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import org.kashi.ghumoo.presentation.navigation.AppNavigation
import org.kashi.ghumoo.presentation.navigation.Screen
import org.kashi.ghumoo.presentation.viewmodel.SavedPlacesViewModel
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel
import org.kashi.ghumoo.util.openUrl
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: TouristPlacesViewModel = koinViewModel(),
    savedPlacesViewModel: SavedPlacesViewModel = koinViewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    var urlToOpen by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentRoute) {
                            Screen.Loading.route -> "Exploring"
                            Screen.Map.route -> "Places to explore"
                            Screen.SavedLists.route -> "Saved trips"
                            else -> "Ghumoo"
                        },
                        fontWeight = if (currentRoute == Screen.Search.route) FontWeight.Bold else null
                    )
                },
                navigationIcon = {
                    if (currentRoute != null && currentRoute != Screen.Search.route) {
                        IconButton(
                            onClick = {
                                if (currentRoute == Screen.Loading.route) viewModel.cancelPlacesSearch()
                                navController.navigateUp()
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    // Hidden while loading: leaving the loading screen cancels the search.
                    if (currentRoute == Screen.Search.route || currentRoute == Screen.Map.route) {
                        IconButton(onClick = { navController.navigate(Screen.SavedLists.route) }) {
                            Icon(Icons.Default.Bookmarks, contentDescription = "Saved trips")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
        ) {
            AppNavigation(
                navController = navController,
                viewModel = viewModel,
                uiState = uiState,
                savedPlacesViewModel = savedPlacesViewModel,
                onPlaceClick = { url -> urlToOpen = url },
                onMessage = { message ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                }
            )

            urlToOpen?.let { url ->
                UrlOpener(url = url) { urlToOpen = null }
            }
        }
    }
}

@Composable
private fun UrlOpener(
    url: String,
    onComplete: () -> Unit
) {
    openUrl(url)
    LaunchedEffect(url) {
        onComplete()
    }
}
