package io.github.dkoller.androidvibe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.dkoller.androidvibe.auth.UserProfile

@Composable
fun HelloScreen(state: HelloState, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (state) {
            HelloState.Loading -> CircularProgressIndicator()
            is HelloState.SignedOut -> SignedOut(state.message, onSignIn)
            is HelloState.SignedIn -> SignedIn(state.profile, onSignOut)
        }
    }
}

@Composable
private fun SignedOut(message: String?, onSignIn: () -> Unit) {
    Text("AndroidVibe", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(24.dp))
    if (message != null) {
        Text(
            message,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
    }
    Button(onClick = onSignIn) { Text("Sign in with Google") }
}

@Composable
private fun SignedIn(profile: UserProfile, onSignOut: () -> Unit) {
    Avatar(profile)
    Spacer(Modifier.height(24.dp))
    Text(
        "Hello, ${profile.greetingName}!",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(profile.email, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(32.dp))
    TextButton(onClick = onSignOut) { Text("Sign out") }
}

@Composable
private fun Avatar(profile: UserProfile) {
    // The initial sits underneath; the photo covers it once loaded (or never, if there is none).
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            profile.initial,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        if (profile.photoUrl != null) {
            AsyncImage(
                model = profile.photoUrl,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
