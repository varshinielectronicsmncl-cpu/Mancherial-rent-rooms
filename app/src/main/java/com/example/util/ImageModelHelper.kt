package com.example.util

private val BASE64_LOOKUP = IntArray(256) { -1 }.apply {
    for (c in 'A'..'Z') this[c.code] = c - 'A'
    for (c in 'a'..'z') this[c.code] = 26 + (c - 'a')
    for (c in '0'..'9') this[c.code] = 52 + (c - '0')
    this['+'.code] = 62
    this['/'.code] = 63
    this['-'.code] = 62
    this['_'.code] = 63
}

private const val DATA_IMAGE_PREFIX = "data:image"

/**
 * Converts stored `data:image/...;base64,...` strings (used for Blaze-free Firestore photo persistence)
 * into a [ByteArray] that Coil's built-in fetcher renders directly, while passing standard URLs
 * (`https://...`, `content://...`, etc.) through unchanged.
 */
fun decodeRoomImageModel(source: String): Any {
    if (source.startsWith(DATA_IMAGE_PREFIX, ignoreCase = true)) {
        val commaIndex = source.indexOf(',')
        if (commaIndex in 0 until source.length - 1) {
            return decodeBase64Bytes(source.substring(commaIndex + 1)) ?: source
        }
    }
    return source
}

internal fun decodeBase64Bytes(encoded: String): ByteArray? {
    val cleanLen = encoded.count { !it.isWhitespace() && it != '=' }
    if (cleanLen == 0) return ByteArray(0)
    val out = ByteArray((cleanLen * 3) / 4)
    var outIndex = 0
    var buffer = 0
    var bits = 0

    for (ch in encoded) {
        if (ch.isWhitespace() || ch == '=') continue
        val code = ch.code
        val value = if (code < 256) BASE64_LOOKUP[code] else -1
        if (value < 0) return null
        buffer = (buffer shl 6) or value
        bits += 6
        if (bits >= 8) {
            bits -= 8
            if (outIndex < out.size) {
                out[outIndex++] = ((buffer shr bits) and 0xFF).toByte()
            }
        }
    }
    return if (outIndex == out.size) out else out.copyOf(outIndex)
}
