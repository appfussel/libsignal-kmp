package de.appfussel.libsignal

public expect class SessionRecord {

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SessionRecord
    }
}
