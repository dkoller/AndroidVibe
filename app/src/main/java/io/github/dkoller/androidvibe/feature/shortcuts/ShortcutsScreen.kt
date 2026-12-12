package io.github.dkoller.androidvibe.feature.shortcuts

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.dkoller.androidvibe.MainActivity
import io.github.dkoller.androidvibe.R
import io.github.dkoller.androidvibe.lab.LabNavigation
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive

private fun shortcut(context: Context, t: ShortcutTarget) = ShortcutInfoCompat.Builder(context, t.id)
    .setShortLabel(t.label)
    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
    .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(LabNavigation.EXTRA_OPEN, t.id))
    .build()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShortcutsScreen() {
    val context = LocalContext.current
    val active = rememberLive { ShortcutManagerCompat.getDynamicShortcuts(context).size }
    ScreenColumn {
        Note("Long-press the AndroidVibe icon to jump straight to a lab screen.")
        ValueRow("Shortcuts set", active.toString())
        Button(onClick = { ShortcutManagerCompat.setDynamicShortcuts(context, SHORTCUT_TARGETS.map { shortcut(context, it) }) }) {
            Text("Add icon shortcuts")
        }
        OutlinedButton(onClick = { ShortcutManagerCompat.removeAllDynamicShortcuts(context) }) { Text("Remove them") }
        SectionTitle("Put one on the home screen")
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Note("Your launcher doesn't support this.")
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SHORTCUT_TARGETS.forEach { t ->
                    OutlinedButton(onClick = { ShortcutManagerCompat.requestPinShortcut(context, shortcut(context, t), null) }) { Text(t.label) }
                }
            }
        }
    }
}
