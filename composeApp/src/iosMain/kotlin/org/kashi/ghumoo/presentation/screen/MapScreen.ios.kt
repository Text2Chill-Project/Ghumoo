package org.kashi.ghumoo.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.model.directionsUrl
import org.kashi.ghumoo.data.model.mapsUrl
import org.kashi.ghumoo.presentation.component.*

/** iOS shows results as a list (no in-app map yet); links open Google Maps (app or web). */
@Composable
actual fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    attribution: String?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier,
    onSaveList: ((title: String) -> Unit)?
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    val filterOptions = remember(touristPlaces) { placeFilterOptions(touristPlaces) }
    var filterKey by rememberSaveable(touristPlaces) { mutableStateOf(FILTER_ALL) }
    val activeKey = filterKey.takeIf { key -> filterOptions.any { it.key == key } } ?: FILTER_ALL
    val visiblePlaces = remember(touristPlaces, activeKey) { touristPlaces.filteredBy(activeKey) }

    Column(modifier = modifier.fillMaxSize()) {
        selectedLocation?.let { location ->
            ResultsHeader(
                location = location,
                places = touristPlaces,
                onSave = onSaveList?.let { { showSaveDialog = true } }
            )
        }

        PlaceFilterRow(
            options = filterOptions,
            selectedKey = activeKey,
            onSelect = { filterKey = it },
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        when {
            touristPlaces.isEmpty() -> NoPlacesMessage(Modifier.weight(1f))
            visiblePlaces.isEmpty() -> NoFilterMatchMessage(onShowAll = { filterKey = FILTER_ALL }, modifier = Modifier.weight(1f))
            else -> PlacesList(
                places = visiblePlaces,
                attribution = attribution,
                onOpen = { onPlaceClick(it.mapsUrl()) },
                onDirections = { onPlaceClick(it.directionsUrl()) },
                modifier = Modifier.weight(1f)
            )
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
