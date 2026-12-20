package org.kashi.ghumoo.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.LocationSuggestion
import org.kashi.ghumoo.data.model.SavedLocationList
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.repository.TouristPlacesRepository
import org.kashi.ghumoo.data.repository.UserErrors
import org.kashi.ghumoo.data.repository.toUserFacing

/** Where the "find tourist places" flow currently is. Drives the loading/error screen. */
sealed interface PlacesStatus {
    data object Idle : PlacesStatus
    data object LocatingUser : PlacesStatus
    data class Loading(val locationName: String) : PlacesStatus
    data object Success : PlacesStatus
    data class Empty(val locationName: String) : PlacesStatus
    data class Error(val title: String, val message: String) : PlacesStatus

    val isInProgress: Boolean get() = this is LocatingUser || this is Loading
}

data class TouristPlacesUiState(
    val placesStatus: PlacesStatus = PlacesStatus.Idle,
    val touristPlaces: List<TouristPlace> = emptyList(),
    /** Data source the results must be shown with (e.g. "Google Maps"); null when none is needed. */
    val attribution: String? = null,
    val selectedLocation: Location? = null,
    // Location autocomplete
    val locationSuggestions: List<LocationSuggestion> = emptyList(),
    val isSearchingLocations: Boolean = false,
    /** The query the current [locationSuggestions] belong to; used to show "no results". */
    val suggestionsQuery: String = "",
    val suggestionsError: String? = null
)

class TouristPlacesViewModel(
    private val repository: TouristPlacesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TouristPlacesUiState())
    val uiState: StateFlow<TouristPlacesUiState> = _uiState.asStateFlow()

    private var suggestionsJob: Job? = null
    private var placesJob: Job? = null

    /** What to re-run when the user taps "Try again". Null means "use current location". */
    private var lastRequest: Location? = null

    // region Tourist places

    fun searchTouristPlaces(location: Location) {
        lastRequest = location
        startPlacesJob(PlacesStatus.Loading(location.name)) { fetchPlaces(location) }
    }

    fun searchCurrentLocation() {
        lastRequest = null
        startPlacesJob(PlacesStatus.LocatingUser) {
            val coords = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                org.kashi.ghumoo.service.getCurrentLocation()
            } ?: throw UserErrors.locationUnavailable()

            val place = repository.getPlaceFromCoordinates(coords.latitude, coords.longitude)
            val location = Location(
                latitude = coords.latitude,
                longitude = coords.longitude,
                name = place?.name ?: "Your location",
                address = place?.address.orEmpty()
            )
            // A retry should reuse the coordinates we already have instead of locating again.
            lastRequest = location
            fetchPlaces(location)
        }
    }

    fun retry() {
        val request = lastRequest
        if (request != null) searchTouristPlaces(request) else searchCurrentLocation()
    }

    /** Stops an in-flight search (user pressed back / cancel). */
    fun cancelPlacesSearch() {
        if (!_uiState.value.placesStatus.isInProgress) return
        placesJob?.cancel()
        _uiState.update { it.copy(placesStatus = PlacesStatus.Idle) }
    }

    /** Called once the UI has reacted to a final status, so it isn't handled twice. */
    fun acknowledgePlacesStatus() {
        _uiState.update { it.copy(placesStatus = PlacesStatus.Idle) }
    }

    fun selectLocation(suggestion: LocationSuggestion) {
        clearSuggestions()
        searchTouristPlaces(
            Location(
                latitude = suggestion.latitude,
                longitude = suggestion.longitude,
                name = suggestion.name,
                address = suggestion.address
            )
        )
    }

    fun loadSavedPlacesOnMap(savedList: SavedLocationList) {
        placesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedLocation = Location(
                    latitude = savedList.searchLatitude,
                    longitude = savedList.searchLongitude,
                    name = savedList.title,
                    address = savedList.searchLocationName
                ),
                touristPlaces = savedList.places,
                // Saved places matched on Google Maps still carry Maps data, so keep crediting it.
                attribution = if (savedList.places.any { p -> p.verified || p.placeId != null }) GOOGLE_MAPS else null,
                placesStatus = PlacesStatus.Idle
            )
        }
    }

    private suspend fun fetchPlaces(location: Location) {
        _uiState.update {
            it.copy(placesStatus = PlacesStatus.Loading(location.name), selectedLocation = location)
        }
        val result = repository.getTouristPlaces(location)
        val places = result.places
        _uiState.update {
            it.copy(
                touristPlaces = places,
                attribution = result.attribution,
                placesStatus = if (places.isEmpty()) PlacesStatus.Empty(location.name) else PlacesStatus.Success
            )
        }
    }

    private fun startPlacesJob(initialStatus: PlacesStatus, block: suspend () -> Unit) {
        placesJob?.cancel()
        // Set synchronously so the loading screen never sees a stale status from a previous search.
        _uiState.update { it.copy(placesStatus = initialStatus) }
        placesJob = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = e.toUserFacing()
                _uiState.update {
                    it.copy(placesStatus = PlacesStatus.Error(error.title, error.message))
                }
            }
        }
    }

    // endregion

    // region Location autocomplete

    fun searchLocations(query: String) {
        val trimmed = query.trim()
        suggestionsJob?.cancel()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            clearSuggestions()
            return
        }

        suggestionsJob = viewModelScope.launch {
            delay(350) // Debounce keystrokes
            _uiState.update { it.copy(isSearchingLocations = true, suggestionsError = null) }
            try {
                val suggestions = repository.searchLocations(trimmed)
                _uiState.update {
                    it.copy(
                        locationSuggestions = suggestions,
                        suggestionsQuery = trimmed,
                        isSearchingLocations = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        locationSuggestions = emptyList(),
                        suggestionsQuery = trimmed,
                        isSearchingLocations = false,
                        suggestionsError = e.toUserFacing().message
                    )
                }
            }
        }
    }

    fun clearSuggestions() {
        suggestionsJob?.cancel()
        _uiState.update {
            it.copy(
                locationSuggestions = emptyList(),
                isSearchingLocations = false,
                suggestionsQuery = "",
                suggestionsError = null
            )
        }
    }

    // endregion

    companion object {
        const val MIN_QUERY_LENGTH = 3
        private const val LOCATION_TIMEOUT_MS = 20_000L
        private const val GOOGLE_MAPS = "Google Maps"
    }
}
