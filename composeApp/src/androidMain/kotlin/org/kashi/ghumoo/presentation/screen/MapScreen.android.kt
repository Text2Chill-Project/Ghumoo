package org.kashi.ghumoo.presentation.screen

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import org.kashi.ghumoo.data.model.directionsUrl
import org.kashi.ghumoo.data.model.mapsUrl
import org.kashi.ghumoo.presentation.component.*

private const val MUST_SEE_HUE = BitmapDescriptorFactory.HUE_AZURE
private const val HIDDEN_GEM_HUE = BitmapDescriptorFactory.HUE_VIOLET
private val MustSeeColor = Color(0xFF1E88E5)
private val HiddenGemColor = Color(0xFF8E24AA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    attribution: String?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier,
    onSaveList: ((title: String) -> Unit)?
) {
    var showList by rememberSaveable { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<TouristPlace?>(null) }
    var showPlaceDetails by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    // One filter for both the map and the list; a new set of results starts from "All".
    val filterOptions = remember(touristPlaces) { placeFilterOptions(touristPlaces) }
    var filterKey by rememberSaveable(touristPlaces) { mutableStateOf(FILTER_ALL) }
    val activeKey = filterKey.takeIf { key -> filterOptions.any { it.key == key } } ?: FILTER_ALL
    val visiblePlaces = remember(touristPlaces, activeKey) { touristPlaces.filteredBy(activeKey) }

    // Don't leave a details card open for a place the filter just hid.
    LaunchedEffect(visiblePlaces) {
        if (selectedPlace != null && selectedPlace !in visiblePlaces) showPlaceDetails = false
    }

    Column(modifier = modifier.fillMaxSize()) {
        selectedLocation?.let { location ->
            ResultsHeader(
                location = location,
                places = touristPlaces,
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

        PlaceFilterRow(
            options = filterOptions,
            selectedKey = activeKey,
            onSelect = { filterKey = it },
            modifier = Modifier.padding(bottom = 8.dp)
        )

        when {
            touristPlaces.isEmpty() -> NoPlacesMessage(Modifier.weight(1f))

            visiblePlaces.isEmpty() -> NoFilterMatchMessage(onShowAll = { filterKey = FILTER_ALL }, modifier = Modifier.weight(1f))

            showList -> PlacesList(
                places = visiblePlaces,
                attribution = attribution,
                onOpen = { onPlaceClick(it.mapsUrl()) },
                onDirections = { onPlaceClick(it.directionsUrl()) },
                modifier = Modifier.weight(1f)
            )

            selectedLocation != null -> Box(modifier = Modifier.weight(1f)) {
                PlacesMap(
                    location = selectedLocation,
                    touristPlaces = visiblePlaces,
                    onMarkerClick = {
                        selectedPlace = it
                        showPlaceDetails = true
                    },
                    onMapClick = { showPlaceDetails = false }
                )

                if (visiblePlaces.any { it.isHiddenGem } && visiblePlaces.any { !it.isHiddenGem }) {
                    MapLegend(Modifier.align(Alignment.TopStart).padding(12.dp))
                }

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
                            onOpen = { onPlaceClick(place.mapsUrl()) },
                            onDirections = { onPlaceClick(place.directionsUrl()) },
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

    // Zoom so every visible result is on screen; re-fits when the filter changes.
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
        val mustSeeIcon = remember { BitmapDescriptorFactory.defaultMarker(MUST_SEE_HUE) }
        val hiddenGemIcon = remember { BitmapDescriptorFactory.defaultMarker(HIDDEN_GEM_HUE) }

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
                    icon = if (place.isHiddenGem) hiddenGemIcon else mustSeeIcon,
                    onClick = {
                        onMarkerClick(place)
                        false // let the map also centre on the marker
                    }
                )
            }
    }
}

/** Explains the two marker colours. */
@Composable
private fun MapLegend(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegendDot(MustSeeColor)
            Text("Must-see", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(6.dp))
            LegendDot(HiddenGemColor)
            Text("Hidden gem", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(Modifier.size(10.dp).background(color, CircleShape))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceDetailsCard(
    place: TouristPlace,
    onOpen: () -> Unit,
    onDirections: () -> Unit,
    onClose: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                CategoryIcon(place.placeCategory, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.width(12.dp))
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        PlaceMetaText(place)
                        if (place.isHiddenGem) HiddenGemBadge()
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
            Column(modifier = Modifier.padding(end = 12.dp)) {
                if (place.whyVisit.isNotBlank()) {
                    Text(
                        text = place.whyVisit,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                PlaceAddress(place, Modifier.padding(top = 8.dp))
                PlaceActions(onDirections = onDirections, onOpen = onOpen, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}
