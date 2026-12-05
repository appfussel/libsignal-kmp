package de.appfussel.libsignal

public open class SignalException(message: String?, cause: Throwable? = null) : Exception(message, cause)

public class InvalidKeyException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class InvalidMessageException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

// pre key doesn't exist (anymore). keyId is set when the store passes it
public class InvalidKeyIdException(
    message: String?,
    cause: Throwable? = null,
    public val keyId: Int? = null
) : SignalException(message, cause)

// no session (1:1) or no sender key (groups) for address
public class NoSessionException(
    message: String?,
    cause: Throwable? = null,
    public val address: ProtocolAddress? = null
) : SignalException(message, cause)

// address and the new key we don't trust. the key is only known when it came with a bundle or a PREKEY message
public class UntrustedIdentityException(
    message: String?,
    cause: Throwable? = null,
    public val address: ProtocolAddress? = null,
    public val identityKey: IdentityKey? = null
) : SignalException(message, cause)

// a last resort Kyber key was used with the same base key again, so someone sent the same PREKEY message twice.
// the KyberPreKeyStore throws it in markKyberPreKeyUsed
public class ReusedBaseKeyException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class DuplicateMessageException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class InvalidSessionException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

// scanned safety number has another version than ours
public class FingerprintVersionMismatchException(
    public val theirVersion: Int,
    public val ourVersion: Int,
    cause: Throwable? = null
) : SignalException("Fingerprint version $theirVersion, expected $ourVersion", cause)
