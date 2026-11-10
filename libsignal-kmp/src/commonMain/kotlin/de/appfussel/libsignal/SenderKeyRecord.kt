package de.appfussel.libsignal

public expect class SenderKeyRecord {

    public fun serialize(): ByteArray

    public companion object {
        public fun deserialize(bytes: ByteArray): SenderKeyRecord
    }
}
