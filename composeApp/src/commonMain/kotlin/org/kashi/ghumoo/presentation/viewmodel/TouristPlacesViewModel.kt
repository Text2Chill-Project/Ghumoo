package org.kashi.ghumoo.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.LocationSuggestion
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.repository.TouristPlacesRepository

data class TouristPlacesUiState(
    val isLoading: Boolean = false,
    val touristPlaces: List<TouristPlace> = emptyList(),
    val selectedLocation: Location? = null,
    val errorMessage: String? = null,
    val locationSuggestions: List<LocationSuggestion> = emptyList(),
    val isSearchingLocations: Boolean = false
)

class TouristPlacesViewModel(
    private val repository: TouristPlacesRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(TouristPlacesUiState())
    val uiState: StateFlow<TouristPlacesUiState> = _uiState.asStateFlow()

    fun searchTouristPlaces(location: Location) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                selectedLocation = location,
                errorMessage = null
            )
            
            try {
                println("HHHHHH LOCATION: $location")
                val places = repository.getTouristPlaces(location)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    touristPlaces = places
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to load tourist places: ${e.message}"
                )
            }
        }
    }

    fun searchLocations(query: String) {
        if (query.length < 3) {
            _uiState.value = _uiState.value.copy(locationSuggestions = emptyList())
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearchingLocations = true)
            
            try {
                val suggestions = repository.searchLocations(query)
                _uiState.value = _uiState.value.copy(
                    locationSuggestions = suggestions,
                    isSearchingLocations = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSearchingLocations = false,
                    errorMessage = "Failed to search locations: ${e.message}"
                )
            }
        }
    }

    fun selectLocation(suggestion: LocationSuggestion) {
        val location = Location(suggestion.latitude, suggestion.longitude, suggestion.name, suggestion.address)
        searchTouristPlaces(location)
        _uiState.value = _uiState.value.copy(locationSuggestions = emptyList())
    }

    fun getCurrentLocation() {
        viewModelScope.launch {
            try {
                val location = org.kashi.ghumoo.service.getCurrentLocation()
                if (location != null) {
                    // Get place details from coordinates using reverse geocoding
                    val placeDetails = repository.getPlaceFromCoordinates(location.latitude, location.longitude)
                    println("HHHHHHHH PLCAES $placeDetails")
                    val suggestion = LocationSuggestion(
                        name = placeDetails?.name ?: "Current Location",
                        address = placeDetails?.address ?: "Your current location",
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                    selectLocation(suggestion)
                } else {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "Unable to get current location"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Failed to get location: ${e.message}"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}