package io.github.dkoller.androidvibe.info

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dkoller.androidvibe.AppStart
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberPermissionState

private val LOCATION = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
fun InfoScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    val tracker = remember { LocationTracker(context, scope) }
    DisposableEffect(owner) {
        owner.lifecycle.addObserver(tracker)
        onDispose {
            owner.lifecycle.removeObserver(tracker)
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) tracker.onStop(owner)
        }
    }
    val permission = rememberPermissionState(LOCATION, anyOf = true) { tracker.refresh() }
    LaunchedEffect(Unit) { permission.askOnOpen() }
    val location by tracker.state.collectAsState()

    ScreenColumn {
        Text("Hello, world!", style = MaterialTheme.typography.headlineMedium)
        InfoLines(
            startMillis = AppStart.millis,
            location = location,
            onAskPermission = permission.ask,
            onOpenLocationSettings = { context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        )
    }
}
