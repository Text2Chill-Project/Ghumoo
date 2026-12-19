package org.kashi.ghumoo.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.presentation.component.NoPlacesMessage
import org.kashi.ghumoo.presentation.component.ResultsHeader
import org.kashi.ghumoo.presentation.component.SaveListDialog
import org.kashi.ghumoo.presentation.component.TouristPlaceRow
import org.kashi.ghumoo.presentation.component.formatDistance
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier,
    onSaveList: ((title: String) -> Unit)?
) {
    var showList by rememberSaveable { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<TouristPlace?>(null) }
    var showPlaceDetails by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        selectedLocation?.let { location ->
            ResultsHeader(
                location = location,
                placesCount = touristPlaces.size,
                onSave = onSaveList?.let { { showSaveDialog = true } }
            )
        }

        // Full-width segmented toggle: each option gets half the width, so nothing can collide.
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = !showList,
                onClick = { showList = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { SegmentedButtonDefaults.Icon(active = !showList) { Icon(Icons.Default.Map, null, Modifier.size(18.dp)) } }
            ) { Text("Map", maxLines = 1) }
            SegmentedButton(
                selected = showList,
                onClick = { showList = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { SegmentedButtonDefaults.Icon(active = showList) { Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(18.dp)) } }
            ) { Text("List", maxLines = 1) }
        }

        when {
            touristPlaces.isEmpty() -> NoPlacesMessage(Modifier.weight(1f))

            showList -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(touristPlaces, key = { _, place -> place.id }) { index, place ->
                    TouristPlaceRow(
                        place = place,
                        index = index,
                        onClick = { onPlaceClick(mapsSearchUrl(place)) }
                    )
                }
            }

            selectedLocation != null -> Box(modifier = Modifier.weight(1f)) {
                PlacesMap(
                    location = selectedLocation,
                    touristPlaces = touristPlaces,
                    onMarkerClick = {
                        selectedPlace = it
                        showPlaceDetails = true
                    },
                    onMapClick = { showPlaceDetails = false }
                )

                // selectedPlace is kept after closing so the card still has content while sliding out.
                androidx.compose.animation.AnimatedVisibility(
                    visible = showPlaceDetails && selectedPlace != null,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    selectedPlace?.let { place ->
                        PlaceDetailsCard(
                            place = place,
                            onDirections = { onPlaceClick(mapsSearchUrl(place)) },
                            onClose = { showPlaceDetails = false }
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveListDialog(
            defaultTitle = selectedLocation?.name ?: "My saved places",
            placesCount = touristPlaces.size,
            onDismiss = { showSaveDialog = false },
            onSave = { title ->
                onSaveList?.invoke(title)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun PlacesMap(
    location: Location,
    touristPlaces: List<TouristPlace>,
    onMarkerClick: (TouristPlace) -> Unit,
    onMapClick: () -> Unit
) {
    val context = LocalContext.current
    val origin = LatLng(location.latitude, location.longitude)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(origin, 12f)
    }
    var mapLoaded by remember { mutableStateOf(false) }

    // Zoom so every result is visible instead of a fixed zoom level.
    LaunchedEffect(mapLoaded, touristPlaces) {
        if (!mapLoaded || touristPlaces.isEmpty()) return@LaunchedEffect
        val bounds = LatLngBounds.builder().include(origin).apply {
            touristPlaces.forEach { include(LatLng(it.location.latitude, it.location.longitude)) }
        }.build()
        runCatching { cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 120), 600) }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        uiSettings = remember { MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false) },
        contentPadding = PaddingValues(bottom = 8.dp),
        onMapLoaded = { mapLoaded = true },
        onMapClick = { onMapClick() }
    ) {
        val pinIcon = remember {
            runCatching {
                val bitmap = android.graphics.BitmapFactory.decodeResource(context.resources, org.kashi.ghumoo.R.drawable.pin)
                BitmapDescriptorFactory.fromBitmap(android.graphics.Bitmap.createScaledBitmap(bitmap, 120, 120, true))
            }.getOrElse { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED) }
        }
        Marker(
            state = rememberMarkerState(key = "origin", position = origin),
            title = location.name,
            snippet = "Your search",
            icon = pinIcon
        )

        touristPlaces
            .filter { place ->
                kotlin.math.abs(place.location.latitude - location.latitude) > 0.0001 ||
                    kotlin.math.abs(place.location.longitude - location.longitude) > 0.0001
            }
            .forEach { place ->
                Marker(
                    state = rememberMarkerState(
                        key = place.id,
                        position = LatLng(place.location.latitude, place.location.longitude)
                    ),
                    title = place.name,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                    onClick = {
                        onMarkerClick(place)
                        false // let the map also centre on the marker
                    }
                )
            }
    }
}

@Composable
private fun PlaceDetailsCard(
    place: TouristPlace,
    onDirections: () -> Unit,
    onClose: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val distance = formatDistance(place.distanceFromMain)
                    if (distance.isNotEmpty()) {
                        Text(
                            text = "$distance away",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (place.description.isNotBlank()) {
                        Text(
                            text = place.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onDirections,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open in Google Maps", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun mapsSearchUrl(place: TouristPlace): String {
    val query = listOf(place.name, place.description).filter { it.isNotBlank() }.joinToString(", ")
    return "https://www.google.com/maps/search/?api=1&query=${URLEncoder.encode(query, "UTF-8")}"
}
