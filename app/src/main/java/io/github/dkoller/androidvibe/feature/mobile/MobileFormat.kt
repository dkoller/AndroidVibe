package io.github.dkoller.androidvibe.feature.mobile

/** Names for TelephonyManager.NETWORK_TYPE_* values. */
fun networkTypeName(type: Int): String = when (type) {
    1 -> "GPRS (2G)"
    2 -> "EDGE (2G)"
    4, 7, 11 -> "2G"
    16 -> "GSM (2G)"
    3 -> "UMTS (3G)"
    5, 6, 12, 14 -> "3G"
    8, 9, 10 -> "HSPA (3G)"
    15 -> "HSPA+ (3G)"
    17 -> "TD-SCDMA (3G)"
    13 -> "LTE (4G)"
    19 -> "LTE-CA (4G)"
    18 -> "Wi-Fi calling"
    20 -> "5G (NR)"
    else -> "unknown"
}
