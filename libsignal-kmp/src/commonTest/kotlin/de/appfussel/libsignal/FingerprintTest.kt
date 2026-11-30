package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FingerprintTest {

    private val samusId = "samus".encodeToByteArray()
    private val zeldaId = "zelda".encodeToByteArray()

    @Test
    fun testSameOnBothSides() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey
        val generator = NumericFingerprintGenerator()

        val samus = generator.createFor(samusId, samusKey, zeldaId, zeldaKey)
        val zelda = generator.createFor(zeldaId, zeldaKey, samusId, samusKey)

        assertEquals(60, samus.displayText.length)
        assertEquals(samus.displayText, zelda.displayText)
    }

    @Test
    fun testOtherIdentity() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey
        val ridleyKey = IdentityKeyPair.generate().identityKey
        val generator = NumericFingerprintGenerator()

        val real = generator.createFor(samusId, samusKey, zeldaId, zeldaKey)
        val fake = generator.createFor(samusId, samusKey, zeldaId, ridleyKey)

        assertNotEquals(real.displayText, fake.displayText)
    }

    @Test
    fun testKnownNumber() {
        // keys from RFC 7748, the number was calculated by hand with the algorithm Signal describes.
        // if this fails after a libsignal update, all safety numbers would change
        val samusKey = IdentityKey.deserialize(hex("058520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a"))
        val zeldaKey = IdentityKey.deserialize(hex("05de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f"))

        val fingerprint = NumericFingerprintGenerator().createFor(samusId, samusKey, zeldaId, zeldaKey)

        assertEquals("860259038392326844576836778530934696873988445236358603725242", fingerprint.displayText)
    }

    @Test
    fun testFormattedText() {
        val samusKey = IdentityKey.deserialize(hex("058520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a"))
        val zeldaKey = IdentityKey.deserialize(hex("05de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f"))

        val fingerprint = NumericFingerprintGenerator().createFor(samusId, samusKey, zeldaId, zeldaKey)

        val expected = "86025 90383 92326 84457\n68367 78530 93469 68739\n88445 23635 86037 25242"
        assertEquals(expected, fingerprint.formattedText())
    }

    @Test
    fun testScannable() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey
        val generator = NumericFingerprintGenerator()

        val samus = generator.createFor(samusId, samusKey, zeldaId, zeldaKey)
        val zelda = generator.createFor(zeldaId, zeldaKey, samusId, samusKey)

        // samus scans zelda's QR code and the other way around
        assertTrue(samus.compareScannable(zelda.serializeScannable()))
        assertTrue(zelda.compareScannable(samus.serializeScannable()))
    }

    @Test
    fun testScannableOtherIdentity() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey
        val ridleyKey = IdentityKeyPair.generate().identityKey
        val generator = NumericFingerprintGenerator()

        val samus = generator.createFor(samusId, samusKey, zeldaId, zeldaKey)
        val ridley = generator.createFor(zeldaId, ridleyKey, samusId, samusKey)

        assertFalse(samus.compareScannable(ridley.serializeScannable()))
    }

    @Test
    fun testScannableOtherVersion() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey
        val generator = NumericFingerprintGenerator()

        val samus = generator.createFor(samusId, samusKey, zeldaId, zeldaKey, version = 2)
        val zelda = generator.createFor(zeldaId, zeldaKey, samusId, samusKey, version = 1)

        val e = assertFailsWith<FingerprintVersionMismatchException> {
            samus.compareScannable(zelda.serializeScannable())
        }
        assertEquals(1, e.theirVersion)
        assertEquals(2, e.ourVersion)
    }

    @Test
    fun testScannableGarbage() {
        val samusKey = IdentityKeyPair.generate().identityKey
        val zeldaKey = IdentityKeyPair.generate().identityKey

        val samus = NumericFingerprintGenerator().createFor(samusId, samusKey, zeldaId, zeldaKey)

        assertFailsWith<InvalidMessageException> {
            samus.compareScannable("not a qr code".encodeToByteArray())
        }
    }
}
