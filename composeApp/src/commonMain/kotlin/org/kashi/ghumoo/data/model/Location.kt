package org.kashi.ghumoo.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Location(
    val latitude: Double,
    val longitude: Double,
    val name: String = "",
    val address: String = ""
)

@Serializable
data class TouristPlace(
    val id: String,
    val name: String,
    val location: Location,
    val description: String = "",
    val rating: Double = 0.0,
    val category: String = "",
    val googleUrl: String = "",
    val distanceFromMain: Double = 0.0
)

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
    val total_places: Int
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
    val distance_km: Double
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