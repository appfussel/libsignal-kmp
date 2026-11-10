package de.appfussel.libsignal

import org.signal.libsignal.protocol.kem.KEMKeyType
import org.signal.libsignal.protocol.kem.KEMKeyPair as JavaKEMKeyPair
import org.signal.libsignal.protocol.kem.KEMPublicKey as JavaKEMPublicKey
import org.signal.libsignal.protocol.kem.KEMSecretKey as JavaKEMSecretKey

public actual class KEMKeyPair internal constructor(internal val delegate: JavaKEMKeyPair) {

    public actual val publicKey: KEMPublicKey
        get() = KEMPublicKey(delegate.publicKey)

    public actual val secretKey: KEMSecretKey
        get() = KEMSecretKey(delegate.secretKey)

    public actual companion object {
        public actual fun generate(): KEMKeyPair {
            return KEMKeyPair(JavaKEMKeyPair.generate(KEMKeyType.KYBER_1024))
        }
    }
}

public actual class KEMPublicKey internal constructor(internal val delegate: JavaKEMPublicKey) {

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    actual override fun equals(other: Any?): Boolean {
        if (other !is KEMPublicKey) return false
        return delegate == other.delegate
    }

    actual override fun hashCode(): Int {
        return delegate.hashCode()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): KEMPublicKey {
            return catchSignalErrors { KEMPublicKey(JavaKEMPublicKey(bytes)) }
        }
    }
}

public actual class KEMSecretKey internal constructor(internal val delegate: JavaKEMSecretKey) {

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): KEMSecretKey {
            return catchSignalErrors { KEMSecretKey(JavaKEMSecretKey(bytes)) }
        }
    }
}
