package de.appfussel.libsignal

public class IdentityKey(public val publicKey: PublicKey) {

    public fun serialize(): ByteArray {
        return publicKey.serialize()
    }

    override fun equals(other: Any?): Boolean {
        if (other !is IdentityKey) return false
        return publicKey == other.publicKey
    }

    override fun hashCode(): Int {
        return publicKey.hashCode()
    }

    public companion object {
        public fun deserialize(bytes: ByteArray): IdentityKey {
            return IdentityKey(PublicKey.deserialize(bytes))
        }
    }
}
