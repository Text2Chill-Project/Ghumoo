package org.kashi.ghumoo.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.SavedLocationList
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.repository.SavedPlacesRepository

class SavedPlacesViewModel(
    private val repository: SavedPlacesRepository
) : ViewModel() {

    private val _savedLists = MutableStateFlow<List<SavedLocationList>>(emptyList())
    val savedLists: StateFlow<List<SavedLocationList>> = _savedLists.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        loadSavedLists()
    }

    fun loadSavedLists() {
        viewModelScope.launch {
            _savedLists.value = repository.getAllLists()
        }
    }

    fun saveList(title: String, location: Location?, places: List<TouristPlace>) {
        viewModelScope.launch {
            // Confirmation is shown by the caller (results screen), so no message here.
            repository.saveNewList(title.trim(), location, places)
            loadSavedLists()
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch {
            repository.deleteList(listId)
            loadSavedLists()
            _message.value = "Trip deleted"
        }
    }

    fun removePlaceFromList(listId: String, placeId: String) {
        viewModelScope.launch {
            repository.removePlaceFromList(listId, placeId)
            loadSavedLists()
        }
    }

    fun renameList(listId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameList(listId, newTitle.trim())
            loadSavedLists()
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
