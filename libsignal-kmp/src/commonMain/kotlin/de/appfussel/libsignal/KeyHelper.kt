package de.appfussel.libsignal

import kotlin.random.Random

public object KeyHelper {

    // pre key ids are only 24 bit
    public const val MAX_PRE_KEY_ID: Int = 0xFFFFFF

    public fun generateIdentityKeyPair(): IdentityKeyPair {
        return IdentityKeyPair.generate()
    }

    public fun generateRegistrationId(): Int {
        // between 1 and 16380 like in the official libsignal
        return Random.nextInt(1, 16381)
    }

    // random id to start the pre key ids with, so a reinstalled device doesn't use the ids
    // of its old keys again. works for signed and kyber pre keys too
    public fun generateFirstPreKeyId(): Int {
        return Random.nextInt(1, MAX_PRE_KEY_ID + 1)
    }

    // the id after count ids starting at start, starts again at 1 after MAX_PRE_KEY_ID.
    // save it and use it as start the next time you generate keys
    public fun nextPreKeyId(start: Int, count: Int): Int {
        if (start !in 1..MAX_PRE_KEY_ID) {
            throw IllegalArgumentException("start must be between 1 and $MAX_PRE_KEY_ID")
        }
        if (count < 0) {
            throw IllegalArgumentException("count must not be negative")
        }
        // Long, so a big count can't overflow
        return ((start - 1L + count) % MAX_PRE_KEY_ID + 1).toInt()
    }

    public fun generatePreKeys(start: Int, count: Int): List<PreKeyRecord> {
        // checks start and count for us
        nextPreKeyId(start, count)

        val result = mutableListOf<PreKeyRecord>()
        var id = start
        for (i in 0 until count) {
            result.add(PreKeyRecord(id, KeyPair.generate()))
            id = nextPreKeyId(id, 1)
        }
        return result
    }

    public fun generateSignedPreKey(
        identityKeyPair: IdentityKeyPair,
        id: Int,
        timestamp: Long = currentTimeMillis()
    ): SignedPreKeyRecord {
        val keyPair = KeyPair.generate()
        val signature = identityKeyPair.privateKey.sign(keyPair.publicKey.serialize())
        return SignedPreKeyRecord(id, timestamp, keyPair, signature)
    }

    public fun generateKyberPreKey(
        identityKeyPair: IdentityKeyPair,
        id: Int,
        timestamp: Long = currentTimeMillis()
    ): KyberPreKeyRecord {
        val keyPair = KEMKeyPair.generate()
        val signature = identityKeyPair.privateKey.sign(keyPair.publicKey.serialize())
        return KyberPreKeyRecord(id, timestamp, keyPair, signature)
    }

    // one-time Kyber keys, ids work like for generatePreKeys
    public fun generateKyberPreKeys(
        identityKeyPair: IdentityKeyPair,
        start: Int,
        count: Int,
        timestamp: Long = currentTimeMillis()
    ): List<KyberPreKeyRecord> {
        // checks start and count for us
        nextPreKeyId(start, count)

        val result = mutableListOf<KyberPreKeyRecord>()
        var id = start
        for (i in 0 until count) {
            result.add(generateKyberPreKey(identityKeyPair, id, timestamp))
            id = nextPreKeyId(id, 1)
        }
        return result
    }

    /**
     * Creates all pre keys for the identity in the store, saves them in the store and
     * returns the public parts which can be uploaded to the server.
     * The one-time Kyber keys share their ids with the last resort one ([kyberPreKeyId]),
     * so the ids must not overlap.
     */
    public fun generatePreKeyUpload(
        store: ProtocolStore,
        deviceId: Int,
        signedPreKeyId: Int,
        kyberPreKeyId: Int,
        preKeyStart: Int,
        preKeyCount: Int,
        kyberPreKeyStart: Int = 1,
        kyberPreKeyCount: Int = 0,
        timestamp: Long = currentTimeMillis()
    ): PreKeyUpload {
        // check before anything is in the store
        var id = kyberPreKeyStart
        for (i in 0 until kyberPreKeyCount) {
            if (id == kyberPreKeyId) {
                throw IllegalArgumentException("one-time Kyber pre keys must not use the id $kyberPreKeyId")
            }
            id = nextPreKeyId(id, 1)
        }

        val identityKeyPair = store.getIdentityKeyPair()

        val signedPreKey = generateSignedPreKey(identityKeyPair, signedPreKeyId, timestamp)
        store.storeSignedPreKey(signedPreKey.id, signedPreKey)

        val kyberPreKey = generateKyberPreKey(identityKeyPair, kyberPreKeyId, timestamp)
        store.storeKyberPreKey(kyberPreKey.id, kyberPreKey, true)

        val preKeys = generatePreKeys(preKeyStart, preKeyCount)
        val publicPreKeys = mutableListOf<PublicPreKey>()
        for (preKey in preKeys) {
            store.storePreKey(preKey.id, preKey)
            publicPreKeys.add(preKey.toPublicPreKey())
        }

        val kyberPreKeys = generateKyberPreKeys(identityKeyPair, kyberPreKeyStart, kyberPreKeyCount, timestamp)
        val publicKyberPreKeys = mutableListOf<KyberPublicPreKey>()
        for (oneTimeKey in kyberPreKeys) {
            store.storeKyberPreKey(oneTimeKey.id, oneTimeKey, false)
            publicKyberPreKeys.add(oneTimeKey.toPublicPreKey())
        }

        return PreKeyUpload(
            registrationId = store.getLocalRegistrationId(),
            deviceId = deviceId,
            identityKey = identityKeyPair.identityKey,
            signedPreKey = signedPreKey.toPublicPreKey(),
            kyberPreKey = kyberPreKey.toPublicPreKey(),
            preKeys = publicPreKeys,
            kyberPreKeys = publicKyberPreKeys
        )
    }
}
