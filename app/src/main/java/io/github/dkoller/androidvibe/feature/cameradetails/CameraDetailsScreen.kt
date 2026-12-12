package io.github.dkoller.androidvibe.feature.cameradetails

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

private class CameraInfo(val title: String, val rows: List<Pair<String, String>>)

private fun f(v: Float, unit: String) = String.format(Locale.ROOT, "%.1f %s", v, unit)

private fun describe(cameras: CameraManager, id: String): CameraInfo {
    val c = cameras.getCameraCharacteristics(id)
    val facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
        CameraCharacteristics.LENS_FACING_BACK -> "Back"
        CameraCharacteristics.LENS_FACING_FRONT -> "Front"
        else -> "External"
    }
    val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()
    val pixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
    val sensor = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    val rows = buildList {
        pixels?.let { add("Resolution" to String.format(Locale.ROOT, "%.1f MP (%d×%d)", it.width * it.height / 1e6, it.width, it.height)) }
        c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.let { add("Focal length" to it.joinToString(", ") { v -> f(v, "mm") }) }
        c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.let { add("Aperture" to it.joinToString(", ") { v -> "f/$v" }) }
        sensor?.let { add("Sensor size" to String.format(Locale.ROOT, "%.1f × %.1f mm", it.width, it.height)) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)?.let { add("Zoom" to String.format(Locale.ROOT, "%.1f× – %.1f×", it.lower, it.upper)) }
        }
        add("Flash" to if (c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) "yes" else "no")
        val ois = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.any { it == CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON } == true
        add("Optical stabilisation" to if (ois) "yes" else "no")
        add("Manual exposure" to if (CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps) "yes" else "no")
        add("RAW photos" to if (CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps) "yes" else "no")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA in caps) {
            add("Made of lenses" to cameras.getCameraCharacteristics(id).physicalCameraIds.joinToString(", "))
        }
        add("Support level" to when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "legacy"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "limited"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "full"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "level 3 (best)"
            else -> "external"
        })
    }
    return CameraInfo("$facing camera (id $id)", rows)
}

@Composable
fun CameraDetailsScreen() {
    val context = LocalContext.current
    val list = remember {
        runCatching {
            val cameras = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameras.cameraIdList.map { describe(cameras, it) }
        }.getOrDefault(emptyList())
    }
    ScreenColumn {
        Note("What the cameras tell apps. Phones often hide some lenses behind one \"logical\" camera that switches automatically. No camera permission needed.")
        if (list.isEmpty()) Note("No cameras found.")
        list.forEach { cam ->
            SectionTitle(cam.title)
            cam.rows.forEach { (k, v) -> ValueRow(k, v) }
        }
    }
}
