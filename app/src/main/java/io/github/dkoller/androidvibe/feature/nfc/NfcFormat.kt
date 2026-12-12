package io.github.dkoller.androidvibe.feature.nfc

fun toHex(bytes: ByteArray): String = bytes.joinToString(":") { "%02X".format(it) }

/** "android.nfc.tech.IsoDep" → "IsoDep" */
fun techName(className: String): String = className.substringAfterLast('.')
