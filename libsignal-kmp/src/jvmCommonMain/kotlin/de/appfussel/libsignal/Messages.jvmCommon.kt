package de.appfussel.libsignal

import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid
import org.signal.libsignal.protocol.message.PreKeySignalMessage as JavaPreKeySignalMessage
import org.signal.libsignal.protocol.message.SenderKeyDistributionMessage as JavaSenderKeyDistributionMessage
import org.signal.libsignal.protocol.message.SenderKeyMessage as JavaSenderKeyMessage
import org.signal.libsignal.protocol.message.SignalMessage as JavaSignalMessage

public actual class PreKeySignalMessage internal constructor(internal val delegate: JavaPreKeySignalMessage) {

    public actual val version: Int
        get() = delegate.messageVersion

    public actual val registrationId: Int
        get() = delegate.registrationId

    public actual val preKeyId: Int?
        get() {
            // java gives back an Optional here
            if (delegate.preKeyId.isPresent) {
                return delegate.preKeyId.get()
            }
            return null
        }

    public actual val signedPreKeyId: Int
        get() = delegate.signedPreKeyId

    public actual val identityKey: IdentityKey
        get() = IdentityKey(PublicKey(delegate.identityKey.publicKey))

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): PreKeySignalMessage {
            return catchSignalErrors { PreKeySignalMessage(JavaPreKeySignalMessage(bytes)) }
        }
    }
}

public actual class SignalMessage internal constructor(internal val delegate: JavaSignalMessage) {

    public actual val version: Int
        get() = delegate.messageVersion

    public actual val counter: Int
        get() = delegate.counter

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SignalMessage {
            return catchSignalErrors { SignalMessage(JavaSignalMessage(bytes)) }
        }
    }
}

public actual class SenderKeyDistributionMessage internal constructor(internal val delegate: JavaSenderKeyDistributionMessage) {

    public actual val distributionId: Uuid
        get() = delegate.distributionId.toKotlinUuid()

    public actual val chainId: Int
        get() = delegate.chainId

    public actual val iteration: Int
        get() = delegate.iteration

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SenderKeyDistributionMessage {
            return catchSignalErrors { SenderKeyDistributionMessage(JavaSenderKeyDistributionMessage(bytes)) }
        }
    }
}

public actual class SenderKeyMessage internal constructor(internal val delegate: JavaSenderKeyMessage) {

    public actual val distributionId: Uuid
        get() = delegate.distributionId.toKotlinUuid()

    public actual val chainId: Int
        get() = delegate.chainId

    public actual val iteration: Int
        get() = delegate.iteration

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SenderKeyMessage {
            return catchSignalErrors { SenderKeyMessage(JavaSenderKeyMessage(bytes)) }
        }
    }
}
