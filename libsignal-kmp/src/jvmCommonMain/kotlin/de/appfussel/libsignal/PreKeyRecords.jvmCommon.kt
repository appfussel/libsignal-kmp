package de.appfussel.libsignal

import org.signal.libsignal.protocol.ecc.ECKeyPair
import org.signal.libsignal.protocol.state.KyberPreKeyRecord as JavaKyberPreKeyRecord
import org.signal.libsignal.protocol.state.PreKeyRecord as JavaPreKeyRecord
import org.signal.libsignal.protocol.state.SignedPreKeyRecord as JavaSignedPreKeyRecord

public actual class PreKeyRecord internal constructor(internal val delegate: JavaPreKeyRecord) {

    public actual constructor(id: Int, keyPair: KeyPair) : this(JavaPreKeyRecord(id, toJavaKeyPair(keyPair)))

    public actual val id: Int
        get() = delegate.id

    public actual val keyPair: KeyPair
        get() = catchSignalErrors { fromJavaKeyPair(delegate.keyPair) }

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): PreKeyRecord {
            return catchSignalErrors { PreKeyRecord(JavaPreKeyRecord(bytes)) }
        }
    }
}

public actual class SignedPreKeyRecord internal constructor(internal val delegate: JavaSignedPreKeyRecord) {

    public actual constructor(id: Int, timestamp: Long, keyPair: KeyPair, signature: ByteArray) :
        this(JavaSignedPreKeyRecord(id, timestamp, toJavaKeyPair(keyPair), signature))

    public actual val id: Int
        get() = delegate.id

    public actual val timestamp: Long
        get() = delegate.timestamp

    public actual val keyPair: KeyPair
        get() = catchSignalErrors { fromJavaKeyPair(delegate.keyPair) }

    public actual val signature: ByteArray
        get() = delegate.signature

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SignedPreKeyRecord {
            return catchSignalErrors { SignedPreKeyRecord(JavaSignedPreKeyRecord(bytes)) }
        }
    }
}

public actual class KyberPreKeyRecord internal constructor(internal val delegate: JavaKyberPreKeyRecord) {

    public actual constructor(id: Int, timestamp: Long, keyPair: KEMKeyPair, signature: ByteArray) :
        this(JavaKyberPreKeyRecord(id, timestamp, keyPair.delegate, signature))

    public actual val id: Int
        get() = delegate.id

    public actual val timestamp: Long
        get() = delegate.timestamp

    public actual val keyPair: KEMKeyPair
        get() = catchSignalErrors { KEMKeyPair(delegate.keyPair) }

    public actual val signature: ByteArray
        get() = delegate.signature

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): KyberPreKeyRecord {
            return catchSignalErrors { KyberPreKeyRecord(JavaKyberPreKeyRecord(bytes)) }
        }
    }
}

private fun toJavaKeyPair(keyPair: KeyPair): ECKeyPair {
    return ECKeyPair(keyPair.publicKey.delegate, keyPair.privateKey.delegate)
}

private fun fromJavaKeyPair(keyPair: ECKeyPair): KeyPair {
    return KeyPair(PublicKey(keyPair.publicKey), PrivateKey(keyPair.privateKey))
}
