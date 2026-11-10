package de.appfussel.libsignal

public class KeyPair(public val publicKey: PublicKey, public val privateKey: PrivateKey) {

    public companion object {
        public fun generate(): KeyPair {
            val privateKey = PrivateKey.generate()
            return KeyPair(privateKey.publicKey(), privateKey)
        }
    }
}
