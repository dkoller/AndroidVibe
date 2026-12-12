package io.github.dkoller.androidvibe.feature.pip

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.util.Rational
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.findActivity
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What MainActivity shows instead of the lab while in picture-in-picture. */
@Composable
fun PipClock() {
    val now by produceState(System.currentTimeMillis()) { while (true) { value = System.currentTimeMillis(); delay(1_000) } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date(now)), style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
fun PipScreen() {
    val activity = LocalContext.current.findActivity()
    ScreenColumn {
        if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            Note("This phone doesn't support picture-in-picture.")
            return@ScreenColumn
        }
        Note("Shrinks the app into a small floating clock window that stays on top of other apps. Drag it around, tap it for controls, or swipe it off the edge to close.")
        Button(onClick = {
            runCatching { activity.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
        }) { Text("Float as a clock") }
        Note("If nothing happens: Settings → Apps → AndroidVibe → Picture-in-picture → allow.")
    }
}
