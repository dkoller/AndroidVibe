package io.github.dkoller.androidvibe.feature.gps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.Locale

private class Sats(val inView: Int, val used: Int, val byConstellation: List<String>, val bestCn0: Float)

private fun summarize(status: GnssStatus): Sats {
    val groups = (0 until status.satelliteCount).groupBy { status.getConstellationType(it) }
    return Sats(
        inView = status.satelliteCount,
        used = (0 until status.satelliteCount).count { status.usedInFix(it) },
        byConstellation = groups.entries.sortedByDescending { it.value.size }.map { (type, idx) ->
            "${constellationName(type)}: ${idx.count { status.usedInFix(it) }} used of ${idx.size}"
        },
        bestCn0 = (0 until status.satelliteCount).maxOfOrNull { status.getCn0DbHz(it) } ?: 0f,
    )
}

@Composable
fun GpsScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature("android.hardware.location.gps")) {
        ScreenColumn { Note("This phone has no GPS.") }
        return
    }
    RequirePermissions(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        "Satellite details need precise location permission.",
        grantedWhen = listOf(Manifest.permission.ACCESS_FINE_LOCATION),
    ) {
        GpsContent()
    }
}

@SuppressLint("MissingPermission") // RequirePermissions
@Composable
private fun GpsContent() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    val enabled = rememberLive { LocationManagerCompat.isLocationEnabled(manager) }
    var sats by remember { mutableStateOf<Sats?>(null) }
    var fix by remember { mutableStateOf<Location?>(null) }
    var firstFixSeconds by remember { mutableStateOf<Float?>(null) }

    LifecycleStartEffect(enabled) {
        val gnss = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) { sats = summarize(status) }
            override fun onFirstFix(ttffMillis: Int) { firstFixSeconds = ttffMillis / 1000f }
        }
        // All four methods: below Android 11 the provider callbacks are abstract (a lambda would crash).
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) { fix = location }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        if (enabled) {
            manager.registerGnssStatusCallback(gnss, Handler(Looper.getMainLooper()))
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, listener, Looper.getMainLooper())
        }
        onStopOrDispose {
            manager.unregisterGnssStatusCallback(gnss)
            manager.removeUpdates(listener)
        }
    }

    ScreenColumn {
        if (!enabled) {
            Note("Location is turned off.")
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Open location settings") }
            return@ScreenColumn
        }
        Note("GPS works best outdoors with a clear view of the sky. Indoors it can take minutes or never get a fix.")
        SectionTitle("Satellites")
        val s = sats
        if (s == null) {
            ValueRow("In view", "searching…")
        } else {
            ValueRow("In view", "${s.inView}")
            ValueRow("Used for fix", "${s.used}")
            ValueRow("Best signal", String.format(Locale.ROOT, "%.0f dB-Hz", s.bestCn0))
            s.byConstellation.forEach { Text(it) }
        }
        SectionTitle("Position")
        val f = fix
        if (f == null) {
            ValueRow("Fix", "none yet")
        } else {
            ValueRow("Coordinates", String.format(Locale.ROOT, "%.5f, %.5f", f.latitude, f.longitude))
            ValueRow("Accuracy", if (f.hasAccuracy()) String.format(Locale.ROOT, "± %.0f m", f.accuracy) else "unknown")
            ValueRow("Altitude", if (f.hasAltitude()) String.format(Locale.ROOT, "%.0f m", f.altitude) else "unknown")
            ValueRow("Speed", if (f.hasSpeed()) String.format(Locale.ROOT, "%.1f km/h", f.speed * 3.6) else "unknown")
            ValueRow("Heading", if (f.hasBearing()) String.format(Locale.ROOT, "%.0f°", f.bearing) else "unknown")
        }
        firstFixSeconds?.let { ValueRow("Time to fix", String.format(Locale.ROOT, "%.1f s", it)) }
    }
}
