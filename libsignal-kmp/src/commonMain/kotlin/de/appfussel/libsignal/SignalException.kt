package de.appfussel.libsignal

public open class SignalException(message: String?, cause: Throwable? = null) : Exception(message, cause)

public class InvalidKeyException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class InvalidMessageException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

// pre key doesn't exist (anymore)
public class InvalidKeyIdException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class NoSessionException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class UntrustedIdentityException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class DuplicateMessageException(message: String?, cause: Throwable? = null) : SignalException(message, cause)

public class InvalidSessionException(message: String?, cause: Throwable? = null) : SignalException(message, cause)
