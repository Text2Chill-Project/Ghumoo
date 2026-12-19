package org.kashi.ghumoo.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.presentation.component.NoPlacesMessage
import org.kashi.ghumoo.presentation.component.ResultsHeader
import org.kashi.ghumoo.presentation.component.SaveListDialog
import org.kashi.ghumoo.presentation.component.TouristPlaceRow

@Composable
actual fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier,
    onSaveList: ((title: String) -> Unit)?
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        selectedLocation?.let { location ->
            ResultsHeader(
                location = location,
                placesCount = touristPlaces.size,
                onSave = onSaveList?.let { { showSaveDialog = true } }
            )
        }

        if (touristPlaces.isEmpty()) {
            NoPlacesMessage(Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(touristPlaces, key = { _, place -> place.id }) { index, place ->
                    TouristPlaceRow(
                        place = place,
                        index = index,
                        onClick = {
                            onPlaceClick("http://maps.apple.com/?q=${place.location.latitude},${place.location.longitude}")
                        }
                    )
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
