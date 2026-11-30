package de.appfussel.libsignal

/**
 * Safety numbers like in Signal. Both sides get the same number and can compare it,
 * in person or over another channel, to make sure nobody is in the middle.
 */
public class NumericFingerprintGenerator(private val iterations: Int = DEFAULT_ITERATIONS) {

    // the identifiers have to be stable, e.g. the user id
    public fun createFor(
        localIdentifier: ByteArray,
        localIdentityKey: IdentityKey,
        remoteIdentifier: ByteArray,
        remoteIdentityKey: IdentityKey,
        version: Int = DEFAULT_VERSION
    ): Fingerprint {
        return createFingerprint(
            version,
            iterations,
            localIdentifier,
            localIdentityKey,
            remoteIdentifier,
            remoteIdentityKey
        )
    }

    public companion object {
        // same as Signal
        public const val DEFAULT_ITERATIONS: Int = 5200

        // version of the scannable part, both sides need the same one
        public const val DEFAULT_VERSION: Int = 2
    }
}

public expect class Fingerprint {

    // 60 digits
    public val displayText: String

    // 12 groups of 5 digits, 4 per line, like Signal shows it
    public fun formattedText(): String

    // for the QR code
    public fun serializeScannable(): ByteArray

    // what was scanned from the other side's QR code.
    // throws FingerprintVersionMismatchException if the other side uses another version
    public fun compareScannable(scanned: ByteArray): Boolean
}

internal fun formatFingerprint(displayText: String): String {
    var result = ""
    for (i in 0 until displayText.length step 5) {
        if (i > 0) {
            if (i % 20 == 0) {
                result += "\n"
            } else {
                result += " "
            }
        }
        result += displayText.substring(i, minOf(i + 5, displayText.length))
    }
    return result
}

internal expect fun createFingerprint(
    version: Int,
    iterations: Int,
    localIdentifier: ByteArray,
    localIdentityKey: IdentityKey,
    remoteIdentifier: ByteArray,
    remoteIdentityKey: IdentityKey
): Fingerprint
