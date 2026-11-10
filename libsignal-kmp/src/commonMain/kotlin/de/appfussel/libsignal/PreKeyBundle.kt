package de.appfussel.libsignal

/**
 * The public keys of another device, needed to start a session with it.
 * The one-time pre key is optional.
 */
public class PreKeyBundle(
    public val registrationId: Int,
    public val deviceId: Int,
    public val preKeyId: Int?,
    public val preKey: PublicKey?,
    public val signedPreKeyId: Int,
    public val signedPreKey: PublicKey,
    public val signedPreKeySignature: ByteArray,
    public val identityKey: IdentityKey,
    public val kyberPreKeyId: Int,
    public val kyberPreKey: KEMPublicKey,
    public val kyberPreKeySignature: ByteArray
) {
    init {
        // either both or none
        if (preKeyId == null && preKey != null || preKeyId != null && preKey == null) {
            throw IllegalArgumentException("preKeyId and preKey must both be set or both be null")
        }
    }

    public constructor(
        registrationId: Int,
        deviceId: Int,
        identityKey: IdentityKey,
        signedPreKey: SignedPublicPreKey,
        kyberPreKey: KyberPublicPreKey,
        preKey: PublicPreKey? = null
    ) : this(
        registrationId,
        deviceId,
        preKey?.id,
        preKey?.publicKey,
        signedPreKey.id,
        signedPreKey.publicKey,
        signedPreKey.signature,
        identityKey,
        kyberPreKey.id,
        kyberPreKey.publicKey,
        kyberPreKey.signature
    )
}
