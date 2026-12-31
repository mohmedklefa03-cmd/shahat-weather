package ly.nidaa.app.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.LibyanCity

object LibyaLocationHelper {

    data class DetectionResult(
        val city: LibyanCity,
        val distanceKm: Double,
        val isTravelSuggestion: Boolean
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun detectNearestCityOffline(
        context: Context,
        currentCityId: String
    ): DetectionResult? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )
        var bestLocation: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (bestLocation == null || loc.time > bestLocation.time) {
                bestLocation = loc
            }
        }
        val loc = bestLocation ?: return null
        // Verify location is reasonably inside or near Libya bounds (18..34 N, 8..27 E)
        if (loc.latitude !in 18.0..34.5 || loc.longitude !in 8.0..27.0) {
            return null
        }
        val (nearest, distKm) = LibyaCities.nearestCity(loc.latitude, loc.longitude)
        val currentCity = LibyaCities.byId(currentCityId)
        val distFromCurrent = LibyaCities.distanceKm(
            loc.latitude, loc.longitude,
            currentCity.latitude, currentCity.longitude
        )
        return DetectionResult(
            city = nearest,
            distanceKm = distKm,
            isTravelSuggestion = nearest.id != currentCityId && distFromCurrent > 25.0
        )
    }
}
