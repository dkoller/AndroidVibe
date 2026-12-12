package io.github.dkoller.androidvibe.lab

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lets shortcuts, notifications, the widget and the share sheet open a lab screen. */
object LabNavigation {
    const val EXTRA_OPEN = "io.github.dkoller.androidvibe.OPEN"
    private val _requested = MutableStateFlow<String?>(null)
    val requested: StateFlow<String?> = _requested.asStateFlow()

    fun open(id: String) { _requested.value = id }

    /** Returns the pending request once, then clears it. */
    fun take(): String? = _requested.value.also { _requested.value = null }
}
