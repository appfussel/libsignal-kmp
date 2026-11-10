package de.appfussel.libsignal

import kotlin.uuid.Uuid

public enum class CiphertextMessageType(public val value: Int) {
    WHISPER(2), // normal message in an existing session
    PREKEY(3), // first message(s), the receiver builds the session from it
    SENDER_KEY(7),
    PLAINTEXT(8);

    public companion object {
        public fun fromValue(value: Int): CiphertextMessageType {
            for (type in entries) {
                if (type.value == value) {
                    return type
                }
            }
            throw InvalidMessageException("Unknown message type $value")
        }
    }
}

/**
 * What [SessionCipher.encrypt] and [GroupCipher.encrypt] return.
 * The receiver needs the type to know how to deserialize it.
 */
public class CiphertextMessage(public val type: CiphertextMessageType, private val bytes: ByteArray) {

    public fun serialize(): ByteArray {
        return bytes.copyOf()
    }
}

public expect class PreKeySignalMessage {

    public val version: Int
    public val registrationId: Int // of the sender
    public val preKeyId: Int? // null if no one-time pre key was used
    public val signedPreKeyId: Int
    public val identityKey: IdentityKey // of the sender

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): PreKeySignalMessage
    }
}

public expect class SignalMessage {

    public val version: Int
    public val counter: Int

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SignalMessage
    }
}

// has to be sent to every group member via a normal 1:1 session
public expect class SenderKeyDistributionMessage {

    public val distributionId: Uuid
    public val chainId: Int
    public val iteration: Int

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SenderKeyDistributionMessage
    }
}

public expect class SenderKeyMessage {

    public val distributionId: Uuid
    public val chainId: Int
    public val iteration: Int

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SenderKeyMessage
    }
}
