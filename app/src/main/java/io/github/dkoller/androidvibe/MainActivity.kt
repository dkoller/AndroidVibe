package io.github.dkoller.androidvibe

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.dkoller.androidvibe.auth.GoogleAuthClient
import io.github.dkoller.androidvibe.info.InfoLines
import io.github.dkoller.androidvibe.info.LocationTracker
import io.github.dkoller.androidvibe.ui.HelloScreen
import io.github.dkoller.androidvibe.ui.HelloViewModel
import java.lang.ref.WeakReference

/** Google sign-in stays off until the Google Cloud setup has produced a web client ID. */
fun isSignInEnabled(webClientId: String): Boolean = webClientId.isNotBlank()

/** The Activity on screen right now. The ViewModel outlives rotations, so it must not hold an Activity itself. */
private object CurrentActivity {
    private var ref = WeakReference<Activity>(null)
    fun set(activity: Activity) { ref = WeakReference(activity) }
    fun get(): Activity = checkNotNull(ref.get()) { "No activity on screen" }
}

class MainActivity : ComponentActivity() {
    private val viewModel: HelloViewModel by viewModels {
        viewModelFactory {
            initializer {
                HelloViewModel(GoogleAuthClient(CurrentActivity::get, BuildConfig.GOOGLE_WEB_CLIENT_ID))
            }
        }
    }

    /** Only on the plain screen; the sign-in screen shows no location. */
    private var tracker: LocationTracker? = null
    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { tracker?.refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurrentActivity.set(this)
        val signInEnabled = isSignInEnabled(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        val tracker = if (signInEnabled) null else LocationTracker(this, lifecycleScope).also {
            lifecycle.addObserver(it)
            if (savedInstanceState == null && !it.hasPermission()) askLocationPermission()
        }
        this.tracker = tracker
        if (signInEnabled) viewModel.start()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (tracker == null) {
                        val state by viewModel.state.collectAsState()
                        HelloScreen(
                            state = state,
                            onSignIn = viewModel::onSignInClicked,
                            onSignOut = viewModel::onSignOutClicked,
                        )
                    } else {
                        val location by tracker.state.collectAsState()
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Hello, world!", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(32.dp))
                            InfoLines(
                                startMillis = AppStart.millis,
                                location = location,
                                onAskPermission = ::onAskLocationAgain,
                                onOpenLocationSettings = {
                                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tracker?.refresh() // e.g. back from the settings app
    }

    private fun askLocationPermission() {
        getPreferences(MODE_PRIVATE).edit().putBoolean(KEY_ASKED_LOCATION, true).apply()
        locationPermission.launch(LOCATION_PERMISSIONS)
    }

    /** After "don't ask again" Android shows no dialog any more, so open the app's settings instead. */
    private fun onAskLocationAgain() {
        val askedBefore = getPreferences(MODE_PRIVATE).getBoolean(KEY_ASKED_LOCATION, false)
        val dialogBlocked = askedBefore && LOCATION_PERMISSIONS.none { shouldShowRequestPermissionRationale(it) }
        if (dialogBlocked) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        } else {
            askLocationPermission()
        }
    }

    private companion object {
        const val KEY_ASKED_LOCATION = "asked_location"
        val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
