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
        try {
            processPreKeyBundle(bundle, remoteAddress, localAddress, store, nowMillis)
        } catch (e: UntrustedIdentityException) {
            throw withDetails(e, remoteAddress, bundle.identityKey)
        }
    }
}

public class SessionCipher(
    private val store: ProtocolStore,
    private val remoteAddress: ProtocolAddress,
    private val localAddress: ProtocolAddress
) {
    public fun encrypt(plaintext: ByteArray, nowMillis: Long = currentTimeMillis()): CiphertextMessage {
        try {
            return encryptMessage(plaintext, remoteAddress, localAddress, store, nowMillis)
        } catch (e: UntrustedIdentityException) {
            throw withDetails(e, remoteAddress, null)
        } catch (e: NoSessionException) {
            throw NoSessionException(e.message, e.cause, remoteAddress)
        }
    }

    // for PREKEY messages, this also creates the session on our side
    public fun decrypt(message: PreKeySignalMessage): ByteArray {
        try {
            return decryptPreKeyMessage(message, remoteAddress, localAddress, store)
        } catch (e: UntrustedIdentityException) {
            throw withDetails(e, remoteAddress, message.identityKey)
        }
    }

    // for WHISPER messages
    public fun decrypt(message: SignalMessage): ByteArray {
        try {
            return decryptMessage(message, remoteAddress, localAddress, store)
        } catch (e: UntrustedIdentityException) {
            throw withDetails(e, remoteAddress, null)
        } catch (e: NoSessionException) {
            throw NoSessionException(e.message, e.cause, remoteAddress)
        }
    }

    // for when you only have what came from the server: type + bytes
    public fun decrypt(type: CiphertextMessageType, bytes: ByteArray): ByteArray {
        if (type == CiphertextMessageType.PREKEY) {
            return decrypt(PreKeySignalMessage.deserialize(bytes))
        }
        if (type == CiphertextMessageType.WHISPER) {
            return decrypt(SignalMessage.deserialize(bytes))
        }
        throw InvalidMessageException("$type can't be decrypted with a SessionCipher")
    }
}

// libsignal only tells us the name, but here we know the whole address (and sometimes the key)
private fun withDetails(
    e: UntrustedIdentityException,
    address: ProtocolAddress,
    identityKey: IdentityKey?
): UntrustedIdentityException {
    return UntrustedIdentityException(e.message, e.cause, address, identityKey)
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
