package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertEquals

// checks that messages made with an older libsignal version still work (see MessageFixtures.kt)
class MessageCompatibilityTest {

    val samus = ProtocolAddress("samus", 1)
    val zelda = ProtocolAddress("zelda", 1)

    @Test
    fun testOldMessage() {
        val store = InMemoryProtocolStore(IdentityKeyPair.deserialize(hex(recordedSession.identityKeyPair)), 4321)
        store.storePreKey(13, PreKeyRecord.deserialize(hex(recordedSession.preKey)))
        store.storeSignedPreKey(11, SignedPreKeyRecord.deserialize(hex(recordedSession.signedPreKey)))
        store.storeKyberPreKey(12, KyberPreKeyRecord.deserialize(hex(recordedSession.kyberPreKey)), true)

        val message = PreKeySignalMessage.deserialize(hex(recordedSession.message))
        val plaintext = SessionCipher(store, samus, zelda).decrypt(message)

        assertEquals("By the power of grayskull!", plaintext.decodeToString())
        assertEquals(IdentityKey.deserialize(hex(recordedSession.samusIdentityKey)), store.getIdentity(samus))
    }

    @Test
    fun testOldMessageHeader() {
        val message = PreKeySignalMessage.deserialize(hex(recordedSession.message))

        assertEquals(4, message.version)
        assertEquals(1234, message.registrationId)
        assertEquals(13, message.preKeyId)
        assertEquals(11, message.signedPreKeyId)
        assertEquals(IdentityKey.deserialize(hex(recordedSession.samusIdentityKey)), message.identityKey)
    }
}
