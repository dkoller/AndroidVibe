package io.github.dkoller.androidvibe

import android.app.Application

/** When the app process started: the "Started" line. */
object AppStart {
    var millis: Long = 0L
        internal set
}

class AndroidVibeApp : Application() {
    override fun onCreate() {
        AppStart.millis = System.currentTimeMillis()
        super.onCreate()
    }
}
