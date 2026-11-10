package de.appfussel.libsignal

import org.signal.libsignal.protocol.ecc.ECPublicKey

public actual class PublicKey internal constructor(internal val delegate: ECPublicKey) {

    public actual fun verify(message: ByteArray, signature: ByteArray): Boolean {
        return delegate.verifySignature(message, signature)
    }

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    actual override fun equals(other: Any?): Boolean {
        if (other !is PublicKey) return false
        return delegate == other.delegate
    }

    actual override fun hashCode(): Int {
        return delegate.hashCode()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): PublicKey {
            return catchSignalErrors { PublicKey(ECPublicKey(bytes)) }
        }
    }
}
