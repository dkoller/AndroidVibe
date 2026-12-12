package io.github.dkoller.androidvibe.info

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface LocationState {
    data object Searching : LocationState
    data object PermissionDenied : LocationState
    data object TurnedOff : LocationState
    data class Known(val latitude: Double, val longitude: Double, val place: String?) : LocationState
}

private val minutes = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val seconds = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")

/** [buildTimeMillis] and [buildNumber] are 0 for a build made outside GitHub Actions. */
fun formatBuilt(buildTimeMillis: Long, buildNumber: Int, zone: ZoneId): String =
    if (buildNumber <= 0) "local build"
    else "${minutes.format(Instant.ofEpochMilli(buildTimeMillis).atZone(zone))} (build $buildNumber)"

fun formatTime(millis: Long, zone: ZoneId): String =
    seconds.format(Instant.ofEpochMilli(millis).atZone(zone))

fun formatPlace(locality: String?, country: String?): String? =
    listOf(locality, country).filterNot { it.isNullOrBlank() }.joinToString(", ").ifEmpty { null }

fun formatLocation(state: LocationState): String = when (state) {
    LocationState.Searching -> "searching…"
    LocationState.PermissionDenied -> "permission denied"
    LocationState.TurnedOff -> "turned off on this phone"
    is LocationState.Known -> {
        val coords = String.format(Locale.ROOT, "%.4f, %.4f", state.latitude, state.longitude)
        if (state.place != null) "${state.place} · $coords" else coords
    }
}
