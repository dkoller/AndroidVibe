package io.github.dkoller.androidvibe.feature.hce

fun hexToBytes(hex: String): ByteArray = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

/** What the phone answers when another phone/reader talks to it as an NFC card. */
object CardApdu {
    /** Our own made-up application ID (F0… = proprietary, not a bank or transit card). */
    const val AID = "F0010203040506"
    val SELECT: ByteArray = hexToBytes("00A40400" + "07" + AID)
    private val OK = hexToBytes("9000")
    private val NOT_FOUND = hexToBytes("6A82")
    private val UNKNOWN = hexToBytes("6D00")
    const val GREETING = "Hello from AndroidVibe"

    fun respond(apdu: ByteArray): ByteArray {
        val isSelect = apdu.size >= 4 && apdu[0] == 0x00.toByte() && apdu[1] == 0xA4.toByte() && apdu[2] == 0x04.toByte()
        return when {
            isSelect && apdu.contentEquals(SELECT) -> GREETING.toByteArray(Charsets.UTF_8) + OK
            isSelect -> NOT_FOUND
            else -> UNKNOWN
        }
    }
}
