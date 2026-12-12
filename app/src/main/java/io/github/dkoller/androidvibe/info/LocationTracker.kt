package io.github.dkoller.androidvibe.info

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.resume

private const val INTERVAL_MS = 10_000L
private const val GEOCODE_AGAIN_AFTER_METERS = 200f

/**
 * Live location while the observing screen is visible (STARTED); stops in the background.
 * Add it as a lifecycle observer; call [refresh] after a permission answer or a return from settings.
 */
class LocationTracker(
    private val context: Context,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    private val _state = MutableStateFlow<LocationState>(LocationState.Searching)
    val state: StateFlow<LocationState> = _state.asStateFlow()

    private val client = LocationServices.getFusedLocationProviderClient(context)
    private var visible = false
    private var updating = false
    private var geocoding = false
    private var placeFor: Location? = null
    private var place: String? = null

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let(::onFix)
        }
    }

    /** Location switched on/off (e.g. from Quick Settings) while the app stays on screen. */
    private val providersChanged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    override fun onStart(owner: LifecycleOwner) {
        visible = true
        ContextCompat.registerReceiver(
            context,
            providersChanged,
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refresh()
    }

    override fun onResume(owner: LifecycleOwner) = refresh() // e.g. back from the settings app

    override fun onStop(owner: LifecycleOwner) {
        if (!visible) return
        visible = false
        context.unregisterReceiver(providersChanged)
        stopUpdates()
    }

    fun hasPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun refresh() {
        if (!visible) return
        if (!hasPermission()) {
            stopUpdates()
            _state.value = LocationState.PermissionDenied
            return
        }
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
            stopUpdates()
            _state.value = LocationState.TurnedOff
            return
        }
        if (_state.value !is LocationState.Known) _state.value = LocationState.Searching
        startUpdates()
    }

    @SuppressLint("MissingPermission") // checked in refresh()
    private fun startUpdates() {
        if (updating) return
        updating = true
        client.lastLocation.addOnSuccessListener { it?.let(::onFix) }
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, INTERVAL_MS).build()
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun stopUpdates() {
        if (!updating) return
        client.removeLocationUpdates(callback)
        updating = false
    }

    private fun onFix(location: Location) {
        if (!updating) return // late result after stop
        val near = placeFor?.let { it.distanceTo(location) < GEOCODE_AGAIN_AFTER_METERS } == true
        _state.value = LocationState.Known(location.latitude, location.longitude, if (near) place else null)
        if (!near) geocode(location)
    }

    private fun geocode(location: Location) {
        if (geocoding || !Geocoder.isPresent()) return
        geocoding = true
        scope.launch {
            val address = withContext(Dispatchers.IO) { lookup(location) }
            geocoding = false
            val name = address?.let { formatPlace(it.locality ?: it.subAdminArea, it.countryName) }
            if (name == null) return@launch // offline or nothing found: keep coordinates only, retry on next fix
            placeFor = location
            place = name
            val current = _state.value
            if (current is LocationState.Known && location.distanceTo(current.asLocation()) < GEOCODE_AGAIN_AFTER_METERS) {
                _state.value = current.copy(place = name)
            }
        }
    }

    private suspend fun lookup(location: Location): Address? {
        val geocoder = Geocoder(context)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(location.latitude, location.longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.firstOrNull())
                        override fun onError(errorMessage: String?) = cont.resume(null)
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun LocationState.Known.asLocation() = Location("state").also {
        it.latitude = latitude
        it.longitude = longitude
    }
}
