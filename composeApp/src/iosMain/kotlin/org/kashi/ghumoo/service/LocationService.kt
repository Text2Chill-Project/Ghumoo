package org.kashi.ghumoo.service

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import org.kashi.ghumoo.data.model.Location
import platform.CoreLocation.*
import platform.Foundation.NSError
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
actual suspend fun getCurrentLocation(): Location? {
    val locationManager = CLLocationManager()
    
    // Check if location services are enabled
    if (!CLLocationManager.locationServicesEnabled()) {
        return null
    }
    
    // Check and request authorization if needed
    val authStatus = CLLocationManager.authorizationStatus()
    if (authStatus == kCLAuthorizationStatusDenied || authStatus == kCLAuthorizationStatusRestricted) {
        return null
    }
    
    if (authStatus == kCLAuthorizationStatusNotDetermined) {
        locationManager.requestWhenInUseAuthorization()
        return null // Return null for now, user needs to try again after granting permission
    }
    
    return suspendCancellableCoroutine { continuation ->
        val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
            override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
                val location = didUpdateLocations.firstOrNull() as? CLLocation
                if (location != null) {
                    continuation.resume(
                        Location(
                            latitude = location.coordinate.latitude,
                            longitude = location.coordinate.longitude,
                            name = "Current Location",
                            address = "Your current location"
                        )
                    )
                    manager.stopUpdatingLocation()
                } else {
                    continuation.resume(null)
                }
            }
            
            override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
                continuation.resume(null)
                manager.stopUpdatingLocation()
            }
            
            override fun locationManager(manager: CLLocationManager, didChangeAuthorizationStatus: CLAuthorizationStatus) {
                if (didChangeAuthorizationStatus == kCLAuthorizationStatusDenied || 
                    didChangeAuthorizationStatus == kCLAuthorizationStatusRestricted) {
                    continuation.resume(null)
                    manager.stopUpdatingLocation()
                }
            }
        }
        
        continuation.invokeOnCancellation {
            locationManager.stopUpdatingLocation()
        }
        
        locationManager.delegate = delegate
        locationManager.desiredAccuracy = kCLLocationAccuracyBest
        locationManager.startUpdatingLocation()
    }
}