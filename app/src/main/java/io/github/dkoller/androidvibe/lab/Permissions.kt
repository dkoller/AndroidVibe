package io.github.dkoller.androidvibe.lab

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** [ask] is for an "Ask again" button; [askOnOpen] only ever shows the dialog (never jumps to settings). */
class PermissionState(val granted: Boolean, val ask: () -> Unit, val askOnOpen: () -> Unit)

private fun Context.isGranted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Whether a dialog result is a real "no". Closing the dialog without answering also reports "not granted",
 * but only a real denial makes Android offer a rationale ([anyRationale]) afterwards.
 */
internal fun deniedByUser(granted: Boolean, anyRationale: Boolean): Boolean = !granted && anyRationale

/**
 * Requests [permissions]; counts as granted when all of [grantedWhen] are (or any one, if [anyOf]).
 * Android 12+ ignores a precise-location request unless approximate is requested with it, hence [grantedWhen]. [PermissionState.ask] shows Android's dialog,
 * or the app's settings page once Android no longer shows the dialog ("don't ask again").
 */
@Composable
fun rememberPermissionState(
    permissions: List<String>,
    anyOf: Boolean = false,
    grantedWhen: List<String> = permissions,
    onResult: () -> Unit = {},
): PermissionState {
    val context = LocalContext.current
    fun check() = if (grantedWhen.isEmpty()) true
    else if (anyOf) grantedWhen.any { context.isGranted(it) } else grantedWhen.all { context.isGranted(it) }

    var granted by remember { mutableStateOf(check()) }
    val prefs = remember { context.getSharedPreferences("permissions", Context.MODE_PRIVATE) }
    val key = remember(permissions) { "denied:" + permissions.sorted().joinToString(",") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = check()
        val anyRationale = permissions.any { context.findActivity().shouldShowRequestPermissionRationale(it) }
        if (deniedByUser(granted, anyRationale)) prefs.edit().putBoolean(key, true).apply()
        onResult()
    }
    LifecycleResumeEffect(Unit) {
        granted = check() // back from the settings app
        onPauseOrDispose { }
    }
    val askOnOpen = { if (!granted) launcher.launch(permissions.toTypedArray()) }
    return PermissionState(granted, askOnOpen = askOnOpen, ask = {
        val activity = context.findActivity()
        val deniedBefore = prefs.getBoolean(key, false)
        val dialogBlocked = deniedBefore && permissions.none { activity.shouldShowRequestPermissionRationale(it) }
        if (dialogBlocked) {
            context.openSettings(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        } else {
            launcher.launch(permissions.toTypedArray())
        }
    })
}

/** Shows [content] once [permissions] are granted; asks when first shown; otherwise explains [why]. */
@Composable
fun RequirePermissions(
    permissions: List<String>,
    why: String,
    anyOf: Boolean = false,
    grantedWhen: List<String> = permissions,
    content: @Composable () -> Unit,
) {
    val state = rememberPermissionState(permissions, anyOf, grantedWhen)
    LaunchedEffect(Unit) { state.askOnOpen() }
    if (state.granted) {
        content()
    } else {
        ScreenColumn {
            Note(why)
            Button(onClick = state.ask) { Text("Ask again") }
        }
    }
}
