package io.github.dkoller.androidvibe

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import io.github.dkoller.androidvibe.feature.pip.PipClock
import io.github.dkoller.androidvibe.feature.share.SharedInbox
import io.github.dkoller.androidvibe.lab.LabNavigation
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.dkoller.androidvibe.auth.GoogleAuthClient
import io.github.dkoller.androidvibe.lab.InputEvents
import io.github.dkoller.androidvibe.lab.LabApp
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

/** FragmentActivity because the biometric prompt needs one. */
class MainActivity : FragmentActivity() {
    private val viewModel: HelloViewModel by viewModels {
        viewModelFactory {
            initializer {
                HelloViewModel(GoogleAuthClient(CurrentActivity::get, BuildConfig.GOOGLE_WEB_CLIENT_ID))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurrentActivity.set(this)
        val signInEnabled = isSignInEnabled(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        if (signInEnabled) viewModel.start()
        if (savedInstanceState == null) handle(intent)
        var inPip by mutableStateOf(isInPictureInPictureMode) // the activity may or may not be recreated when entering/leaving PiP
        addOnPictureInPictureModeChangedListener(Consumer<PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode })
        setContent {
            // Keeps the lab's open screen while PipClock replaces it, so leaving PiP returns to it.
            val labState = rememberSaveableStateHolder()
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (signInEnabled) {
                        val state by viewModel.state.collectAsState()
                        HelloScreen(
                            state = state,
                            onSignIn = viewModel::onSignInClicked,
                            onSignOut = viewModel::onSignOutClicked,
                        )
                    } else if (inPip) {
                        PipClock()
                    } else {
                        labState.SaveableStateProvider("lab") { LabApp() }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Shortcuts, widget, alarm notifications and the share sheet open a lab screen. */
    private fun handle(intent: Intent?) {
        intent ?: return
        if (SharedInbox.accept(intent)) LabNavigation.open("share")
        intent.getStringExtra(LabNavigation.EXTRA_OPEN)?.let { LabNavigation.open(it) }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        InputEvents.onKey(event) || super.dispatchKeyEvent(event)

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean =
        InputEvents.onGenericMotion(event) || super.dispatchGenericMotionEvent(event)
}
