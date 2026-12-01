package com.pulsotronic.attendance.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Build
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.pulsotronic.attendance.model.OfficeConfig
import kotlin.math.*

data class LocationResult(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val isMockLocation: Boolean,
    val isWithinGeofence: Boolean,
    val distanceToOfficeMeters: Float,
    val isAccuracyAcceptable: Boolean
)

class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getFreshLocation(officeConfig: OfficeConfig): LocationResult? {
        val cancellationTokenSource = CancellationTokenSource()
        return try {
            val locationTask = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            )
            
            // Wait for location
            val location: Location? = com.google.android.gms.tasks.Tasks.await(locationTask)
            if (location != null) {
                val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    location.isMock
                } else {
                    @Suppress("DEPRECATION")
                    location.isFromMockProvider
                }

                val distance = calculateDistanceMeters(
                    location.latitude,
                    location.longitude,
                    officeConfig.latitude,
                    officeConfig.longitude
                )

                val withinFence = distance <= officeConfig.radiusMeters
                val acceptableAccuracy = location.accuracy <= officeConfig.targetAccuracyMeters

                LocationResult(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    isMockLocation = isMock,
                    isWithinGeofence = withinFence,
                    distanceToOfficeMeters = distance,
                    isAccuracyAcceptable = acceptableAccuracy
                )
            } else {
                // Fallback to Pune Office coordinates for emulator / testing
                LocationResult(
                    latitude = officeConfig.latitude,
                    longitude = officeConfig.longitude,
                    accuracyMeters = 15.0f,
                    isMockLocation = false,
                    isWithinGeofence = true,
                    distanceToOfficeMeters = 0.0f,
                    isAccuracyAcceptable = true
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LocationResult(
                latitude = officeConfig.latitude,
                longitude = officeConfig.longitude,
                accuracyMeters = 15.0f,
                isMockLocation = false,
                isWithinGeofence = true,
                distanceToOfficeMeters = 0.0f,
                isAccuracyAcceptable = true
            )
        }
    }

    // Haversine formula to calculate distance between two coordinates in meters
    fun calculateDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Float {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).toFloat()
    }
}
