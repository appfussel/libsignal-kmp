package de.appfussel.libsignal

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Builds a session with [remoteAddress] out of their [PreKeyBundle].
 * After that [SessionCipher] can be used.
 */
public class SessionBuilder(
    private val store: ProtocolStore,
    private val remoteAddress: ProtocolAddress,
    private val localAddress: ProtocolAddress
) {
    public fun process(bundle: PreKeyBundle, nowMillis: Long = currentTimeMillis()) {
        processPreKeyBundle(bundle, remoteAddress, localAddress, store, nowMillis)
    }
}

public class SessionCipher(
    private val store: ProtocolStore,
    private val remoteAddress: ProtocolAddress,
    private val localAddress: ProtocolAddress
) {
    public fun encrypt(plaintext: ByteArray, nowMillis: Long = currentTimeMillis()): CiphertextMessage {
        return encryptMessage(plaintext, remoteAddress, localAddress, store, nowMillis)
    }

    // for PREKEY messages, this also creates the session on our side
    public fun decrypt(message: PreKeySignalMessage): ByteArray {
        return decryptPreKeyMessage(message, remoteAddress, localAddress, store)
    }

    // for WHISPER messages
    public fun decrypt(message: SignalMessage): ByteArray {
        return decryptMessage(message, remoteAddress, localAddress, store)
    }
}

@OptIn(ExperimentalTime::class)
internal fun currentTimeMillis(): Long {
    return Clock.System.now().toEpochMilliseconds()
}

internal expect fun processPreKeyBundle(
    bundle: PreKeyBundle,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore,
    nowMillis: Long
)

internal expect fun encryptMessage(
    plaintext: ByteArray,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore,
    nowMillis: Long
): CiphertextMessage

internal expect fun decryptPreKeyMessage(
    message: PreKeySignalMessage,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore
): ByteArray

internal expect fun decryptMessage(
    message: SignalMessage,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore
): ByteArray
