package io.github.dkoller.androidvibe.lab

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.BuildConfig
import androidx.compose.ui.unit.dp

@Composable
fun LabApp() {
    var currentId by rememberSaveable { mutableStateOf<String?>(null) }
    // Kept here (not inside the list) so they survive opening a screen and coming back.
    val listState = rememberLazyListState()
    var lastOpenedId by rememberSaveable { mutableStateOf<String?>(null) }
    fun open(id: String) {
        currentId = id
        lastOpenedId = id
    }
    val requested by LabNavigation.requested.collectAsState()
    LaunchedEffect(requested) { LabNavigation.take()?.let { id -> if (features.any { it.id == id }) open(id) } }
    val current = features.firstOrNull { it.id == currentId }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (current == null) {
            Text(
                "AndroidVibe lab",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
            )
            LazyColumn(state = listState) {
                features.groupBy { it.section }.forEach { (section, group) ->
                item(key = "section:$section") {
                    Text(
                        section,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(group, key = { it.id }) { feature ->
                    val wasLast = feature.id == lastOpenedId
                    ListItem(
                        headlineContent = { Text(feature.title) },
                        supportingContent = { Text(feature.subtitle) },
                        colors = if (wasLast) {
                            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            ListItemDefaults.colors()
                        },
                        modifier = Modifier.clickable { open(feature.id) },
                    )
                    HorizontalDivider()
                }
                }
            }
        } else {
            BackHandler { currentId = null }
            val context = LocalContext.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { currentId = null }) { Text("‹ Lab") }
                Text(current.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    val url = issueUrl(
                        current.id, current.title, Build.VERSION.RELEASE,
                        "${Build.MANUFACTURER} ${Build.MODEL}", BuildConfig.BUILD_NUMBER,
                    )
                    context.openSettings(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }) { Text("Report a problem") }
            }
            HorizontalDivider()
            key(current.id) { current.content() }
        }
    }
}
