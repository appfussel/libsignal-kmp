package de.appfussel.libsignal

import java.time.Instant
import org.signal.libsignal.protocol.state.SessionRecord as JavaSessionRecord

public actual class SessionRecord internal constructor(internal val delegate: JavaSessionRecord) {

    public actual fun hasCurrentState(nowMillis: Long): Boolean {
        return delegate.hasSenderChain(Instant.ofEpochMilli(nowMillis))
    }

    public actual fun archiveCurrentState() {
        delegate.archiveCurrentState()
    }

    public actual fun serialize(): ByteArray {
        return delegate.serialize()
    }

    public actual companion object {
        public actual fun deserialize(bytes: ByteArray): SessionRecord {
            return catchSignalErrors { SessionRecord(JavaSessionRecord(bytes)) }
        }
    }
}
