package de.appfussel.libsignal

// The public parts of the pre keys. This is what goes to the server.

public class PublicPreKey(public val id: Int, public val publicKey: PublicKey)

public class SignedPublicPreKey(public val id: Int, public val publicKey: PublicKey, public val signature: ByteArray)

public class KyberPublicPreKey(public val id: Int, public val publicKey: KEMPublicKey, public val signature: ByteArray)

public fun PreKeyRecord.toPublicPreKey(): PublicPreKey {
    return PublicPreKey(id, keyPair.publicKey)
}

public fun SignedPreKeyRecord.toPublicPreKey(): SignedPublicPreKey {
    return SignedPublicPreKey(id, keyPair.publicKey, signature)
}

public fun KyberPreKeyRecord.toPublicPreKey(): KyberPublicPreKey {
    return KyberPublicPreKey(id, keyPair.publicKey, signature)
}

/**
 * Everything a device uploads. The server should give out one of the [preKeys] and one of the
 * [kyberPreKeys] per bundle and delete them after that. When there are no [kyberPreKeys] left,
 * it gives out [kyberPreKey] (the last resort key, that one stays).
 */
public class PreKeyUpload(
    public val registrationId: Int,
    public val deviceId: Int,
    public val identityKey: IdentityKey,
    public val signedPreKey: SignedPublicPreKey,
    public val kyberPreKey: KyberPublicPreKey,
    public val preKeys: List<PublicPreKey>,
    public val kyberPreKeys: List<KyberPublicPreKey> = listOf()
) {
    public fun toBundle(
        preKey: PublicPreKey? = preKeys.firstOrNull(),
        kyberPreKey: KyberPublicPreKey = kyberPreKeys.firstOrNull() ?: this.kyberPreKey
    ): PreKeyBundle {
        return PreKeyBundle(registrationId, deviceId, identityKey, signedPreKey, kyberPreKey, preKey)
    }
}
