package io.github.dkoller.androidvibe.feature.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle

/** Health Connect requires a page explaining how the app uses health data. */
class HealthRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.safeDrawingPadding()) {
                    ScreenColumn {
                        SectionTitle("How AndroidVibe uses health data")
                        Note("AndroidVibe is a personal test app. It only reads steps, heart rate and sleep to show them on one screen. It never writes, stores, or sends health data anywhere.")
                    }
                }
            }
        }
    }
}
