package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class KeyHelperTest {

    @Test
    fun testRegistrationId() {
        for (i in 0 until 1000) {
            val id = KeyHelper.generateRegistrationId()
            assertTrue(id in 1..16380)
        }
    }

    @Test
    fun testFirstPreKeyId() {
        val ids = HashSet<Int>()
        for (i in 0 until 1000) {
            val id = KeyHelper.generateFirstPreKeyId()
            assertTrue(id in 1..KeyHelper.MAX_PRE_KEY_ID)
            ids.add(id)
        }
        // has to be random and not always the same
        assertTrue(ids.size > 900)
    }

    @Test
    fun testNextPreKeyId() {
        val max = KeyHelper.MAX_PRE_KEY_ID
        assertEquals(13, KeyHelper.nextPreKeyId(10, 3))
        assertEquals(10, KeyHelper.nextPreKeyId(10, 0))
        assertEquals(max, KeyHelper.nextPreKeyId(max - 1, 1))
        // starts again at 1
        assertEquals(1, KeyHelper.nextPreKeyId(max, 1))
        assertEquals(2, KeyHelper.nextPreKeyId(max - 1, 3))
        // no overflow with a huge count
        assertEquals(Int.MAX_VALUE % max, KeyHelper.nextPreKeyId(max, Int.MAX_VALUE))
    }

    @Test
    fun testNextPreKeyIdWrongValues() {
        assertFailsWith<IllegalArgumentException> { KeyHelper.nextPreKeyId(0, 1) }
        assertFailsWith<IllegalArgumentException> { KeyHelper.nextPreKeyId(KeyHelper.MAX_PRE_KEY_ID + 1, 1) }
        assertFailsWith<IllegalArgumentException> { KeyHelper.nextPreKeyId(1, -1) }
    }

    @Test
    fun testPreKeyIds() {
        val preKeys = KeyHelper.generatePreKeys(10, 3)

        assertEquals(3, preKeys.size)
        assertEquals(10, preKeys[0].id)
        assertEquals(11, preKeys[1].id)
        assertEquals(12, preKeys[2].id)
    }

    @Test
    fun testPreKeyIdsStartAgain() {
        val max = KeyHelper.MAX_PRE_KEY_ID
        val preKeys = KeyHelper.generatePreKeys(max - 1, 3)

        assertEquals(max - 1, preKeys[0].id)
        assertEquals(max, preKeys[1].id)
        assertEquals(1, preKeys[2].id)
    }

    @Test
    fun testWrongStart() {
        assertFailsWith<IllegalArgumentException> { KeyHelper.generatePreKeys(0, 1) }
        assertFailsWith<IllegalArgumentException> { KeyHelper.generatePreKeys(KeyHelper.MAX_PRE_KEY_ID + 1, 1) }
    }

    @Test
    fun testSignedPreKey() {
        val identity = KeyHelper.generateIdentityKeyPair()
        val signedPreKey = KeyHelper.generateSignedPreKey(identity, 1, 1234)

        assertEquals(1, signedPreKey.id)
        assertEquals(1234, signedPreKey.timestamp)

        val publicKeyBytes = signedPreKey.keyPair.publicKey.serialize()
        assertTrue(identity.identityKey.publicKey.verify(publicKeyBytes, signedPreKey.signature))
    }

    @Test
    fun testKyberPreKeys() {
        val identity = KeyHelper.generateIdentityKeyPair()
        val max = KeyHelper.MAX_PRE_KEY_ID
        val kyberPreKeys = KeyHelper.generateKyberPreKeys(identity, max - 1, 3, 5678)

        assertEquals(3, kyberPreKeys.size)
        assertEquals(max - 1, kyberPreKeys[0].id)
        assertEquals(max, kyberPreKeys[1].id)
        assertEquals(1, kyberPreKeys[2].id)
        for (kyberPreKey in kyberPreKeys) {
            assertEquals(5678, kyberPreKey.timestamp)
            val publicKeyBytes = kyberPreKey.keyPair.publicKey.serialize()
            assertTrue(identity.identityKey.publicKey.verify(publicKeyBytes, kyberPreKey.signature))
        }
        assertFailsWith<IllegalArgumentException> { KeyHelper.generateKyberPreKeys(identity, 0, 1) }
    }

    @Test
    fun testKyberPreKey() {
        val identity = KeyHelper.generateIdentityKeyPair()
        val kyberPreKey = KeyHelper.generateKyberPreKey(identity, 2, 5678)

        assertEquals(2, kyberPreKey.id)
        assertEquals(5678, kyberPreKey.timestamp)

        val publicKeyBytes = kyberPreKey.keyPair.publicKey.serialize()
        assertTrue(identity.identityKey.publicKey.verify(publicKeyBytes, kyberPreKey.signature))
    }
}
