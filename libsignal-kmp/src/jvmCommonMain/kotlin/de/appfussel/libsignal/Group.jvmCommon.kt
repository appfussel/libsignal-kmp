package de.appfussel.libsignal

import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import org.signal.libsignal.protocol.groups.GroupCipher as JavaGroupCipher
import org.signal.libsignal.protocol.groups.GroupSessionBuilder as JavaGroupSessionBuilder

internal actual fun createSenderKeyDistributionMessage(
    sender: ProtocolAddress,
    distributionId: Uuid,
    store: SenderKeyStore
): SenderKeyDistributionMessage {
    return catchSignalErrors {
        val builder = JavaGroupSessionBuilder(JavaSenderKeyStoreAdapter(store))
        val message = builder.create(sender.toJava(), distributionId.toJavaUuid())
        SenderKeyDistributionMessage(message)
    }
}

internal actual fun processSenderKeyDistributionMessage(
    sender: ProtocolAddress,
    message: SenderKeyDistributionMessage,
    store: SenderKeyStore
) {
    catchSignalErrors {
        val builder = JavaGroupSessionBuilder(JavaSenderKeyStoreAdapter(store))
        builder.process(sender.toJava(), message.delegate)
    }
}

internal actual fun groupEncrypt(
    sender: ProtocolAddress,
    distributionId: Uuid,
    plaintext: ByteArray,
    store: SenderKeyStore
): CiphertextMessage {
    return catchSignalErrors {
        val cipher = JavaGroupCipher(JavaSenderKeyStoreAdapter(store), sender.toJava())
        val message = cipher.encrypt(distributionId.toJavaUuid(), plaintext)
        CiphertextMessage(CiphertextMessageType.fromValue(message.type), message.serialize())
    }
}

internal actual fun groupDecrypt(sender: ProtocolAddress, message: ByteArray, store: SenderKeyStore): ByteArray {
    return catchSignalErrors {
        val cipher = JavaGroupCipher(JavaSenderKeyStoreAdapter(store), sender.toJava())
        cipher.decrypt(message)
    }
}
