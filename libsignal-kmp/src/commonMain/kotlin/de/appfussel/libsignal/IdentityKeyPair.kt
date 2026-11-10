package de.appfussel.libsignal

public class IdentityKeyPair(public val identityKey: IdentityKey, public val privateKey: PrivateKey) {

    public fun serialize(): ByteArray {
        return serializeIdentityKeyPair(identityKey.publicKey, privateKey)
    }

    public companion object {
        public fun generate(): IdentityKeyPair {
            val keyPair = KeyPair.generate()
            return IdentityKeyPair(IdentityKey(keyPair.publicKey), keyPair.privateKey)
        }

        public fun deserialize(bytes: ByteArray): IdentityKeyPair {
            val keyPair = deserializeIdentityKeyPair(bytes)
            return IdentityKeyPair(IdentityKey(keyPair.publicKey), keyPair.privateKey)
        }
    }
}

// the serialized format comes from libsignal, so this has to be done per platform
internal expect fun serializeIdentityKeyPair(publicKey: PublicKey, privateKey: PrivateKey): ByteArray

internal expect fun deserializeIdentityKeyPair(bytes: ByteArray): KeyPair
