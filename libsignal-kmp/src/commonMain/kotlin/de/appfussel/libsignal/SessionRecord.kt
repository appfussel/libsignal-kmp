package de.appfussel.libsignal

public expect class SessionRecord {

    // false if there is no session we can send with (none yet, archived or too old)
    public fun hasCurrentState(nowMillis: Long = currentTimeMillis()): Boolean

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SessionRecord
    }
}
