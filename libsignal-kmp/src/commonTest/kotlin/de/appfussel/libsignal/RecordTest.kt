package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RecordTest {

    // always the same key so we can check the serialized bytes
    val privateKeyHex = "70076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c6a"
    val publicKeyHex = "058520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a"

    fun getTestKeyPair(): KeyPair {
        val privateKey = PrivateKey.deserialize(hex(privateKeyHex))
        return KeyPair(privateKey.publicKey(), privateKey)
    }

    @Test
    fun testIdentityKeyPairBytes() {
        val keyPair = getTestKeyPair()
        val identity = IdentityKeyPair(IdentityKey(keyPair.publicKey), keyPair.privateKey)

        assertEquals("0a21" + publicKeyHex + "1220" + privateKeyHex, toHex(identity.serialize()))
    }

    @Test
    fun testIdentityKeyPairSerialize() {
        val identity = IdentityKeyPair.generate()
        val copy = IdentityKeyPair.deserialize(identity.serialize())

        assertEquals(identity.identityKey, copy.identityKey)
        assertContentEquals(identity.privateKey.serialize(), copy.privateKey.serialize())
    }

    @Test
    fun testIdentityKeySerialize() {
        val identityKey = IdentityKeyPair.generate().identityKey
        assertEquals(identityKey, IdentityKey.deserialize(identityKey.serialize()))
    }

    @Test
    fun testKyberKeySizes() {
        val keyPair = KEMKeyPair.generate()
        // Kyber-1024 + 1 byte for the type
        assertEquals(1569, keyPair.publicKey.serialize().size)
        assertEquals(3169, keyPair.secretKey.serialize().size)
    }

    @Test
    fun testKyberKeysSerialize() {
        val keyPair = KEMKeyPair.generate()

        val publicCopy = KEMPublicKey.deserialize(keyPair.publicKey.serialize())
        assertEquals(keyPair.publicKey, publicCopy)

        val secretCopy = KEMSecretKey.deserialize(keyPair.secretKey.serialize())
        assertContentEquals(keyPair.secretKey.serialize(), secretCopy.serialize())
    }

    @Test
    fun testInvalidKyberKeys() {
        assertFailsWith<InvalidKeyException> { KEMPublicKey.deserialize(ByteArray(10)) }
        assertFailsWith<InvalidKeyException> { KEMSecretKey.deserialize(ByteArray(10)) }
    }

    @Test
    fun testPreKeyRecordBytes() {
        val record = PreKeyRecord(1, getTestKeyPair())
        assertEquals("08011221" + publicKeyHex + "1a20" + privateKeyHex, toHex(record.serialize()))
    }

    @Test
    fun testPreKeyRecordSerialize() {
        val keyPair = KeyPair.generate()
        val copy = PreKeyRecord.deserialize(PreKeyRecord(42, keyPair).serialize())

        assertEquals(42, copy.id)
        assertEquals(keyPair.publicKey, copy.keyPair.publicKey)
        assertContentEquals(keyPair.privateKey.serialize(), copy.keyPair.privateKey.serialize())
    }

    @Test
    fun testSignedPreKeyRecordBytes() {
        val signature = ByteArray(64)
        for (i in signature.indices) {
            signature[i] = i.toByte()
        }
        val record = SignedPreKeyRecord(7, 1700000000000, getTestKeyPair(), signature)

        val expected = "08071221" + publicKeyHex + "1a20" + privateKeyHex + "2240" + toHex(signature) + "290068e5cf8b010000"
        assertEquals(expected, toHex(record.serialize()))
    }

    @Test
    fun testSignedPreKeyRecordSerialize() {
        val keyPair = KeyPair.generate()
        val signature = ByteArray(64) { 7 }
        val record = SignedPreKeyRecord(3, 1700000000000, keyPair, signature)
        val copy = SignedPreKeyRecord.deserialize(record.serialize())

        assertEquals(3, copy.id)
        assertEquals(1700000000000, copy.timestamp)
        assertEquals(keyPair.publicKey, copy.keyPair.publicKey)
        assertContentEquals(signature, copy.signature)
    }

    @Test
    fun testKyberPreKeyRecordSerialize() {
        val keyPair = KEMKeyPair.generate()
        val signature = ByteArray(64) { 9 }
        val record = KyberPreKeyRecord(5, 1700000000000, keyPair, signature)
        val copy = KyberPreKeyRecord.deserialize(record.serialize())

        assertEquals(5, copy.id)
        assertEquals(1700000000000, copy.timestamp)
        assertEquals(keyPair.publicKey, copy.keyPair.publicKey)
        assertContentEquals(keyPair.secretKey.serialize(), copy.keyPair.secretKey.serialize())
        assertContentEquals(signature, copy.signature)
    }

    @Test
    fun testInvalidRecords() {
        val bytes = byteArrayOf(1, 2, 3)
        assertFailsWith<InvalidMessageException> { PreKeyRecord.deserialize(bytes) }
        assertFailsWith<InvalidMessageException> { SignedPreKeyRecord.deserialize(bytes) }
        assertFailsWith<InvalidMessageException> { KyberPreKeyRecord.deserialize(bytes) }
    }
}
