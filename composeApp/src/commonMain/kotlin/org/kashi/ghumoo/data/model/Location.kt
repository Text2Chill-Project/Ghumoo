package org.kashi.ghumoo.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Location(
    val latitude: Double,
    val longitude: Double,
    val name: String = "",
    val address: String = ""
)

/**
 * A place to visit. Also stored on the phone inside saved trips, so every field added later
 * must have a default: trips saved by older app versions still have to load.
 */
@Serializable
data class TouristPlace(
    val id: String,
    val name: String,
    val location: Location,
    /** The place's address. */
    val description: String = "",
    val rating: Double = 0.0,
    /** One of [PlaceCategory] keys; older saved trips may hold other values. */
    val category: String = "",
    /** Opens the place in Google Maps (the exact place when [placeId] is known). */
    val googleUrl: String = "",
    /** Straight-line distance from the searched location, in km. */
    val distanceFromMain: Double = 0.0,
    /** One line on why it's worth a visit. */
    val whyVisit: String = "",
    /** A lesser-known spot rather than a must-see. */
    val isHiddenGem: Boolean = false,
    /** Google Maps place ID, when the backend matched the place on Google Maps. */
    val placeId: String? = null,
    /** True when the location and address come from Google Maps; false means approximate. */
    val verified: Boolean = false
) {
    val placeCategory: PlaceCategory get() = PlaceCategory.from(category)
}

/** Categories the backend sends. Unknown values (e.g. from older saved trips) map to [Other]. */
enum class PlaceCategory(val key: String, val label: String) {
    Heritage("heritage", "Heritage"),
    Religious("religious", "Spiritual"),
    Museum("museum", "Museum"),
    Nature("nature", "Nature"),
    Waterfall("waterfall", "Waterfall"),
    Lake("lake", "Lakes & ghats"),
    Viewpoint("viewpoint", "Viewpoint"),
    Market("market", "Market"),
    Experience("experience", "Experience"),
    Other("other", "Attraction");

    companion object {
        fun from(key: String): PlaceCategory =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: Other
    }
}

@Serializable
data class OverpassResponse(
    val elements: List<OverpassElement>
)

@Serializable
data class OverpassElement(
    val type: String,
    val id: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val tags: Map<String, String> = emptyMap()
)

@Serializable
data class LocationSuggestion(
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class NominatimResponse(
    val display_name: String,
    val lat: String,
    val lon: String
)

@Serializable
data class DistanceMatrixResponse(
    val rows: List<DistanceMatrixRow>
)

@Serializable
data class DistanceMatrixRow(
    val elements: List<DistanceMatrixElement>
)

@Serializable
data class DistanceMatrixElement(
    val distance: DistanceInfo? = null,
    val duration: DurationInfo? = null,
    val status: String
)

@Serializable
data class DistanceInfo(
    val text: String,
    val value: Int
)

@Serializable
data class DurationInfo(
    val text: String,
    val value: Int
)

@Serializable
data class GooglePlacesResponse(
    val results: List<GooglePlace>,
    val status: String
)

@Serializable
data class GooglePlace(
    val place_id: String,
    val name: String,
    val geometry: PlaceGeometry,
    val types: List<String>,
    val rating: Double? = null,
    val vicinity: String? = null
)

@Serializable
data class PlaceGeometry(
    val location: PlaceLocation
)

@Serializable
data class PlaceLocation(
    val lat: Double,
    val lng: Double
)

@Serializable
data class GoogleAutocompleteResponse(
    val predictions: List<GooglePrediction>,
    val status: String
)

@Serializable
data class GooglePrediction(
    val place_id: String,
    val description: String
)

@Serializable
data class GooglePlaceDetailsResponse(
    val result: GooglePlaceDetails,
    val status: String
)

@Serializable
data class GooglePlaceDetails(
    val name: String,
    val geometry: PlaceGeometry,
    val formatted_address: String? = null
)

@Serializable
data class TouristPlacesRequest(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class TouristPlacesResponse(
    val success: Boolean,
    val message: String,
    val main_location: MainLocationResponse,
    val tourist_places: List<TouristPlaceResponse>,
    val total_places: Int = 0,
    /** "Google Maps" when the results use Google Maps data; must be shown with them. */
    val attribution: String? = null
)

@Serializable
data class MainLocationResponse(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class TouristPlaceResponse(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distance_km: Double,
    // Added in the Dec 2026 backend. Defaults keep the app working with older deployments.
    val category: String = "other",
    val why_visit: String = "",
    val is_hidden_gem: Boolean = false,
    val place_id: String? = null,
    val verified: Boolean = false,
    val maps_url: String = ""
)

@Serializable
data class GoogleGeocodingResponse(
    val results: List<GoogleGeocodingResult>,
    val status: String
)

@Serializable
data class GoogleGeocodingResult(
    val formatted_address: String,
    val geometry: PlaceGeometry
)