package de.appfussel.libsignal

// name of the user + which of their devices
public data class ProtocolAddress(public val name: String, public val deviceId: Int) {

    override fun toString(): String {
        return "$name.$deviceId"
    }
}
