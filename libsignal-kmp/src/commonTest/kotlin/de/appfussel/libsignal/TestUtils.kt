package de.appfussel.libsignal

// "0a21..." -> bytes
fun hex(value: String): ByteArray {
    val result = ByteArray(value.length / 2)
    for (i in result.indices) {
        val pair = value.substring(i * 2, i * 2 + 2)
        result[i] = pair.toInt(16).toByte()
    }
    return result
}

fun toHex(bytes: ByteArray): String {
    var result = ""
    for (b in bytes) {
        result += (b.toInt() and 0xff).toString(16).padStart(2, '0')
    }
    return result
}
