package org.kashi.ghumoo.data.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.kashi.ghumoo.data.model.*
import io.ktor.http.*

class TouristPlacesRepository {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
    
    private val baseUrl = "https://vfh4c6ckj7.execute-api.us-east-1.amazonaws.com/default"

    suspend fun searchLocations(query: String): List<LocationSuggestion> {
        return try {
            val response: GoogleAutocompleteResponse = client.get("https://maps.googleapis.com/maps/api/place/autocomplete/json") {
                parameter("input", query)
                parameter("key", "AIzaSyBqrvEAgU_QFQD4PoYFJtFM6Ywl_-1dPzs")
            }.body()
            
            response.predictions.take(10).mapNotNull { prediction ->
                try {
                    val detailsResponse: GooglePlaceDetailsResponse = client.get("https://maps.googleapis.com/maps/api/place/details/json") {
                        parameter("place_id", prediction.place_id)
                        parameter("key", "AIzaSyBqrvEAgU_QFQD4PoYFJtFM6Ywl_-1dPzs")
                        parameter("fields", "name,geometry,formatted_address")
                    }.body()
                    
                    LocationSuggestion(
                        name = detailsResponse.result.name,
                        address = detailsResponse.result.formatted_address ?: prediction.description,
                        latitude = detailsResponse.result.geometry.location.lat,
                        longitude = detailsResponse.result.geometry.location.lng
                    )
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPlaceFromCoordinates(latitude: Double, longitude: Double): LocationSuggestion? {
        return try {
            val response: GoogleGeocodingResponse = client.get("https://maps.googleapis.com/maps/api/geocode/json") {
                parameter("latlng", "$latitude,$longitude")
                parameter("key", "AIzaSyBqrvEAgU_QFQD4PoYFJtFM6Ywl_-1dPzs")
            }.body()
            
            val result = response.results.firstOrNull()
            if (result != null) {
                LocationSuggestion(
                    name = result.formatted_address.split(",").firstOrNull()?.trim() ?: "Current Location",
                    address = result.formatted_address,
                    latitude = latitude,
                    longitude = longitude
                )
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getTouristPlaces(location: Location, radiusKm: Double = 10.0): List<TouristPlace> {
        return try {
            val request = TouristPlacesRequest(
                name = location.name,
                address = location.address.ifEmpty { location.name },
                latitude = location.latitude,
                longitude = location.longitude
            )
            
            val response: TouristPlacesResponse = client.post("$baseUrl/api/tourist/places/") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
            
            response.tourist_places.map { place ->
                TouristPlace(
                    id = "${place.latitude}_${place.longitude}",
                    name = place.name,
                    location = Location(place.latitude, place.longitude, place.name, place.address),
                    description = place.address,
                    category = "attraction",
                    rating = 0.0,
                    googleUrl = "https://www.google.com/maps/search/?api=1&query=${place.latitude},${place.longitude}",
                    distanceFromMain = place.distance_km
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}