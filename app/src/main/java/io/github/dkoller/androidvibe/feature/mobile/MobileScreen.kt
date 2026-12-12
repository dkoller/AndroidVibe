package io.github.dkoller.androidvibe.feature.mobile

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive

private fun simStateName(state: Int) = when (state) {
    TelephonyManager.SIM_STATE_READY -> "ready"
    TelephonyManager.SIM_STATE_ABSENT -> "no SIM"
    TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN needed"
    TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK needed"
    else -> "unknown"
}

private class Mobile(val rows: List<Pair<String, String>>)

@Composable
fun MobileScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
        ScreenColumn { Note("This device has no mobile network.") }
        return
    }
    RequirePermissions(listOf(Manifest.permission.READ_PHONE_STATE), "Showing the network type needs the phone permission. The app doesn't read calls, contacts or your number.") {
        MobileContent()
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun MobileContent() {
    val context = LocalContext.current
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    val info = rememberLive {
        Mobile(buildList {
            add("SIM" to simStateName(tm.simState))
            add("Operator" to tm.networkOperatorName.ifBlank { "–" })
            add("SIM provider" to tm.simOperatorName.ifBlank { "–" })
            add("Country" to tm.networkCountryIso.uppercase().ifBlank { "–" })
            val type = runCatching { tm.dataNetworkType }.getOrDefault(0)
            add("Data network" to networkTypeName(type))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                tm.signalStrength?.let { s ->
                    add("Signal" to "${s.level}/4 bars")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        s.cellSignalStrengths.firstOrNull()?.let { add("Strength" to "${it.dbm} dBm") }
                    }
                }
            }
            add("Roaming" to if (tm.isNetworkRoaming) "yes" else "no")
            add("Mobile data" to if (runCatching { tm.isDataEnabled }.getOrDefault(false)) "on" else "off")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add("SIM slots active" to tm.activeModemCount.toString())
        })
    }
    ScreenColumn {
        SectionTitle("Mobile network")
        info.rows.forEach { (k, v) -> ValueRow(k, v) }
        Note("\"LTE (4G)\" can still show the 5G icon in the status bar when the phone uses 5G alongside 4G (5G NSA).")
    }
}
