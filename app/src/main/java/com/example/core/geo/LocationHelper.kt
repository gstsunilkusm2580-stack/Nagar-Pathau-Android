package com.example.core.geo

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class GpsReading(
  val lat: Double,
  val lng: Double,
  val isInsideBarbardiya: Boolean,
  val nearestWard: Int,
  val usedDeviceGps: Boolean,
)

object LocationHelper {
  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentGpsOrFallback(context: Context): GpsReading {
    val client = LocationServices.getFusedLocationProviderClient(context)
    val location = suspendCancellableCoroutine { cont ->
      client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener { loc -> cont.resume(loc) }
        .addOnFailureListener { cont.resume(null) }
    }
    return if (location != null) {
      val lat = location.latitude
      val lng = location.longitude
      val inside = BarbardiyaBoundary.isInsideBarbardiya(lat, lng)
      GpsReading(
        lat = lat,
        lng = lng,
        isInsideBarbardiya = inside,
        nearestWard = BarbardiyaBoundary.findNearestWardNumber(lat, lng),
        usedDeviceGps = true,
      )
    } else {
      // Emulator/no-GPS fallback centered at Barbardiya Municipal Office (Ward 6)
      val def = BarbardiyaBoundary.landmarks.first { it.wardNumber == 6 }
      GpsReading(
        lat = def.lat,
        lng = def.lng,
        isInsideBarbardiya = true,
        nearestWard = def.wardNumber,
        usedDeviceGps = false,
      )
    }
  }

  fun openExternalGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      val fallback = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://maps.google.com/?q=$lat,$lng"),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      try {
        context.startActivity(fallback)
      } catch (_: Exception) {
        // Ignore if no browser/maps app installed on bare emulator
      }
    }
  }
}
