package io.github.dkoller.androidvibe.feature.tile

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import io.github.dkoller.androidvibe.R
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn

@Composable
fun TileScreen() {
    val context = LocalContext.current
    var result by remember { mutableStateOf<String?>(null) }
    ScreenColumn {
        Note("AndroidVibe has its own quick-settings tile: \"Vibe torch\" switches the flashlight from the pull-down panel.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Button(onClick = {
                val sbm = context.getSystemService(StatusBarManager::class.java)
                sbm.requestAddTileService(
                    ComponentName(context, TorchTileService::class.java),
                    "Vibe torch",
                    Icon.createWithResource(context, R.drawable.ic_notification),
                    ContextCompat.getMainExecutor(context),
                ) { code ->
                    result = when (code) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Added!"
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Already in your panel."
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> "Not added."
                        else -> "Couldn't add (code $code)."
                    }
                }
            }) { Text("Add tile to quick settings") }
        }
        Note("Or: pull down the panel twice → pencil/edit icon → drag \"Vibe torch\" into place.")
        result?.let { Note(it) }
    }
}
