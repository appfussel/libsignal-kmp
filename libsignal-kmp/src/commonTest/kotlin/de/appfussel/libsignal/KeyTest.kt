package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class KeyTest {

    @Test
    fun testKeySizes() {
        val privateKey = PrivateKey.generate()
        assertEquals(32, privateKey.serialize().size)
        // public key has one extra byte for the type
        assertEquals(33, privateKey.publicKey().serialize().size)
    }

    @Test
    fun testRfcExample() {
        // test values from RFC 7748 (6.1), libsignal puts 05 in front of the public key
        val privateKey = PrivateKey.deserialize(hex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a"))
        val expected = hex("058520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a")

        assertContentEquals(expected, privateKey.publicKey().serialize())
    }

    @Test
    fun testPrivateKeySerialize() {
        val privateKey = PrivateKey.generate()
        val copy = PrivateKey.deserialize(privateKey.serialize())

        assertContentEquals(privateKey.serialize(), copy.serialize())
        assertEquals(privateKey.publicKey(), copy.publicKey())
    }

    @Test
    fun testPublicKeySerialize() {
        val publicKey = PrivateKey.generate().publicKey()
        val copy = PublicKey.deserialize(publicKey.serialize())

        assertEquals(publicKey, copy)
        assertEquals(publicKey.hashCode(), copy.hashCode())
    }

    @Test
    fun testDifferentKeys() {
        val key1 = PrivateKey.generate().publicKey()
        val key2 = PrivateKey.generate().publicKey()
        assertNotEquals(key1, key2)
    }

    @Test
    fun testSignAndVerify() {
        val privateKey = PrivateKey.generate()
        val message = "hello".encodeToByteArray()
        val signature = privateKey.sign(message)

        assertEquals(64, signature.size)
        assertTrue(privateKey.publicKey().verify(message, signature))
    }

    @Test
    fun testSignEmptyMessage() {
        val privateKey = PrivateKey.generate()
        val signature = privateKey.sign(ByteArray(0))
        assertTrue(privateKey.publicKey().verify(ByteArray(0), signature))
    }

    @Test
    fun testVerifyWrongMessage() {
        val privateKey = PrivateKey.generate()
        val signature = privateKey.sign("hello".encodeToByteArray())
        assertFalse(privateKey.publicKey().verify("hallo".encodeToByteArray(), signature))
    }

    @Test
    fun testVerifyChangedSignature() {
        val privateKey = PrivateKey.generate()
        val message = "hello".encodeToByteArray()
        val signature = privateKey.sign(message)
        signature[0] = (signature[0] + 1).toByte()

        assertFalse(privateKey.publicKey().verify(message, signature))
    }

    @Test
    fun testVerifyWithOtherKey() {
        val message = "hello".encodeToByteArray()
        val signature = PrivateKey.generate().sign(message)
        val otherKey = PrivateKey.generate().publicKey()

        assertFalse(otherKey.verify(message, signature))
    }

    @Test
    fun testInvalidPrivateKey() {
        assertFailsWith<InvalidKeyException> { PrivateKey.deserialize(ByteArray(31)) }
    }

    @Test
    fun testInvalidPublicKey() {
        assertFailsWith<InvalidKeyException> { PublicKey.deserialize(ByteArray(0)) }
        assertFailsWith<InvalidKeyException> { PublicKey.deserialize(ByteArray(33)) }
    }
}
