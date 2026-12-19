package org.kashi.ghumoo.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedLocationList(
    val id: String,
    val title: String,
    val searchLocationName: String = "",
    val searchLatitude: Double = 0.0,
    val searchLongitude: Double = 0.0,
    val dateString: String = "",
    val createdAt: Long = 0L,
    val places: List<TouristPlace> = emptyList()
)
