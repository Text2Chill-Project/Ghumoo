package org.kashi.ghumoo.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.LocationSuggestion
import org.kashi.ghumoo.presentation.component.LocationPermissionHandler
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel

private data class PopularDestination(
    val emoji: String,
    val tagline: String,
    val location: Location
)

private val popularDestinations = listOf(
    PopularDestination("🛕", "Ghats, temples & evening aarti", Location(25.3176, 82.9739, "Varanasi", "Varanasi, Uttar Pradesh, India")),
    PopularDestination("🏛️", "Forts, markets & Mughal history", Location(28.6139, 77.2090, "New Delhi", "New Delhi, India")),
    PopularDestination("🏰", "The Pink City's palaces", Location(26.9124, 75.7873, "Jaipur", "Jaipur, Rajasthan, India")),
    PopularDestination("🌊", "Sea face, food & film city", Location(19.0760, 72.8777, "Mumbai", "Mumbai, Maharashtra, India")),
    PopularDestination("🗽", "The city that never sleeps", Location(40.7128, -74.0060, "New York", "New York, USA"))
)

@Composable
fun LocationSearchScreen(
    onLocationSelected: (Location) -> Unit,
    locationSuggestions: List<LocationSuggestion> = emptyList(),
    isSearchingLocations: Boolean = false,
    suggestionsQuery: String = "",
    suggestionsError: String? = null,
    onSearchLocation: (String) -> Unit = {},
    onSelectSuggestion: (LocationSuggestion) -> Unit = {},
    onCurrentLocationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var requestLocationPermission by remember { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val trimmedQuery = query.trim()

    fun pick(suggestion: LocationSuggestion) {
        focusManager.clearFocus()
        onSelectSuggestion(suggestion)
    }

    if (requestLocationPermission) {
        LocationPermissionHandler { granted ->
            requestLocationPermission = false
            permissionDenied = !granted
            if (granted) {
                focusManager.clearFocus()
                onCurrentLocationClick()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                Text(
                    text = "Where to next?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Search a city or landmark and we'll find the best places to visit around it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onSearchLocation(it)
                },
                // Placeholder only (no floating label), so nothing can overlap the typed text.
                placeholder = {
                    Text(
                        "Search a place, landmark or address",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    when {
                        isSearchingLocations -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        query.isNotEmpty() -> IconButton(onClick = {
                            query = ""
                            onSearchLocation("")
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        locationSuggestions.firstOrNull()?.let(::pick) ?: focusManager.clearFocus()
                    }
                )
            )
        }

        if (trimmedQuery.isEmpty()) {
            item(key = "current_location") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionRow(
                        icon = Icons.Default.MyLocation,
                        title = "Use my current location",
                        subtitle = "Find places to visit around you",
                        onClick = { requestLocationPermission = true }
                    )
                    if (permissionDenied) {
                        InlineNotice(
                            text = "Location access was denied. Allow it in Settings, or search for a place above."
                        )
                    }
                }
            }

            item(key = "popular_title") {
                SectionTitle("Popular destinations", modifier = Modifier.padding(top = 12.dp))
            }

            items(popularDestinations, key = { "popular_${it.location.name}" }) { destination ->
                DestinationCard(
                    destination = destination,
                    onClick = {
                        focusManager.clearFocus()
                        onLocationSelected(destination.location)
                    }
                )
            }
        } else {
            when {
                trimmedQuery.length < TouristPlacesViewModel.MIN_QUERY_LENGTH -> item(key = "hint") {
                    HelperText("Keep typing… we'll show suggestions after ${TouristPlacesViewModel.MIN_QUERY_LENGTH} letters.")
                }

                suggestionsError != null && !isSearchingLocations -> item(key = "error") {
                    InlineNotice(
                        text = suggestionsError,
                        isError = true,
                        actionLabel = "Retry",
                        onAction = { onSearchLocation(query) }
                    )
                }

                locationSuggestions.isEmpty() && !isSearchingLocations && suggestionsQuery == trimmedQuery ->
                    item(key = "no_results") {
                        HelperText("No places match \"$trimmedQuery\". Check the spelling or try a nearby city.")
                    }

                else -> items(
                    locationSuggestions,
                    key = { "${it.latitude},${it.longitude},${it.name}" }
                ) { suggestion ->
                    SuggestionRow(suggestion = suggestion, onClick = { pick(suggestion) })
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
private fun HelperText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
    )
}

@Composable
private fun InlineNotice(
    text: String,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            )
            if (actionLabel != null) {
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onAction) { Text(actionLabel, color = content) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    OutlinedCard(onClick = onClick, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestionRow(suggestion: LocationSuggestion, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = suggestion.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (suggestion.address.isNotBlank()) {
                    Text(
                        text = suggestion.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DestinationCard(destination: PopularDestination, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(destination.emoji, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = destination.location.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = destination.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
