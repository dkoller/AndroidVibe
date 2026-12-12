package io.github.dkoller.androidvibe.feature.share

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

data class Shared(val type: String?, val text: String?, val image: Uri?, val from: String?)

/** The last thing another app shared to AndroidVibe (kept in memory only). */
object SharedInbox {
    val last = MutableStateFlow<Shared?>(null)

    fun accept(intent: Intent): Boolean {
        if (intent.action != Intent.ACTION_SEND) return false
        val image: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        last.value = Shared(intent.type, intent.getStringExtra(Intent.EXTRA_TEXT), image, intent.getStringExtra(Intent.EXTRA_SUBJECT))
        return true
    }
}

@Composable
fun ShareScreen() {
    val context = LocalContext.current
    val shared by SharedInbox.last.collectAsState()
    ScreenColumn {
        SectionTitle("Share to AndroidVibe")
        Note("In any app (browser, Photos, …) tap Share and choose AndroidVibe. It opens here.")
        val s = shared
        if (s == null) {
            Note("Nothing received yet.")
        } else {
            ValueRow("Type", s.type ?: "?")
            s.from?.let { ValueRow("Subject", it) }
            s.text?.let { Text(it) }
            s.image?.let { AsyncImage(model = it, contentDescription = "Shared image", contentScale = ContentScale.Crop, modifier = Modifier.size(200.dp)) }
        }
        SectionTitle("Share from AndroidVibe")
        Button(onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Hello from my own app, AndroidVibe! 👋 https://github.com/dkoller/AndroidVibe")
            context.startActivity(Intent.createChooser(send, "Share"))
        }) { Text("Share a greeting") }
    }
}
