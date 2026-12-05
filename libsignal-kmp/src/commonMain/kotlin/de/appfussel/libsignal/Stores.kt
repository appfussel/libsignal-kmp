package de.appfussel.libsignal

import kotlin.uuid.Uuid

// IMPORTANT: libsignal calls the stores synchronously while encrypting/decrypting,
// so they should use a local database and not do network calls!
// If a store throws, the exception comes out at the caller unchanged.

public enum class Direction { SENDING, RECEIVING }

public enum class IdentityChange { NEW_OR_UNCHANGED, REPLACED_EXISTING }

public interface IdentityKeyStore {
    public fun getIdentityKeyPair(): IdentityKeyPair
    public fun getLocalRegistrationId(): Int
    public fun saveIdentity(address: ProtocolAddress, identityKey: IdentityKey): IdentityChange
    public fun isTrustedIdentity(address: ProtocolAddress, identityKey: IdentityKey, direction: Direction): Boolean
    public fun getIdentity(address: ProtocolAddress): IdentityKey?
}

public interface PreKeyStore {
    // should throw InvalidKeyIdException (with the id) if it doesn't exist
    public fun loadPreKey(id: Int): PreKeyRecord
    public fun storePreKey(id: Int, record: PreKeyRecord)
    // gets called after the pre key was used, one-time pre keys must not be used again
    public fun removePreKey(id: Int)
}

public interface SignedPreKeyStore {
    // should throw InvalidKeyIdException (with the id) if it doesn't exist
    public fun loadSignedPreKey(id: Int): SignedPreKeyRecord
    public fun storeSignedPreKey(id: Int, record: SignedPreKeyRecord)
}

public interface KyberPreKeyStore {
    // should throw InvalidKeyIdException (with the id) if it doesn't exist
    public fun loadKyberPreKey(id: Int): KyberPreKeyRecord
    // lastResort: the key stays after use. one-time keys (lastResort = false) must be
    // removed in markKyberPreKeyUsed, like normal pre keys
    public fun storeKyberPreKey(id: Int, record: KyberPreKeyRecord, lastResort: Boolean)
    // for last resort keys: throw ReusedBaseKeyException if this id + signedPreKeyId + baseKey came before
    public fun markKyberPreKeyUsed(id: Int, signedPreKeyId: Int, baseKey: PublicKey)
}

// libsignal only uses load and store, the rest is for you (e.g. dropping a broken session
// or finding out which devices of someone you already have a session with)
public interface SessionStore {
    public fun loadSession(address: ProtocolAddress): SessionRecord?
    public fun storeSession(address: ProtocolAddress, record: SessionRecord)
    public fun containsSession(address: ProtocolAddress): Boolean
    public fun deleteSession(address: ProtocolAddress)
    // all devices of name
    public fun deleteAllSessions(name: String)
    // device ids of name that have a session, all of them (not only the "sub devices" like in libsignal)
    public fun getDeviceIds(name: String): List<Int>
}

public interface SenderKeyStore {
    public fun storeSenderKey(sender: ProtocolAddress, distributionId: Uuid, record: SenderKeyRecord)
    public fun loadSenderKey(sender: ProtocolAddress, distributionId: Uuid): SenderKeyRecord?
}

public interface ProtocolStore :
    IdentityKeyStore,
    PreKeyStore,
    SignedPreKeyStore,
    KyberPreKeyStore,
    SessionStore,
    SenderKeyStore
