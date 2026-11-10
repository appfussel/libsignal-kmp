package de.appfussel.libsignal

import org.signal.libsignal.protocol.SignalProtocolAddress

internal fun ProtocolAddress.toJava(): SignalProtocolAddress {
    return SignalProtocolAddress(name, deviceId)
}

internal fun SignalProtocolAddress.toCommon(): ProtocolAddress {
    return ProtocolAddress(name, deviceId)
}
