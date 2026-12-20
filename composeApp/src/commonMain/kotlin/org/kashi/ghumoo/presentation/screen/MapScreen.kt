package org.kashi.ghumoo.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.model.Location

/**
 * Results for a search or a saved trip.
 * @param attribution data source the results must be shown with (e.g. "Google Maps"), or null.
 */
@Composable
expect fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    attribution: String?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSaveList: ((title: String) -> Unit)? = null
)
