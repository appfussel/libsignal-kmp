package de.appfussel.libsignal

// Curve25519
public expect class PublicKey {

    public fun verify(message: ByteArray, signature: ByteArray): Boolean

    public fun serialize(): ByteArray

    override fun equals(other: Any?): Boolean
    override fun hashCode(): Int

    public companion object {
        public fun deserialize(bytes: ByteArray): PublicKey
    }
}
