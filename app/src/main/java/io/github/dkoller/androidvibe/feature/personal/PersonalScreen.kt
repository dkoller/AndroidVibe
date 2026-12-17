package io.github.dkoller.androidvibe.feature.personal

import android.Manifest
import android.content.ContentUris
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.PermissionState
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CALENDAR = Manifest.permission.READ_CALENDAR
private const val CONTACTS = Manifest.permission.READ_CONTACTS

/** Each section needs only its own permission; both are asked for together when the screen opens. */
@Composable
fun PersonalScreen() {
    val both = rememberPermissionState(listOf(CALENDAR, CONTACTS))
    val calendar = rememberPermissionState(listOf(CALENDAR))
    val contacts = rememberPermissionState(listOf(CONTACTS))
    LaunchedEffect(Unit) { both.askOnOpen() }
    PersonalContent(calendar, contacts)
}

@Composable
private fun PersonalContent(calendar: PermissionState, contacts: PermissionState) {
    val resolver = LocalContext.current.contentResolver
    val events = remember<List<String>>(calendar.granted) {
        if (!calendar.granted) return@remember emptyList()
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now); ContentUris.appendId(it, now + 7 * 86_400_000L)
        }.build()
        val fmt = SimpleDateFormat("EEE d.M. HH:mm", Locale.getDefault())
        runCatching {
            resolver.query(uri, arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
                null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
                buildList {
                    while (c.moveToNext() && size < 15) {
                        val allDay = c.getInt(2) == 1
                        add("${if (allDay) "all day" else fmt.format(Date(c.getLong(1)))} · ${c.getString(0) ?: "(no title)"}")
                    }
                }
            }
        }.getOrNull().orEmpty()
    }
    val counts = remember<Pair<Int, Int>?>(contacts.granted) {
        if (!contacts.granted) return@remember null
        runCatching {
            resolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.Contacts.STARRED), null, null, null)?.use { c ->
                var starred = 0
                while (c.moveToNext()) if (c.getInt(1) == 1) starred++
                c.count to starred
            }
        }.getOrNull()
    }
    ScreenColumn {
        SectionTitle("Next 7 days")
        if (!calendar.granted) {
            Note("Listing your next appointments needs read access to your calendar.")
            Button(onClick = calendar.ask) { Text("Ask again") }
        } else {
            if (events.isEmpty()) Note("No appointments found.")
            events.forEach { Text(it) }
        }
        SectionTitle("Contacts")
        if (!contacts.granted) {
            Note("Counting your contacts needs read access to your contacts.")
            Button(onClick = contacts.ask) { Text("Ask again") }
        } else {
            ValueRow("Total", counts?.first?.toString() ?: "?")
            ValueRow("Favourites", counts?.second?.toString() ?: "?")
        }
        Note("Read-only. The app only counts contacts and lists titles; nothing is changed, saved or sent.")
    }
}
