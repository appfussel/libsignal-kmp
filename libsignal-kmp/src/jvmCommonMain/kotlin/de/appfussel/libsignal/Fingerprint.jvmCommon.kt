package de.appfussel.libsignal

import org.signal.libsignal.protocol.IdentityKey as JavaIdentityKey
import org.signal.libsignal.protocol.fingerprint.Fingerprint as JavaFingerprint
import org.signal.libsignal.protocol.fingerprint.FingerprintParsingException
import org.signal.libsignal.protocol.fingerprint.FingerprintVersionMismatchException as JavaFingerprintVersionMismatchException
import org.signal.libsignal.protocol.fingerprint.NumericFingerprintGenerator as JavaNumericFingerprintGenerator

public actual class Fingerprint internal constructor(internal val delegate: JavaFingerprint) {

    public actual val displayText: String
        get() = delegate.displayableFingerprint.displayText

    public actual fun formattedText(): String {
        return formatFingerprint(displayText)
    }

    public actual fun serializeScannable(): ByteArray {
        return delegate.scannableFingerprint.serialized
    }

    public actual fun compareScannable(scanned: ByteArray): Boolean {
        try {
            return delegate.scannableFingerprint.compareTo(scanned)
        } catch (e: JavaFingerprintVersionMismatchException) {
            throw FingerprintVersionMismatchException(e.theirVersion, e.ourVersion, e)
        } catch (e: FingerprintParsingException) {
            throw InvalidMessageException(e.message, e)
        }
    }
}

internal actual fun createFingerprint(
    version: Int,
    iterations: Int,
    localIdentifier: ByteArray,
    localIdentityKey: IdentityKey,
    remoteIdentifier: ByteArray,
    remoteIdentityKey: IdentityKey
): Fingerprint {
    val fingerprint = catchSignalErrors {
        JavaNumericFingerprintGenerator(iterations).createFor(
            version,
            localIdentifier,
            JavaIdentityKey(localIdentityKey.publicKey.delegate),
            remoteIdentifier,
            JavaIdentityKey(remoteIdentityKey.publicKey.delegate)
        )
    }
    return Fingerprint(fingerprint)
}
