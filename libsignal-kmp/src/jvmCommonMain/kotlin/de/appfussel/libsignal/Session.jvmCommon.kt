package de.appfussel.libsignal

import java.time.Instant
import org.signal.libsignal.protocol.IdentityKey as JavaIdentityKey
import org.signal.libsignal.protocol.SessionBuilder as JavaSessionBuilder
import org.signal.libsignal.protocol.SessionCipher as JavaSessionCipher
import org.signal.libsignal.protocol.state.PreKeyBundle as JavaPreKeyBundle

internal actual fun processPreKeyBundle(
    bundle: PreKeyBundle,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore,
    nowMillis: Long
) {
    catchSignalErrors {
        val builder = JavaSessionBuilder(
            JavaSessionStoreAdapter(store),
            JavaPreKeyStoreAdapter(store),
            JavaSignedPreKeyStoreAdapter(store),
            JavaIdentityKeyStoreAdapter(store),
            remoteAddress.toJava(),
            localAddress.toJava()
        )
        builder.process(toJavaBundle(bundle), Instant.ofEpochMilli(nowMillis))
    }
}

internal actual fun encryptMessage(
    plaintext: ByteArray,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore,
    nowMillis: Long
): CiphertextMessage {
    return catchSignalErrors {
        val cipher = createCipher(store, remoteAddress, localAddress)
        val message = cipher.encrypt(plaintext, Instant.ofEpochMilli(nowMillis))
        CiphertextMessage(CiphertextMessageType.fromValue(message.type), message.serialize())
    }
}

internal actual fun decryptPreKeyMessage(
    message: PreKeySignalMessage,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore
): ByteArray {
    return catchSignalErrors {
        createCipher(store, remoteAddress, localAddress).decrypt(message.delegate)
    }
}

internal actual fun decryptMessage(
    message: SignalMessage,
    remoteAddress: ProtocolAddress,
    localAddress: ProtocolAddress,
    store: ProtocolStore
): ByteArray {
    return catchSignalErrors {
        createCipher(store, remoteAddress, localAddress).decrypt(message.delegate)
    }
}

private fun createCipher(store: ProtocolStore, remoteAddress: ProtocolAddress, localAddress: ProtocolAddress): JavaSessionCipher {
    return JavaSessionCipher(
        JavaSessionStoreAdapter(store),
        JavaPreKeyStoreAdapter(store),
        JavaSignedPreKeyStoreAdapter(store),
        JavaKyberPreKeyStoreAdapter(store),
        JavaIdentityKeyStoreAdapter(store),
        // careful: SessionCipher wants the LOCAL address first, SessionBuilder the remote one!
        localAddress.toJava(),
        remoteAddress.toJava()
    )
}

private fun toJavaBundle(bundle: PreKeyBundle): JavaPreKeyBundle {
    var preKeyId = JavaPreKeyBundle.NULL_PRE_KEY_ID
    if (bundle.preKeyId != null) {
        preKeyId = bundle.preKeyId
    }

    return JavaPreKeyBundle(
        bundle.registrationId,
        bundle.deviceId,
        preKeyId,
        bundle.preKey?.delegate,
        bundle.signedPreKeyId,
        bundle.signedPreKey.delegate,
        bundle.signedPreKeySignature,
        JavaIdentityKey(bundle.identityKey.publicKey.delegate),
        bundle.kyberPreKeyId,
        bundle.kyberPreKey.delegate,
        bundle.kyberPreKeySignature
    )
}
