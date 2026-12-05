package de.appfussel.libsignal

import java.util.UUID
import kotlin.uuid.toKotlinUuid
import org.signal.libsignal.protocol.IdentityKey as JavaIdentityKey
import org.signal.libsignal.protocol.IdentityKeyPair as JavaIdentityKeyPair
import org.signal.libsignal.protocol.InvalidKeyIdException as JavaInvalidKeyIdException
import org.signal.libsignal.protocol.ReusedBaseKeyException as JavaReusedBaseKeyException
import org.signal.libsignal.protocol.SignalProtocolAddress
import org.signal.libsignal.protocol.ecc.ECPublicKey
import org.signal.libsignal.protocol.groups.state.SenderKeyRecord as JavaSenderKeyRecord
import org.signal.libsignal.protocol.groups.state.SenderKeyStore as JavaSenderKeyStore
import org.signal.libsignal.protocol.state.IdentityKeyStore as JavaIdentityKeyStore
import org.signal.libsignal.protocol.state.KyberPreKeyRecord as JavaKyberPreKeyRecord
import org.signal.libsignal.protocol.state.KyberPreKeyStore as JavaKyberPreKeyStore
import org.signal.libsignal.protocol.state.PreKeyRecord as JavaPreKeyRecord
import org.signal.libsignal.protocol.state.PreKeyStore as JavaPreKeyStore
import org.signal.libsignal.protocol.state.SessionRecord as JavaSessionRecord
import org.signal.libsignal.protocol.state.SessionStore as JavaSessionStore
import org.signal.libsignal.protocol.state.SignedPreKeyRecord as JavaSignedPreKeyRecord
import org.signal.libsignal.protocol.state.SignedPreKeyStore as JavaSignedPreKeyStore

// Wraps our stores so the java library can use them.
// libsignal itself only calls some of the methods, the rest just throws.

// libsignal only lets its own InvalidKeyIdException through, so we have to wrap ours in it
private fun wrapKeyIdException(e: InvalidKeyIdException): JavaInvalidKeyIdException {
    val javaException = JavaInvalidKeyIdException(e.message)
    javaException.initCause(e)
    return javaException
}

internal class JavaIdentityKeyStoreAdapter(private val store: IdentityKeyStore) : JavaIdentityKeyStore {

    override fun getIdentityKeyPair(): JavaIdentityKeyPair {
        val keyPair = store.getIdentityKeyPair()
        val publicKey = JavaIdentityKey(keyPair.identityKey.publicKey.delegate)
        return JavaIdentityKeyPair(publicKey, keyPair.privateKey.delegate)
    }

    override fun getLocalRegistrationId(): Int {
        return store.getLocalRegistrationId()
    }

    override fun saveIdentity(address: SignalProtocolAddress, identityKey: JavaIdentityKey): JavaIdentityKeyStore.IdentityChange {
        val result = store.saveIdentity(address.toCommon(), IdentityKey(PublicKey(identityKey.publicKey)))
        if (result == IdentityChange.REPLACED_EXISTING) {
            return JavaIdentityKeyStore.IdentityChange.REPLACED_EXISTING
        }
        return JavaIdentityKeyStore.IdentityChange.NEW_OR_UNCHANGED
    }

    override fun isTrustedIdentity(
        address: SignalProtocolAddress,
        identityKey: JavaIdentityKey,
        direction: JavaIdentityKeyStore.Direction
    ): Boolean {
        var ourDirection = Direction.SENDING
        if (direction == JavaIdentityKeyStore.Direction.RECEIVING) {
            ourDirection = Direction.RECEIVING
        }
        return store.isTrustedIdentity(address.toCommon(), IdentityKey(PublicKey(identityKey.publicKey)), ourDirection)
    }

    override fun getIdentity(address: SignalProtocolAddress): JavaIdentityKey? {
        val identityKey = store.getIdentity(address.toCommon()) ?: return null
        return JavaIdentityKey(identityKey.publicKey.delegate)
    }
}

internal class JavaPreKeyStoreAdapter(private val store: PreKeyStore) : JavaPreKeyStore {

    override fun loadPreKey(preKeyId: Int): JavaPreKeyRecord {
        try {
            return store.loadPreKey(preKeyId).delegate
        } catch (e: InvalidKeyIdException) {
            throw wrapKeyIdException(e)
        }
    }

    override fun storePreKey(preKeyId: Int, record: JavaPreKeyRecord) {
        store.storePreKey(preKeyId, PreKeyRecord(record))
    }

    override fun containsPreKey(preKeyId: Int): Boolean {
        throw UnsupportedOperationException("not needed")
    }

    override fun removePreKey(preKeyId: Int) {
        store.removePreKey(preKeyId)
    }
}

internal class JavaSignedPreKeyStoreAdapter(private val store: SignedPreKeyStore) : JavaSignedPreKeyStore {

    override fun loadSignedPreKey(signedPreKeyId: Int): JavaSignedPreKeyRecord {
        try {
            return store.loadSignedPreKey(signedPreKeyId).delegate
        } catch (e: InvalidKeyIdException) {
            throw wrapKeyIdException(e)
        }
    }

    override fun loadSignedPreKeys(): List<JavaSignedPreKeyRecord> {
        throw UnsupportedOperationException("not needed")
    }

    override fun storeSignedPreKey(signedPreKeyId: Int, record: JavaSignedPreKeyRecord) {
        store.storeSignedPreKey(signedPreKeyId, SignedPreKeyRecord(record))
    }

    override fun containsSignedPreKey(signedPreKeyId: Int): Boolean {
        throw UnsupportedOperationException("not needed")
    }

    override fun removeSignedPreKey(signedPreKeyId: Int) {
        throw UnsupportedOperationException("not needed")
    }
}

internal class JavaKyberPreKeyStoreAdapter(private val store: KyberPreKeyStore) : JavaKyberPreKeyStore {

    override fun loadKyberPreKey(kyberPreKeyId: Int): JavaKyberPreKeyRecord {
        try {
            return store.loadKyberPreKey(kyberPreKeyId).delegate
        } catch (e: InvalidKeyIdException) {
            throw wrapKeyIdException(e)
        }
    }

    override fun loadKyberPreKeys(): List<JavaKyberPreKeyRecord> {
        throw UnsupportedOperationException("not needed")
    }

    // libsignal doesn't store Kyber keys itself, and we wouldn't know if it's a last resort key
    override fun storeKyberPreKey(kyberPreKeyId: Int, record: JavaKyberPreKeyRecord) {
        throw UnsupportedOperationException("not needed")
    }

    override fun containsKyberPreKey(kyberPreKeyId: Int): Boolean {
        throw UnsupportedOperationException("not needed")
    }

    override fun markKyberPreKeyUsed(kyberPreKeyId: Int, signedPreKeyId: Int, baseKey: ECPublicKey) {
        try {
            store.markKyberPreKeyUsed(kyberPreKeyId, signedPreKeyId, PublicKey(baseKey))
        } catch (e: ReusedBaseKeyException) {
            // same as with InvalidKeyIdException, libsignal only lets its own one through
            val javaException = JavaReusedBaseKeyException(e.message)
            javaException.initCause(e)
            throw javaException
        }
    }
}

internal class JavaSessionStoreAdapter(private val store: SessionStore) : JavaSessionStore {

    override fun loadSession(address: SignalProtocolAddress): JavaSessionRecord? {
        val record = store.loadSession(address.toCommon())
        return record?.delegate
    }

    override fun loadExistingSessions(addresses: List<SignalProtocolAddress>): List<JavaSessionRecord> {
        throw UnsupportedOperationException("not needed")
    }

    // in libsignal device 1 is the main device and doesn't count as sub device
    override fun getSubDeviceSessions(name: String): List<Int> {
        val result = mutableListOf<Int>()
        for (deviceId in store.getDeviceIds(name)) {
            if (deviceId != 1) {
                result.add(deviceId)
            }
        }
        return result
    }

    override fun storeSession(address: SignalProtocolAddress, record: JavaSessionRecord) {
        store.storeSession(address.toCommon(), SessionRecord(record))
    }

    override fun containsSession(address: SignalProtocolAddress): Boolean {
        return store.containsSession(address.toCommon())
    }

    override fun deleteSession(address: SignalProtocolAddress) {
        store.deleteSession(address.toCommon())
    }

    override fun deleteAllSessions(name: String) {
        store.deleteAllSessions(name)
    }
}

internal class JavaSenderKeyStoreAdapter(private val store: SenderKeyStore) : JavaSenderKeyStore {

    override fun storeSenderKey(sender: SignalProtocolAddress, distributionId: UUID, record: JavaSenderKeyRecord) {
        store.storeSenderKey(sender.toCommon(), distributionId.toKotlinUuid(), SenderKeyRecord(record))
    }

    override fun loadSenderKey(sender: SignalProtocolAddress, distributionId: UUID): JavaSenderKeyRecord? {
        val record = store.loadSenderKey(sender.toCommon(), distributionId.toKotlinUuid())
        return record?.delegate
    }
}
