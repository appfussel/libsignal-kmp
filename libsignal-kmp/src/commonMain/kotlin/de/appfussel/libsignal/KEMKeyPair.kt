package de.appfussel.libsignal

// Kyber keys, needed for the post quantum part (PQXDH)
public expect class KEMKeyPair {

    public val publicKey: KEMPublicKey
    public val secretKey: KEMSecretKey

    public companion object {
        public fun generate(): KEMKeyPair
    }
}

public expect class KEMPublicKey {

    public fun serialize(): ByteArray

    override fun equals(other: Any?): Boolean
    override fun hashCode(): Int

    public companion object {
        public fun deserialize(bytes: ByteArray): KEMPublicKey
    }
}

public expect class KEMSecretKey {

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): KEMSecretKey
    }
}
