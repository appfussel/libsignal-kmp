package de.appfussel.libsignal

public expect class SessionRecord {

    // false if there is no session we can send with (none yet, archived or too old)
    public fun hasCurrentState(nowMillis: Long = currentTimeMillis()): Boolean

    // moves the current session to the old ones, so the next message needs a new bundle.
    // old ones can still decrypt messages that were already on the way.
    // only changes this record, you have to store it again
    public fun archiveCurrentState()

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SessionRecord
    }
}
