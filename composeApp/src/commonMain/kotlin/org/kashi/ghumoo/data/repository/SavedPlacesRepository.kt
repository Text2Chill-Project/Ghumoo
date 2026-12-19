package org.kashi.ghumoo.data.repository

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.SavedLocationList
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.generateUuid
import org.kashi.ghumoo.getCurrentTimestamp
import org.kashi.ghumoo.getFormattedDate
import org.kashi.ghumoo.service.LocalStorage

class SavedPlacesRepository(
    private val storage: LocalStorage = LocalStorage()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val KEY_SAVED_LISTS = "saved_location_lists"

    fun getAllLists(): List<SavedLocationList> {
        val raw = storage.getString(KEY_SAVED_LISTS) ?: return emptyList()
        return try {
            json.decodeFromString<List<SavedLocationList>>(raw).sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persistLists(lists: List<SavedLocationList>) {
        try {
            val encoded = json.encodeToString(lists)
            storage.putString(KEY_SAVED_LISTS, encoded)
        } catch (e: Exception) {
            println("Error saving lists: ${e.message}")
        }
    }

    fun saveNewList(
        title: String,
        location: Location?,
        places: List<TouristPlace>
    ): SavedLocationList {
        val lists = getAllLists().toMutableList()
        val defaultTitle = location?.name?.trim()?.ifEmpty { "My Saved Trip" } ?: "My Saved Trip"
        val finalTitle = title.trim().ifEmpty { defaultTitle }

        val newList = SavedLocationList(
            id = generateUuid(),
            title = finalTitle,
            searchLocationName = location?.name ?: finalTitle,
            searchLatitude = location?.latitude ?: 0.0,
            searchLongitude = location?.longitude ?: 0.0,
            dateString = getFormattedDate(),
            createdAt = getCurrentTimestamp(),
            places = places
        )

        lists.add(0, newList)
        persistLists(lists)
        return newList
    }

    fun deleteList(listId: String) {
        val lists = getAllLists().filterNot { it.id == listId }
        persistLists(lists)
    }

    fun removePlaceFromList(listId: String, placeId: String) {
        val lists = getAllLists().map { list ->
            if (list.id == listId) {
                list.copy(places = list.places.filterNot { it.id == placeId })
            } else {
                list
            }
        }
        persistLists(lists)
    }

    fun renameList(listId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        val lists = getAllLists().map { list ->
            if (list.id == listId) {
                list.copy(title = trimmed)
            } else {
                list
            }
        }
        persistLists(lists)
    }
}
