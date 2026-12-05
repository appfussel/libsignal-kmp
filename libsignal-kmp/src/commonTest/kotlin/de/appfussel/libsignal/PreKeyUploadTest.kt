package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PreKeyUploadTest {

    val samus = ProtocolAddress("samus", 1)
    val zelda = ProtocolAddress("zelda", 2)

    val samusStore = InMemoryProtocolStore(IdentityKeyPair.generate(), 1111)
    val zeldaStore = InMemoryProtocolStore(IdentityKeyPair.generate(), 2222)

    fun createZeldaUpload(): PreKeyUpload {
        return KeyHelper.generatePreKeyUpload(zeldaStore, zelda.deviceId, 1, 2, 100, 5)
    }

    @Test
    fun testUploadContent() {
        val upload = createZeldaUpload()

        assertEquals(2222, upload.registrationId)
        assertEquals(2, upload.deviceId)
        assertEquals(zeldaStore.getIdentityKeyPair().identityKey, upload.identityKey)
        assertEquals(zeldaStore.loadSignedPreKey(1).keyPair.publicKey, upload.signedPreKey.publicKey)
        assertEquals(zeldaStore.loadKyberPreKey(2).keyPair.publicKey, upload.kyberPreKey.publicKey)

        assertEquals(5, upload.preKeys.size)
        for (i in 0 until 5) {
            val preKey = upload.preKeys[i]
            assertEquals(100 + i, preKey.id)
            assertEquals(zeldaStore.loadPreKey(preKey.id).keyPair.publicKey, preKey.publicKey)
        }
    }

    @Test
    fun testKyberPreKeyIsLastResort() {
        val upload = createZeldaUpload()
        assertTrue(zeldaStore.kyberPreKeyStore.isLastResortKyberPreKey(upload.kyberPreKey.id))

        // storing it again as one-time key changes it
        zeldaStore.storeKyberPreKey(upload.kyberPreKey.id, zeldaStore.loadKyberPreKey(upload.kyberPreKey.id), false)
        assertFalse(zeldaStore.kyberPreKeyStore.isLastResortKyberPreKey(upload.kyberPreKey.id))
    }

    @Test
    fun testUploadSignatures() {
        val upload = createZeldaUpload()
        val identity = upload.identityKey.publicKey

        assertTrue(identity.verify(upload.signedPreKey.publicKey.serialize(), upload.signedPreKey.signature))
        assertTrue(identity.verify(upload.kyberPreKey.publicKey.serialize(), upload.kyberPreKey.signature))
    }

    @Test
    fun testSessionFromBytes() {
        val upload = createZeldaUpload()
        val preKey = upload.preKeys[2]

        // like it would come back from the server, everything only as bytes
        val identityKey = IdentityKey.deserialize(upload.identityKey.serialize())
        val signedPreKey = SignedPublicPreKey(
            upload.signedPreKey.id,
            PublicKey.deserialize(upload.signedPreKey.publicKey.serialize()),
            upload.signedPreKey.signature.copyOf()
        )
        val kyberPreKey = KyberPublicPreKey(
            upload.kyberPreKey.id,
            KEMPublicKey.deserialize(upload.kyberPreKey.publicKey.serialize()),
            upload.kyberPreKey.signature.copyOf()
        )
        val oneTimePreKey = PublicPreKey(preKey.id, PublicKey.deserialize(preKey.publicKey.serialize()))

        val bundle = PreKeyBundle(upload.registrationId, upload.deviceId, identityKey, signedPreKey, kyberPreKey, oneTimePreKey)
        SessionBuilder(samusStore, zelda, samus).process(bundle)

        val encrypted = SessionCipher(samusStore, zelda, samus).encrypt("hi".encodeToByteArray())
        val message = PreKeySignalMessage.deserialize(encrypted.serialize())

        assertEquals(preKey.id, message.preKeyId)
        assertEquals(upload.signedPreKey.id, message.signedPreKeyId)
        assertEquals(1111, message.registrationId)

        val decrypted = SessionCipher(zeldaStore, samus, zelda).decrypt(message)
        assertContentEquals("hi".encodeToByteArray(), decrypted)
        assertFalse(zeldaStore.preKeyStore.containsPreKey(preKey.id))
    }

    @Test
    fun testBundleWithoutPreKey() {
        val upload = createZeldaUpload()
        SessionBuilder(samusStore, zelda, samus).process(upload.toBundle(null))

        val encrypted = SessionCipher(samusStore, zelda, samus).encrypt("hi".encodeToByteArray())
        val message = PreKeySignalMessage.deserialize(encrypted.serialize())

        assertNull(message.preKeyId)
    }

    @Test
    fun testUploadAtMaxPreKeyId() {
        val max = KeyHelper.MAX_PRE_KEY_ID
        val upload = KeyHelper.generatePreKeyUpload(zeldaStore, zelda.deviceId, 1, 2, max - 1, 3)

        assertEquals(max - 1, upload.preKeys[0].id)
        assertEquals(max, upload.preKeys[1].id)
        assertEquals(1, upload.preKeys[2].id)
        assertEquals(2, KeyHelper.nextPreKeyId(max - 1, 3))

        // the key with the highest id works like any other
        SessionBuilder(samusStore, zelda, samus).process(upload.toBundle(upload.preKeys[1]))
        val encrypted = SessionCipher(samusStore, zelda, samus).encrypt("hi".encodeToByteArray())
        val message = PreKeySignalMessage.deserialize(encrypted.serialize())
        assertEquals(max, message.preKeyId)

        SessionCipher(zeldaStore, samus, zelda).decrypt(message)
        assertFalse(zeldaStore.preKeyStore.containsPreKey(max))
        assertTrue(zeldaStore.preKeyStore.containsPreKey(1))
    }

    fun createZeldaUploadWithKyberKeys(): PreKeyUpload {
        return KeyHelper.generatePreKeyUpload(zeldaStore, zelda.deviceId, 1, 2, 100, 5, kyberPreKeyStart = 200, kyberPreKeyCount = 3)
    }

    @Test
    fun testUploadWithOneTimeKyberKeys() {
        val upload = createZeldaUploadWithKyberKeys()
        val identity = upload.identityKey.publicKey

        assertEquals(3, upload.kyberPreKeys.size)
        for (i in 0 until 3) {
            val kyberPreKey = upload.kyberPreKeys[i]
            assertEquals(200 + i, kyberPreKey.id)
            assertEquals(zeldaStore.loadKyberPreKey(kyberPreKey.id).keyPair.publicKey, kyberPreKey.publicKey)
            assertTrue(identity.verify(kyberPreKey.publicKey.serialize(), kyberPreKey.signature))
            assertFalse(zeldaStore.kyberPreKeyStore.isLastResortKyberPreKey(kyberPreKey.id))
        }
        // the last resort key is still there
        assertTrue(zeldaStore.kyberPreKeyStore.isLastResortKyberPreKey(upload.kyberPreKey.id))
    }

    @Test
    fun testBundleKyberKey() {
        val upload = createZeldaUploadWithKyberKeys()
        // one-time key first, the last resort one when there is none
        assertEquals(200, upload.toBundle().kyberPreKeyId)
        assertEquals(upload.kyberPreKey.id, createZeldaUpload().toBundle().kyberPreKeyId)
        assertEquals(upload.kyberPreKey.id, upload.toBundle(kyberPreKey = upload.kyberPreKey).kyberPreKeyId)
    }

    @Test
    fun testSessionWithOneTimeKyberKey() {
        val upload = createZeldaUploadWithKyberKeys()
        SessionBuilder(samusStore, zelda, samus).process(upload.toBundle())

        val encrypted = SessionCipher(samusStore, zelda, samus).encrypt("hi".encodeToByteArray())
        val decrypted = SessionCipher(zeldaStore, samus, zelda).decrypt(PreKeySignalMessage.deserialize(encrypted.serialize()))
        assertContentEquals("hi".encodeToByteArray(), decrypted)

        assertFalse(zeldaStore.kyberPreKeyStore.containsKyberPreKey(200))
        assertTrue(zeldaStore.kyberPreKeyStore.containsKyberPreKey(201))
        assertTrue(zeldaStore.kyberPreKeyStore.containsKyberPreKey(upload.kyberPreKey.id))
    }

    @Test
    fun testKyberIdsOverlap() {
        // last resort key has id 2, one-time keys would be 1, 2, 3
        assertFailsWith<IllegalArgumentException> {
            KeyHelper.generatePreKeyUpload(zeldaStore, zelda.deviceId, 1, 2, 100, 5, kyberPreKeyStart = 1, kyberPreKeyCount = 3)
        }
        // nothing got stored
        assertFalse(zeldaStore.kyberPreKeyStore.containsKyberPreKey(1))
        assertFalse(zeldaStore.kyberPreKeyStore.containsKyberPreKey(2))
    }

    @Test
    fun testCounter() {
        val upload = createZeldaUpload()
        SessionBuilder(samusStore, zelda, samus).process(upload.toBundle())
        val first = SessionCipher(samusStore, zelda, samus).encrypt("first".encodeToByteArray())
        SessionCipher(zeldaStore, samus, zelda).decrypt(PreKeySignalMessage.deserialize(first.serialize()))

        for (i in 0 until 3) {
            val answer = SessionCipher(zeldaStore, samus, zelda).encrypt("answer".encodeToByteArray())
            assertEquals(CiphertextMessageType.WHISPER, answer.type)
            assertEquals(i, SignalMessage.deserialize(answer.serialize()).counter)
        }
    }
}
