package de.appfussel.libsignal

import kotlin.uuid.Uuid

// Note: libsignal doesn't know who is in a group. If someone leaves, everyone has to use a new
// distributionId and send out new sender keys, otherwise the removed member can still read along.

public class GroupSessionBuilder(private val store: SenderKeyStore) {

    // returns the existing sender key if there already is one
    public fun create(sender: ProtocolAddress, distributionId: Uuid): SenderKeyDistributionMessage {
        return createSenderKeyDistributionMessage(sender, distributionId, store)
    }

    public fun process(sender: ProtocolAddress, message: SenderKeyDistributionMessage) {
        processSenderKeyDistributionMessage(sender, message, store)
    }
}

public class GroupCipher(private val store: SenderKeyStore, private val sender: ProtocolAddress) {

    public fun encrypt(distributionId: Uuid, plaintext: ByteArray): CiphertextMessage {
        try {
            return groupEncrypt(sender, distributionId, plaintext, store)
        } catch (e: NoSessionException) {
            throw NoSessionException(e.message, e.cause, sender)
        }
    }

    // NoSessionException if the sender key of sender hasn't arrived yet
    public fun decrypt(message: ByteArray): ByteArray {
        try {
            return groupDecrypt(sender, message, store)
        } catch (e: NoSessionException) {
            throw NoSessionException(e.message, e.cause, sender)
        }
    }
}

internal expect fun createSenderKeyDistributionMessage(
    sender: ProtocolAddress,
    distributionId: Uuid,
    store: SenderKeyStore
): SenderKeyDistributionMessage

internal expect fun processSenderKeyDistributionMessage(
    sender: ProtocolAddress,
    message: SenderKeyDistributionMessage,
    store: SenderKeyStore
)

internal expect fun groupEncrypt(
    sender: ProtocolAddress,
    distributionId: Uuid,
    plaintext: ByteArray,
    store: SenderKeyStore
): CiphertextMessage

internal expect fun groupDecrypt(sender: ProtocolAddress, message: ByteArray, store: SenderKeyStore): ByteArray
