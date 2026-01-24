package org.kashi.ghumoo.presentation.navigation

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import org.kashi.ghumoo.presentation.screen.LocationSearchScreen
import org.kashi.ghumoo.presentation.screen.MapScreen
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel

@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: TouristPlacesViewModel,
    uiState: org.kashi.ghumoo.presentation.viewmodel.TouristPlacesUiState,
    onPlaceClick: (String) -> Unit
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
                onSearchLocation = { query -> viewModel.searchLocations(query) },
                onSelectSuggestion = { suggestion -> 
                    viewModel.selectLocation(suggestion)
                    navController.navigate(Screen.Loading.route)
                },
                onCurrentLocationClick = {
                    viewModel.getCurrentLocation()
                    navController.navigate(Screen.Loading.route)
                }
            )
        }
        
        composable(Screen.Loading.route) {
            val infiniteTransition = rememberInfiniteTransition()
            val scale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000),
                    repeatMode = RepeatMode.Reverse
                )
            )
            val rotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3000, easing = LinearEasing)
                )
            )
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 0.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500),
                    repeatMode = RepeatMode.Reverse
                )
            )
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.1f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Animated background circles
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .size((100 + index * 50).dp)
                            .scale(scale * (1f - index * 0.1f))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = alpha * 0.1f / (index + 1)),
                                CircleShape
                            )
                    )
                }
                
                Card(
                    modifier = Modifier
                        .padding(40.dp)
                        .scale(1.05f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            // Outer rotating ring
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .rotate(rotation)
                                    .background(
                                        Brush.sweepGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.tertiary,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            )
                                        ),
                                        CircleShape
                                    )
                            )
                            // Inner circle with icon
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surface,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TravelExplore,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .scale(scale),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(28.dp))
                        
                        Text(
                            text = "🌍 Finding Amazing Places",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "Discovering hidden gems and popular attractions just for you...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Animated dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(3) { index ->
                                val dotScale by infiniteTransition.animateFloat(
                                    initialValue = 0.5f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(600),
                                        repeatMode = RepeatMode.Reverse,
                                        initialStartOffset = StartOffset(index * 200)
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .scale(dotScale)
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        
        composable(Screen.Map.route) {
            MapScreen(
                touristPlaces = uiState.touristPlaces,
                selectedLocation = uiState.selectedLocation,
                onPlaceClick = onPlaceClick
            )
        }
    }
}