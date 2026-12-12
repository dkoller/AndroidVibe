package io.github.dkoller.androidvibe.feature.personal

import android.Manifest
import android.content.ContentUris
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PersonalScreen() = RequirePermissions(
    listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.READ_CONTACTS),
    "Showing your next appointments and contact count needs read access to calendar and contacts. Nothing is changed, saved or sent.",
) { PersonalContent() }

@Composable
private fun PersonalContent() {
    val resolver = LocalContext.current.contentResolver
    val events = remember {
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
    val contacts = remember {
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
        if (events.isEmpty()) Note("No appointments found.")
        events.forEach { Text(it) }
        SectionTitle("Contacts")
        ValueRow("Total", contacts?.first?.toString() ?: "?")
        ValueRow("Favourites", contacts?.second?.toString() ?: "?")
        Note("Read-only. The app only counts contacts and lists titles; it stores nothing.")
    }
}
