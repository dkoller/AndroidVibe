package io.github.dkoller.androidvibe.wear

import android.Manifest
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.google.android.gms.wearable.Wearable

class WatchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { WatchApp() } }
    }
}

@Composable
private fun WatchApp() {
    val context = LocalContext.current
    var bpm by remember { mutableStateOf<Int?>(null) }
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) == PackageManager.PERMISSION_GRANTED)
    }
    var status by remember { mutableStateOf<String?>(null) }
    val buzzes by Buzzes.count.collectAsState()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Manifest.permission.BODY_SENSORS) }

    val sensors = context.getSystemService(SensorManager::class.java)
    LifecycleStartEffect(allowed) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.accuracy != SensorManager.SENSOR_STATUS_NO_CONTACT && e.values[0] > 0) bpm = e.values[0].toInt()
            }
            override fun onAccuracyChanged(s: Sensor, a: Int) = Unit
        }
        val hr = sensors.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        if (allowed && hr != null) sensors.registerListener(listener, hr, SensorManager.SENSOR_DELAY_NORMAL)
        onStopOrDispose { sensors.unregisterListener(listener) }
    }
    val battery = remember {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let {
            it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        }
    }

    TimeText()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("AndroidVibe", style = MaterialTheme.typography.title3)
        Text(if (!allowed) "❤️ no permission" else bpm?.let { "❤️ $it bpm" } ?: "❤️ measuring…", style = MaterialTheme.typography.title2)
        Text("🔋 ${battery ?: "?"} %")
        Chip(
            label = { Text("Ping phone") },
            onClick = {
                Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { nodes ->
                    if (nodes.isEmpty()) status = "No phone connected"
                    nodes.forEach { node ->
                        val msg = "Hello from the watch! " + (bpm?.let { "❤️ $it bpm" } ?: "")
                        Wearable.getMessageClient(context).sendMessage(node.id, "/androidvibe/ping", msg.toByteArray())
                            .addOnSuccessListener { status = "Sent to ${node.displayName}" }
                            .addOnFailureListener { status = "Failed" }
                    }
                }
            },
        )
        status?.let { Text(it, textAlign = TextAlign.Center) }
        if (buzzes > 0) Text("Buzzed $buzzes× by the phone", textAlign = TextAlign.Center)
    }
}
