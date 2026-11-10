package de.appfussel.libsignal

import org.signal.libsignal.protocol.IdentityKey as JavaIdentityKey
import org.signal.libsignal.protocol.IdentityKeyPair as JavaIdentityKeyPair

internal actual fun serializeIdentityKeyPair(publicKey: PublicKey, privateKey: PrivateKey): ByteArray {
    val javaKeyPair = JavaIdentityKeyPair(JavaIdentityKey(publicKey.delegate), privateKey.delegate)
    return javaKeyPair.serialize()
}

internal actual fun deserializeIdentityKeyPair(bytes: ByteArray): KeyPair {
    return catchSignalErrors {
        val javaKeyPair = JavaIdentityKeyPair(bytes)
        KeyPair(PublicKey(javaKeyPair.publicKey.publicKey), PrivateKey(javaKeyPair.privateKey))
    }
}
