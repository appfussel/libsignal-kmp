package de.appfussel.libsignal

// Curve25519
public expect class PrivateKey {

    public fun publicKey(): PublicKey

    public fun sign(message: ByteArray): ByteArray

    public fun serialize(): ByteArray

    public companion object {
        public fun generate(): PrivateKey
        public fun deserialize(bytes: ByteArray): PrivateKey
    }
}
