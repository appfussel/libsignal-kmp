package de.appfussel.libsignal

import org.signal.libsignal.protocol.groups.state.SenderKeyRecord as JavaSenderKeyRecord

public actual class SenderKeyRecord internal constructor(internal val delegate: JavaSenderKeyRecord) {

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SenderKeyRecord {
            return catchSignalErrors { SenderKeyRecord(JavaSenderKeyRecord(bytes)) }
        }
    }
}
