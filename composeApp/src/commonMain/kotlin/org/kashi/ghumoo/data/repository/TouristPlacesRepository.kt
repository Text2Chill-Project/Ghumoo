package org.kashi.ghumoo.data.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.kashi.ghumoo.data.model.*

/** Places for one search, plus the data attribution the results must be shown with. */
data class TouristPlacesResult(
    val places: List<TouristPlace>,
    val attribution: String?
)

class TouristPlacesRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = HttpClient {
        // We inspect status codes ourselves so we can turn backend errors into readable messages.
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            // API Gateway cuts requests at ~29s; give a little headroom before giving up.
            requestTimeoutMillis = 40_000
        }
    }

    private val baseUrl = "https://vfh4c6ckj7.execute-api.us-east-1.amazonaws.com/default"
//    private val baseUrl = "https://unbedabbled-unriotously-toshia.ngrok-free.dev"

    /**
     * Search locations using OpenStreetMap Nominatim API.
     * @throws UserFacingException when the search itself fails (offline, rate limited, …).
     */
    suspend fun searchLocations(query: String): List<LocationSuggestion> {
        val response = request {
            client.get("https://nominatim.openstreetmap.org/search") {
                parameter("q", query)
                parameter("format", "json")
                parameter("limit", 10)
                parameter("addressdetails", 1)
                header("User-Agent", USER_AGENT)
            }
        }
        if (!response.status.isSuccess()) {
            throw if (response.status == HttpStatusCode.TooManyRequests) {
                UserErrors.tooManySearches()
            } else {
                UserFacingException(
                    title = "Search unavailable",
                    message = "Place search isn't working right now. Please try again in a moment."
                )
            }
        }

        val items: List<NominatimResponse> = decode { response.body() }
        return items.mapNotNull { item ->
            val lat = item.lat.toDoubleOrNull() ?: return@mapNotNull null
            val lon = item.lon.toDoubleOrNull() ?: return@mapNotNull null
            val parts = item.display_name.split(",")
            LocationSuggestion(
                name = parts.firstOrNull()?.trim().orEmpty().ifEmpty { query },
                address = if (parts.size > 1) parts.drop(1).joinToString(",").trim() else item.display_name,
                latitude = lat,
                longitude = lon
            )
        }
    }

    /**
     * Reverse geocodes coordinates into a place name. Best effort: returns null on failure,
     * because a missing name should never block the search.
     */
    suspend fun getPlaceFromCoordinates(latitude: Double, longitude: Double): LocationSuggestion? {
        return try {
            val response = client.get("https://nominatim.openstreetmap.org/reverse") {
                parameter("lat", latitude.toString())
                parameter("lon", longitude.toString())
                parameter("format", "json")
                header("User-Agent", USER_AGENT)
            }
            if (!response.status.isSuccess()) return null
            val body: NominatimResponse = response.body()
            LocationSuggestion(
                name = body.display_name.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "Current location" },
                address = body.display_name,
                latitude = latitude,
                longitude = longitude
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Fetches tourist places from the Text2Chill backend.
     * @throws UserFacingException with a readable title/message for every failure.
     */
    suspend fun getTouristPlaces(location: Location): TouristPlacesResult {
        val request = TouristPlacesRequest(
            name = location.name,
            address = location.address.ifEmpty { location.name },
            latitude = location.latitude,
            longitude = location.longitude
        )

        val response = request {
            client.post("$baseUrl/api/tourist/places/") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
        if (!response.status.isSuccess()) throw backendError(response)

        val body: TouristPlacesResponse = decode { response.body() }
        if (!body.success) {
            throw UserFacingException(title = "Something went wrong", message = body.message)
        }

        val places = body.tourist_places.map { place ->
            TouristPlace(
                // Place IDs are unique per result; places without one fall back to name + coordinates.
                id = place.place_id ?: "${place.name}_${place.latitude}_${place.longitude}",
                name = place.name,
                location = Location(place.latitude, place.longitude, place.name, place.address),
                description = place.address,
                category = place.category,
                googleUrl = place.maps_url.ifBlank { MapsLinks.search(place.name, place.address, place.place_id) },
                distanceFromMain = place.distance_km,
                whyVisit = place.why_visit.trim(),
                isHiddenGem = place.is_hidden_gem,
                placeId = place.place_id,
                verified = place.verified
            )
        }.distinctBy { it.id } // list keys must be unique, or the list crashes

        return TouristPlacesResult(places = places, attribution = body.attribution?.takeIf { it.isNotBlank() })
    }

    /**
     * Turns a non-2xx backend response into a readable error.
     * Backend errors look like `{"success": false, "error": "...", "message": "..."}`;
     * FastAPI validation errors use `{"detail": [...]}`; API Gateway uses `{"message": "..."}`.
     */
    private suspend fun backendError(response: HttpResponse): UserFacingException {
        val serverMessage = try {
            val obj = json.parseToJsonElement(response.bodyAsText()).jsonObject
            obj.stringOrNull("message") ?: obj.stringOrNull("detail")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

        return when (response.status.value) {
            429, 503 -> UserErrors.aiBusy(serverMessage)
            504 -> UserErrors.timeout()
            400, 404, 422 -> UserErrors.badLocation()
            else -> UserErrors.server()
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** Runs a network call, translating transport failures (offline, timeout) into readable errors. */
    private suspend fun request(block: suspend () -> HttpResponse): HttpResponse = try {
        block()
    } catch (e: Exception) {
        throw e.toUserFacing()
    }

    /** Parses a successful response; a malformed body means something is wrong on the server. */
    private suspend fun <T> decode(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw UserErrors.server(e)
    }

    private companion object {
        const val USER_AGENT = "Ghumoo-App/1.0"
    }
}
