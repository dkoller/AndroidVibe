package io.github.dkoller.androidvibe.lab

import java.net.URLEncoder

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

/** Link to a pre-filled GitHub issue; the nightly improvement loop works through these. */
fun issueUrl(screenId: String, screenTitle: String, android: String, model: String, build: Int): String {
    val title = "[$screenTitle] "
    val body = """
        |What happened?
        |
        |
        |What did you expect?
        |
        |
        |---
        |Screen: $screenTitle ($screenId)
        |Android: $android
        |Phone: $model
        |Build: $build
    """.trimMargin()
    return "https://github.com/dkoller/AndroidVibe/issues/new?labels=from-app&title=${enc(title)}&body=${enc(body)}"
}
