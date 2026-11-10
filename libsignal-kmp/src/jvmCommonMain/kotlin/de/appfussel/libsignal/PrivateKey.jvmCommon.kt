package de.appfussel.libsignal

import org.signal.libsignal.protocol.ecc.ECPrivateKey

public actual class PrivateKey internal constructor(internal val delegate: ECPrivateKey) {

    public actual fun publicKey(): PublicKey {
        // in kotlin it's getPublicKey() and not publicKey(), took me a while...
        return PublicKey(delegate.getPublicKey())
    }

    public actual fun sign(message: ByteArray): ByteArray {
        return delegate.calculateSignature(message)
    }

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun generate(): PrivateKey {
            return PrivateKey(ECPrivateKey.generate())
        }

        public actual fun deserialize(bytes: ByteArray): PrivateKey {
            return catchSignalErrors { PrivateKey(ECPrivateKey(bytes)) }
        }
    }
}
