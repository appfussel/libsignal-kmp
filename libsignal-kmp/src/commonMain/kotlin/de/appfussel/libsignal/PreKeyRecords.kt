package de.appfussel.libsignal

public expect class PreKeyRecord(id: Int, keyPair: KeyPair) {

    public val id: Int
    public val keyPair: KeyPair

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): PreKeyRecord
    }
}

// timestamp is in milliseconds, signature is over the serialized public key (made with the identity key)
public expect class SignedPreKeyRecord(id: Int, timestamp: Long, keyPair: KeyPair, signature: ByteArray) {

    public val id: Int
    public val timestamp: Long
    public val keyPair: KeyPair
    public val signature: ByteArray

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SignedPreKeyRecord
    }
}

// same as SignedPreKeyRecord but with a Kyber key pair
public expect class KyberPreKeyRecord(id: Int, timestamp: Long, keyPair: KEMKeyPair, signature: ByteArray) {

    public val id: Int
    public val timestamp: Long
    public val keyPair: KEMKeyPair
    public val signature: ByteArray

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): KyberPreKeyRecord
    }
}
