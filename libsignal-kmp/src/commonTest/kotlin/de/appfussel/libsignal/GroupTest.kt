package de.appfussel.libsignal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class GroupTest {

    val samus = ProtocolAddress("samus", 1)
    val zelda = ProtocolAddress("zelda", 1)
    val peach = ProtocolAddress("peach", 1)

    val samusStore = InMemorySenderKeyStore()
    val zeldaStore = InMemorySenderKeyStore()
    val peachStore = InMemorySenderKeyStore()

    val groupId = Uuid.random()

    // normally this would be sent with a 1:1 session, here we just give it directly to the others
    fun sendSamusKeyTo(groupId: Uuid, receivers: List<SenderKeyStore>) {
        val distribution = GroupSessionBuilder(samusStore).create(samus, groupId)
        val bytes = distribution.serialize()
        for (receiver in receivers) {
            GroupSessionBuilder(receiver).process(samus, SenderKeyDistributionMessage.deserialize(bytes))
        }
    }

    fun samusSends(groupId: Uuid, text: String): ByteArray {
        val message = GroupCipher(samusStore, samus).encrypt(groupId, text.encodeToByteArray())
        assertEquals(CiphertextMessageType.SENDER_KEY, message.type)
        return message.serialize()
    }

    fun receiveFromSamus(store: SenderKeyStore, message: ByteArray): String {
        return GroupCipher(store, samus).decrypt(message).decodeToString()
    }

    @Test
    fun testGroupMessages() {
        sendSamusKeyTo(groupId, listOf(zeldaStore, peachStore))

        for (i in 1..3) {
            val message = samusSends(groupId, "message $i")
            assertEquals("message $i", receiveFromSamus(zeldaStore, message))
            assertEquals("message $i", receiveFromSamus(peachStore, message))
        }
    }

    @Test
    fun testWrongOrder() {
        sendSamusKeyTo(groupId, listOf(zeldaStore))
        val first = samusSends(groupId, "first")
        val second = samusSends(groupId, "second")
        val third = samusSends(groupId, "third")

        assertEquals("third", receiveFromSamus(zeldaStore, third))
        assertEquals("first", receiveFromSamus(zeldaStore, first))
        assertEquals("second", receiveFromSamus(zeldaStore, second))
    }

    @Test
    fun testMessageInfo() {
        val distribution = GroupSessionBuilder(samusStore).create(samus, groupId)
        val first = SenderKeyMessage.deserialize(samusSends(groupId, "first"))
        val second = SenderKeyMessage.deserialize(samusSends(groupId, "second"))

        assertEquals(groupId, distribution.distributionId)
        assertEquals(groupId, first.distributionId)
        assertEquals(distribution.chainId, first.chainId)
        assertEquals(first.iteration + 1, second.iteration)
    }

    @Test
    fun testCreateTwice() {
        val first = GroupSessionBuilder(samusStore).create(samus, groupId)
        val second = GroupSessionBuilder(samusStore).create(samus, groupId)
        // should be the same key
        assertEquals(first.chainId, second.chainId)
    }

    @Test
    fun testEncryptWithoutKey() {
        assertFailsWith<NoSessionException> {
            samusSends(groupId, "no key")
        }
    }

    @Test
    fun testDecryptWithoutKey() {
        sendSamusKeyTo(groupId, listOf(zeldaStore))
        val message = samusSends(groupId, "only for zelda")

        val e = assertFailsWith<NoSessionException> {
            receiveFromSamus(peachStore, message)
        }
        assertEquals(samus, e.address)
    }

    @Test
    fun testDuplicateMessage() {
        sendSamusKeyTo(groupId, listOf(zeldaStore))
        val message = samusSends(groupId, "once")
        receiveFromSamus(zeldaStore, message)

        assertFailsWith<DuplicateMessageException> {
            receiveFromSamus(zeldaStore, message)
        }
    }

    @Test
    fun testRemoveMember() {
        sendSamusKeyTo(groupId, listOf(zeldaStore, peachStore))

        // peach leaves the group, so samus uses a new id and only sends the new key to zelda
        val newGroupId = Uuid.random()
        sendSamusKeyTo(newGroupId, listOf(zeldaStore))
        val message = samusSends(newGroupId, "without peach")

        assertEquals("without peach", receiveFromSamus(zeldaStore, message))
        assertFailsWith<NoSessionException> {
            receiveFromSamus(peachStore, message)
        }
    }

    @Test
    fun testStoreGetsRightId() {
        val ids = mutableListOf<Uuid>()
        val store = object : SenderKeyStore {
            override fun storeSenderKey(sender: ProtocolAddress, distributionId: Uuid, record: SenderKeyRecord) {
                ids.add(distributionId)
                samusStore.storeSenderKey(sender, distributionId, record)
            }

            override fun loadSenderKey(sender: ProtocolAddress, distributionId: Uuid): SenderKeyRecord? {
                ids.add(distributionId)
                return samusStore.loadSenderKey(sender, distributionId)
            }
        }
        val id = Uuid.parse("00112233-4455-6677-8899-aabbccddeeff")

        GroupSessionBuilder(store).create(samus, id)
        GroupCipher(store, samus).encrypt(id, byteArrayOf(1))

        assertTrue(ids.isNotEmpty())
        for (storedId in ids) {
            assertEquals(id, storedId)
        }
    }

    @Test
    fun testStoreExceptionComesThrough() {
        val error = IllegalStateException("database not available")
        val brokenStore = object : SenderKeyStore by samusStore {
            override fun loadSenderKey(sender: ProtocolAddress, distributionId: Uuid): SenderKeyRecord? {
                throw error
            }
        }

        val thrown = assertFailsWith<IllegalStateException> {
            GroupSessionBuilder(brokenStore).create(samus, groupId)
        }
        assertSame(error, thrown)
    }

    @Test
    fun testSenderKeyRecordSerialize() {
        GroupSessionBuilder(samusStore).create(samus, groupId)
        val record = samusStore.loadSenderKey(samus, groupId)!!

        val copy = SenderKeyRecord.deserialize(record.serialize())
        assertContentEquals(record.serialize(), copy.serialize())
    }

    @Test
    fun testInvalidBytes() {
        val bytes = byteArrayOf(1, 2, 3)
        assertFailsWith<InvalidMessageException> { SenderKeyDistributionMessage.deserialize(bytes) }
        assertFailsWith<InvalidMessageException> { SenderKeyMessage.deserialize(bytes) }
        assertFailsWith<InvalidMessageException> { SenderKeyRecord.deserialize(bytes) }
    }

    @Test
    fun testOldGroupMessage() {
        // message that was made with libsignal 0.106.0, see GroupFixtures.kt
        val distribution = SenderKeyDistributionMessage.deserialize(hex(recordedGroup.distribution))
        GroupSessionBuilder(zeldaStore).process(samus, distribution)

        assertEquals(Uuid.parse("0b2f5c3e-6d1a-4f8e-9c7b-2a1d3e4f5a6b"), distribution.distributionId)
        assertEquals("By the power of grayskull!", receiveFromSamus(zeldaStore, hex(recordedGroup.message)))
    }
}
