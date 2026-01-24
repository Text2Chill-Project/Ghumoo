package org.kashi.ghumoo.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.kashi.ghumoo.presentation.navigation.*
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel
import org.kashi.ghumoo.util.openUrl
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: TouristPlacesViewModel = koinInject()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    var urlToOpen by remember { mutableStateOf<String?>(null) }

    // Handle automatic navigation
    NavigationManager(navController = navController, uiState = uiState)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        when (currentRoute) {
                            Screen.Search.route -> "Ghumoo ✈️"
                            Screen.Loading.route -> "Discovering..."
                            Screen.Map.route -> "Places to Explore"
                            else -> "Ghumoo"
                        }
                    )
                },
                navigationIcon = {
                    if (currentRoute != Screen.Search.route) {
                        IconButton(
                            onClick = { navigateToSearch(navController) }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AppNavigation(
                navController = navController,
                viewModel = viewModel,
                uiState = uiState,
                onPlaceClick = { url -> urlToOpen = url }
            )

            // URL opening
            urlToOpen?.let { url ->
                UrlOpener(url = url) {
                    urlToOpen = null
                }
            }

            // Error handling
            uiState.errorMessage?.let { error ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    println("HHHHHHH ERROR: ${uiState.errorMessage}")
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.clearError() }
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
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