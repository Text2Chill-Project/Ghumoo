package org.kashi.ghumoo.data.model

import io.ktor.http.encodeURLParameter

/** Google Maps URLs (https://developers.google.com/maps/documentation/urls/get-started). */
object MapsLinks {
    private const val BASE = "https://www.google.com/maps"

    /** Search link used when the backend didn't send one (older backend deployments). */
    fun search(name: String, address: String = "", placeId: String? = null): String {
        val query = if (placeId != null) name else listOf(name, address).filter { it.isNotBlank() }.joinToString(", ")
        return buildString {
            append("$BASE/search/?api=1&query=").append(query.encodeURLParameter())
            if (placeId != null) append("&query_place_id=").append(placeId.encodeURLParameter())
        }
    }
}

/** Turn-by-turn directions from wherever the user is now. */
fun TouristPlace.directionsUrl(): String = buildString {
    append("https://www.google.com/maps/dir/?api=1&destination=")
    if (verified || placeId != null) {
        // Exact Maps location: coordinates as the destination, place ID to pick the right entrance/name.
        append("${location.latitude},${location.longitude}")
        placeId?.let { append("&destination_place_id=").append(it.encodeURLParameter()) }
    } else {
        // Approximate coordinates can be a few km off; let Google Maps find the place by name.
        append(listOf(name, description).filter { it.isNotBlank() }.joinToString(", ").encodeURLParameter())
    }
}

/** Link that shows the place in Google Maps; rebuilt for places saved before links were stored. */
fun TouristPlace.mapsUrl(): String = googleUrl.ifBlank { MapsLinks.search(name, description, placeId) }
