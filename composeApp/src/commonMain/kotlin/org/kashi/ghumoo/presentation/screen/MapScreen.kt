package org.kashi.ghumoo.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.model.Location

@Composable
expect fun MapScreen(
    touristPlaces: List<TouristPlace>,
    selectedLocation: Location?,
    onPlaceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSaveList: ((title: String) -> Unit)? = null
)
