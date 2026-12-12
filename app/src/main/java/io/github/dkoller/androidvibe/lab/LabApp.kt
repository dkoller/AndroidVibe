package io.github.dkoller.androidvibe.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.unit.dp

@Composable
fun LabApp() {
    var currentId by rememberSaveable { mutableStateOf<String?>(null) }
    val requested by LabNavigation.requested.collectAsState()
    LaunchedEffect(requested) { LabNavigation.take()?.let { id -> if (features.any { it.id == id }) currentId = id } }
    val current = features.firstOrNull { it.id == currentId }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (current == null) {
            Text(
                "AndroidVibe lab",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
            )
            LazyColumn {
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
                    ListItem(
                        headlineContent = { Text(feature.title) },
                        supportingContent = { Text(feature.subtitle) },
                        modifier = Modifier.clickable { currentId = feature.id },
                    )
                    HorizontalDivider()
                }
                }
            }
        } else {
            BackHandler { currentId = null }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { currentId = null }) { Text("‹ Lab") }
                Text(current.title, style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider()
            key(current.id) { current.content() }
        }
    }
}
