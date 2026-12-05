package de.appfussel.libsignal

import org.signal.libsignal.protocol.DuplicateMessageException as JavaDuplicateMessageException
import org.signal.libsignal.protocol.InvalidKeyException as JavaInvalidKeyException
import org.signal.libsignal.protocol.InvalidKeyIdException as JavaInvalidKeyIdException
import org.signal.libsignal.protocol.InvalidMessageException as JavaInvalidMessageException
import org.signal.libsignal.protocol.InvalidSessionException as JavaInvalidSessionException
import org.signal.libsignal.protocol.InvalidVersionException as JavaInvalidVersionException
import org.signal.libsignal.protocol.LegacyMessageException as JavaLegacyMessageException
import org.signal.libsignal.protocol.NoSessionException as JavaNoSessionException
import org.signal.libsignal.protocol.ReusedBaseKeyException as JavaReusedBaseKeyException
import org.signal.libsignal.protocol.UntrustedIdentityException as JavaUntrustedIdentityException

// turns the exceptions from the java library into our own ones
internal fun <T> catchSignalErrors(block: () -> T): T {
    try {
        return block()
    } catch (e: JavaInvalidKeyException) {
        throw InvalidKeyException(e.message, e)
    } catch (e: JavaReusedBaseKeyException) {
        // before InvalidMessageException, it's a sub class of it in java
        val original = e.cause
        if (original is ReusedBaseKeyException) {
            throw original
        }
        throw ReusedBaseKeyException(e.message, e)
    } catch (e: JavaInvalidMessageException) {
        throw InvalidMessageException(e.message, e)
    } catch (e: JavaInvalidVersionException) {
        throw InvalidMessageException(e.message, e)
    } catch (e: JavaLegacyMessageException) {
        throw InvalidMessageException(e.message, e)
    } catch (e: JavaInvalidKeyIdException) {
        // if it came from one of our stores, throw the original one again (see JavaStores.kt)
        val original = e.cause
        if (original is InvalidKeyIdException) {
            throw original
        }
        throw InvalidKeyIdException(e.message, e)
    } catch (e: JavaInvalidSessionException) {
        throw InvalidSessionException(e.message, e)
    } catch (e: JavaNoSessionException) {
        throw NoSessionException(e.message, e)
    } catch (e: JavaUntrustedIdentityException) {
        throw UntrustedIdentityException(e.message, e)
    } catch (e: JavaDuplicateMessageException) {
        throw DuplicateMessageException(e.message, e)
    }
}
