package io.github.dkoller.androidvibe

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.dkoller.androidvibe.auth.GoogleAuthClient
import io.github.dkoller.androidvibe.ui.HelloScreen
import io.github.dkoller.androidvibe.ui.HelloViewModel
import java.lang.ref.WeakReference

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurrentActivity.set(this)
        viewModel.start()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val state by viewModel.state.collectAsState()
                    HelloScreen(
                        state = state,
                        onSignIn = viewModel::onSignInClicked,
                        onSignOut = viewModel::onSignOutClicked,
                    )
                }
            }
        }
    }
}
