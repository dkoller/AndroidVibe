package io.github.dkoller.androidvibe.auth

data class UserProfile(
    val email: String,
    val displayName: String?,
    val photoUrl: String?,
) {
    val greetingName: String
        get() = displayName?.takeIf { it.isNotBlank() } ?: email

    val initial: String
        get() = greetingName.take(1).uppercase()
}
