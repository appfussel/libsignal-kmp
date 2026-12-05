package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SessionTest {

    // one device with all its keys already in the store
    class TestDevice(name: String) {
        val address = ProtocolAddress(name, 1)
        val identity = IdentityKeyPair.generate()
        val registrationId = KeyHelper.generateRegistrationId()
        val store = InMemoryProtocolStore(identity, registrationId)

        val preKey = KeyHelper.generatePreKeys(1, 1)[0]
        val signedPreKey = KeyHelper.generateSignedPreKey(identity, 2)
        val kyberPreKey = KeyHelper.generateKyberPreKey(identity, 3)

        init {
            store.storePreKey(preKey.id, preKey)
            store.storeSignedPreKey(signedPreKey.id, signedPreKey)
            store.storeKyberPreKey(kyberPreKey.id, kyberPreKey, true)
        }

        fun getBundle(): PreKeyBundle {
            return PreKeyBundle(
                registrationId,
                address.deviceId,
                preKey.id,
                preKey.keyPair.publicKey,
                signedPreKey.id,
                signedPreKey.keyPair.publicKey,
                signedPreKey.signature,
                identity.identityKey,
                kyberPreKey.id,
                kyberPreKey.keyPair.publicKey,
                kyberPreKey.signature
            )
        }

        fun getBundleWithoutPreKey(): PreKeyBundle {
            return PreKeyBundle(
                registrationId,
                address.deviceId,
                null,
                null,
                signedPreKey.id,
                signedPreKey.keyPair.publicKey,
                signedPreKey.signature,
                identity.identityKey,
                kyberPreKey.id,
                kyberPreKey.keyPair.publicKey,
                kyberPreKey.signature
            )
        }
    }

    val samus = TestDevice("samus")
    val zelda = TestDevice("zelda")

    fun send(from: TestDevice, to: TestDevice, text: String): CiphertextMessage {
        val cipher = SessionCipher(from.store, to.address, from.address)
        return cipher.encrypt(text.encodeToByteArray())
    }

    fun receive(receiver: TestDevice, sender: TestDevice, message: CiphertextMessage): String {
        val cipher = SessionCipher(receiver.store, sender.address, receiver.address)
        val bytes = message.serialize()
        val plaintext: ByteArray = when (message.type) {
            CiphertextMessageType.PREKEY -> {
                cipher.decrypt(PreKeySignalMessage.deserialize(bytes))
            }
            CiphertextMessageType.WHISPER -> {
                cipher.decrypt(SignalMessage.deserialize(bytes))
            }
            else -> {
                throw IllegalStateException("wrong message type " + message.type)
            }
        }
        return plaintext.decodeToString()
    }

    fun startSession(from: TestDevice, to: TestDevice, bundle: PreKeyBundle) {
        SessionBuilder(from.store, to.address, from.address).process(bundle)
    }

    @Test
    fun testSendMessages() {
        startSession(samus, zelda, zelda.getBundle())

        val first = send(samus, zelda, "hello zelda")
        assertEquals(CiphertextMessageType.PREKEY, first.type)
        assertEquals("hello zelda", receive(zelda, samus, first))

        val answer = send(zelda, samus, "hello samus")
        assertEquals(CiphertextMessageType.WHISPER, answer.type)
        assertEquals("hello samus", receive(samus, zelda, answer))

        // some more back and forth
        for (i in 0 until 5) {
            assertEquals("samus $i", receive(zelda, samus, send(samus, zelda, "samus $i")))
            assertEquals("zelda $i", receive(samus, zelda, send(zelda, samus, "zelda $i")))
        }
    }

    @Test
    fun testDecryptByType() {
        startSession(samus, zelda, zelda.getBundle())
        val zeldaCipher = SessionCipher(zelda.store, samus.address, zelda.address)
        val samusCipher = SessionCipher(samus.store, zelda.address, samus.address)

        val first = send(samus, zelda, "prekey")
        assertEquals("prekey", zeldaCipher.decrypt(first.type, first.serialize()).decodeToString())

        val answer = send(zelda, samus, "whisper")
        assertEquals("whisper", samusCipher.decrypt(answer.type, answer.serialize()).decodeToString())
    }

    @Test
    fun testDecryptWrongType() {
        startSession(samus, zelda, zelda.getBundle())
        val message = send(samus, zelda, "hi")
        val cipher = SessionCipher(zelda.store, samus.address, zelda.address)

        assertFailsWith<InvalidMessageException> {
            cipher.decrypt(CiphertextMessageType.SENDER_KEY, message.serialize())
        }
    }

    @Test
    fun testPreKeyGetsUsed() {
        startSession(samus, zelda, zelda.getBundle())
        receive(zelda, samus, send(samus, zelda, "hi"))

        // one-time pre key has to be gone now
        assertFalse(zelda.store.preKeyStore.containsPreKey(zelda.preKey.id))
        assertTrue(zelda.store.kyberPreKeyStore.isKyberPreKeyUsed(zelda.kyberPreKey.id))
        assertTrue(zelda.store.sessionStore.containsSession(samus.address))
        assertEquals(samus.identity.identityKey, zelda.store.getIdentity(samus.address))
    }

    @Test
    fun testOneTimeKyberPreKey() {
        val oneTimeKey = KeyHelper.generateKyberPreKeys(zelda.identity, 10, 1)[0]
        zelda.store.storeKyberPreKey(oneTimeKey.id, oneTimeKey, false)
        val bundle = PreKeyBundle(
            zelda.registrationId,
            zelda.address.deviceId,
            zelda.preKey.id,
            zelda.preKey.keyPair.publicKey,
            zelda.signedPreKey.id,
            zelda.signedPreKey.keyPair.publicKey,
            zelda.signedPreKey.signature,
            zelda.identity.identityKey,
            oneTimeKey.id,
            oneTimeKey.keyPair.publicKey,
            oneTimeKey.signature
        )
        startSession(samus, zelda, bundle)

        assertEquals("one-time kyber", receive(zelda, samus, send(samus, zelda, "one-time kyber")))
        // the one-time key is gone, the last resort key is still there
        assertFalse(zelda.store.kyberPreKeyStore.containsKyberPreKey(oneTimeKey.id))
        assertTrue(zelda.store.kyberPreKeyStore.containsKyberPreKey(zelda.kyberPreKey.id))
    }

    @Test
    fun testLastResortKyberPreKeyStays() {
        startSession(samus, zelda, zelda.getBundle())
        receive(zelda, samus, send(samus, zelda, "hi"))

        assertTrue(zelda.store.kyberPreKeyStore.containsKyberPreKey(zelda.kyberPreKey.id))
        assertTrue(zelda.store.kyberPreKeyStore.isKyberPreKeyUsed(zelda.kyberPreKey.id))
    }

    @Test
    fun testWithoutOneTimePreKey() {
        startSession(samus, zelda, zelda.getBundleWithoutPreKey())

        assertEquals("no pre key", receive(zelda, samus, send(samus, zelda, "no pre key")))
        assertTrue(zelda.store.preKeyStore.containsPreKey(zelda.preKey.id))
    }

    @Test
    fun testNoSession() {
        val e = assertFailsWith<NoSessionException> {
            send(samus, zelda, "test")
        }
        assertEquals(zelda.address, e.address)
    }

    @Test
    fun testWrongSignature() {
        val bundle = zelda.getBundle()
        // change one byte of the signature
        bundle.signedPreKeySignature[0] = (bundle.signedPreKeySignature[0] + 1).toByte()

        assertFailsWith<InvalidKeyException> {
            startSession(samus, zelda, bundle)
        }
    }

    @Test
    fun testChangedIdentity() {
        samus.store.saveIdentity(zelda.address, IdentityKeyPair.generate().identityKey)

        val e = assertFailsWith<UntrustedIdentityException> {
            startSession(samus, zelda, zelda.getBundle())
        }
        // the key from the bundle, not the one we had before
        assertEquals(zelda.address, e.address)
        assertEquals(zelda.identity.identityKey, e.identityKey)
    }

    @Test
    fun testChangedIdentityOnReceive() {
        zelda.store.saveIdentity(samus.address, IdentityKeyPair.generate().identityKey)
        startSession(samus, zelda, zelda.getBundle())
        val message = send(samus, zelda, "hi")

        val e = assertFailsWith<UntrustedIdentityException> {
            receive(zelda, samus, message)
        }
        assertEquals(samus.address, e.address)
        assertEquals(samus.identity.identityKey, e.identityKey)
    }

    @Test
    fun testDuplicateMessage() {
        startSession(samus, zelda, zelda.getBundle())
        receive(zelda, samus, send(samus, zelda, "first"))
        receive(samus, zelda, send(zelda, samus, "answer"))

        val message = send(samus, zelda, "again")
        receive(zelda, samus, message)

        assertFailsWith<DuplicateMessageException> {
            receive(zelda, samus, message)
        }
    }

    @Test
    fun testMissingPreKey() {
        startSession(samus, zelda, zelda.getBundle())
        val message = send(samus, zelda, "hi")
        zelda.store.removePreKey(zelda.preKey.id)

        val e = assertFailsWith<InvalidKeyIdException> {
            receive(zelda, samus, message)
        }
        assertEquals(zelda.preKey.id, e.keyId)
    }

    @Test
    fun testDeleteSession() {
        startSession(samus, zelda, zelda.getBundle())
        assertTrue(samus.store.containsSession(zelda.address))

        samus.store.deleteSession(zelda.address)
        assertFalse(samus.store.containsSession(zelda.address))
        assertFailsWith<NoSessionException> {
            send(samus, zelda, "gone")
        }

        // a new session works again
        startSession(samus, zelda, zelda.getBundle())
        assertEquals("fresh start", receive(zelda, samus, send(samus, zelda, "fresh start")))
    }

    @Test
    fun testDeviceIds() {
        val store = storeWithSomeSessions()

        // sorted, and only the ones of that name
        assertEquals(listOf(1, 3), store.getDeviceIds("zelda"))
        assertEquals(listOf(2), store.getDeviceIds("peach"))
        assertEquals(listOf<Int>(), store.getDeviceIds("daisy"))
    }

    @Test
    fun testDeleteAllSessions() {
        val store = storeWithSomeSessions()

        store.deleteAllSessions("zelda")
        assertEquals(listOf<Int>(), store.getDeviceIds("zelda"))
        assertFalse(store.containsSession(ProtocolAddress("zelda", 1)))
        // peach is still there
        assertTrue(store.containsSession(ProtocolAddress("peach", 2)))
    }

    // the same record under a few addresses, the store doesn't care what's inside
    fun storeWithSomeSessions(): InMemorySessionStore {
        startSession(samus, zelda, zelda.getBundle())
        val record = samus.store.loadSession(zelda.address)!!

        val store = InMemorySessionStore()
        store.storeSession(ProtocolAddress("zelda", 3), record)
        store.storeSession(ProtocolAddress("zelda", 1), record)
        store.storeSession(ProtocolAddress("peach", 2), record)
        return store
    }

    @Test
    fun testStoreExceptionComesThrough() {
        val error = IllegalStateException("database not available")
        val brokenStore = object : ProtocolStore by samus.store {
            override fun loadSession(address: ProtocolAddress): SessionRecord? {
                throw error
            }
        }

        val thrown = assertFailsWith<IllegalStateException> {
            SessionBuilder(brokenStore, zelda.address, samus.address).process(zelda.getBundle())
        }
        // has to be the same exception and not some wrapped one
        assertSame(error, thrown)
    }

    @Test
    fun testHasCurrentState() {
        startSession(samus, zelda, zelda.getBundle())
        val record = samus.store.loadSession(zelda.address)!!
        assertTrue(record.hasCurrentState())

        // still there after a round trip through bytes
        assertTrue(SessionRecord.deserialize(record.serialize()).hasCurrentState())
    }

    @Test
    fun testArchiveCurrentState() {
        startSession(samus, zelda, zelda.getBundle())
        receive(zelda, samus, send(samus, zelda, "first"))
        receive(samus, zelda, send(zelda, samus, "answer"))
        val onTheWay = send(samus, zelda, "on the way")

        val record = zelda.store.loadSession(samus.address)!!
        record.archiveCurrentState()
        assertFalse(record.hasCurrentState())
        zelda.store.storeSession(samus.address, record)

        assertFailsWith<NoSessionException> {
            send(zelda, samus, "can't send")
        }
        // the old session can still decrypt it
        assertEquals("on the way", receive(zelda, samus, onTheWay))
    }

    @Test
    fun testSimultaneousStart() {
        // both fetch the bundle of the other one before any message arrived
        startSession(samus, zelda, zelda.getBundle())
        startSession(zelda, samus, samus.getBundle())

        val fromSamus = send(samus, zelda, "hi from samus")
        val fromZelda = send(zelda, samus, "hi from zelda")
        assertEquals(CiphertextMessageType.PREKEY, fromSamus.type)
        assertEquals(CiphertextMessageType.PREKEY, fromZelda.type)

        assertEquals("hi from samus", receive(zelda, samus, fromSamus))
        assertEquals("hi from zelda", receive(samus, zelda, fromZelda))

        // now they each use a different session, but it has to work anyway
        assertEquals("samus again", receive(zelda, samus, send(samus, zelda, "samus again")))
        assertEquals("zelda again", receive(samus, zelda, send(zelda, samus, "zelda again")))

        // and keep working after that
        for (i in 0 until 3) {
            assertEquals("samus $i", receive(zelda, samus, send(samus, zelda, "samus $i")))
            assertEquals("zelda $i", receive(samus, zelda, send(zelda, samus, "zelda $i")))
        }
        assertTrue(samus.store.loadSession(zelda.address)!!.hasCurrentState())
        assertTrue(zelda.store.loadSession(samus.address)!!.hasCurrentState())
    }

    @Test
    fun testReplayedMessage() {
        // without one-time pre key, so only the last resort Kyber key could stop it
        startSession(samus, zelda, zelda.getBundleWithoutPreKey())
        val message = send(samus, zelda, "only once")
        assertEquals("only once", receive(zelda, samus, message))

        // the session is gone (e.g. reinstall or broken), and someone sends the same message again
        zelda.store.deleteSession(samus.address)
        assertFailsWith<ReusedBaseKeyException> {
            receive(zelda, samus, message)
        }
    }

    @Test
    fun testReusedBaseKeyComesThrough() {
        val error = ReusedBaseKeyException("seen that one before")
        val replayStore = object : ProtocolStore by zelda.store {
            override fun markKyberPreKeyUsed(id: Int, signedPreKeyId: Int, baseKey: PublicKey) {
                throw error
            }
        }
        startSession(samus, zelda, zelda.getBundle())
        val message = PreKeySignalMessage.deserialize(send(samus, zelda, "hi").serialize())

        val thrown = assertFailsWith<ReusedBaseKeyException> {
            SessionCipher(replayStore, samus.address, zelda.address).decrypt(message)
        }
        assertSame(error, thrown)
    }

    @Test
    fun testSessionRecordSerialize() {
        startSession(samus, zelda, zelda.getBundle())
        val record = samus.store.loadSession(zelda.address)!!

        val copy = SessionRecord.deserialize(record.serialize())
        assertContentEquals(record.serialize(), copy.serialize())
    }

    @Test
    fun testInvalidBytes() {
        val bytes = byteArrayOf(1, 2, 3)
        assertFailsWith<InvalidMessageException> { PreKeySignalMessage.deserialize(bytes) }
        assertFailsWith<InvalidMessageException> { SignalMessage.deserialize(bytes) }
        assertFailsWith<InvalidSessionException> { SessionRecord.deserialize(bytes) }
    }
}
