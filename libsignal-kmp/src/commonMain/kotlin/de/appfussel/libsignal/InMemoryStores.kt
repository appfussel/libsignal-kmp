package de.appfussel.libsignal

import kotlin.uuid.Uuid

// Stores that only keep everything in memory. Good for tests, but nothing is saved and they are not thread safe.
// The records are saved as bytes so changing a loaded record doesn't change the stored one.

// trusts an identity the first time and after that only if it didn't change
public class InMemoryIdentityKeyStore(
    private val identityKeyPair: IdentityKeyPair,
    private val registrationId: Int
) : IdentityKeyStore {

    private val identities = HashMap<ProtocolAddress, IdentityKey>()

    override fun getIdentityKeyPair(): IdentityKeyPair {
        return identityKeyPair
    }

    override fun getLocalRegistrationId(): Int {
        return registrationId
    }

    override fun saveIdentity(address: ProtocolAddress, identityKey: IdentityKey): IdentityChange {
        val oldKey = identities[address]
        identities[address] = identityKey

        if (oldKey != null && oldKey != identityKey) {
            return IdentityChange.REPLACED_EXISTING
        }
        return IdentityChange.NEW_OR_UNCHANGED
    }

    override fun isTrustedIdentity(address: ProtocolAddress, identityKey: IdentityKey, direction: Direction): Boolean {
        val savedKey = identities[address] ?: return true
        return savedKey == identityKey
    }

    override fun getIdentity(address: ProtocolAddress): IdentityKey? {
        return identities[address]
    }
}

public class InMemoryPreKeyStore : PreKeyStore {

    private val records = HashMap<Int, ByteArray>()

    override fun loadPreKey(id: Int): PreKeyRecord {
        val bytes = records[id] ?: throw InvalidKeyIdException("No pre key with id $id", null, id)
        return PreKeyRecord.deserialize(bytes)
    }

    override fun storePreKey(id: Int, record: PreKeyRecord) {
        records[id] = record.serialize()
    }

    override fun removePreKey(id: Int) {
        records.remove(id)
    }

    public fun containsPreKey(id: Int): Boolean {
        return records.containsKey(id)
    }
}

public class InMemorySignedPreKeyStore : SignedPreKeyStore {

    private val records = HashMap<Int, ByteArray>()

    override fun loadSignedPreKey(id: Int): SignedPreKeyRecord {
        val bytes = records[id] ?: throw InvalidKeyIdException("No signed pre key with id $id", null, id)
        return SignedPreKeyRecord.deserialize(bytes)
    }

    override fun storeSignedPreKey(id: Int, record: SignedPreKeyRecord) {
        records[id] = record.serialize()
    }
}

// one-time Kyber keys are removed after use, last resort keys stay and we only remember that they were used
public class InMemoryKyberPreKeyStore : KyberPreKeyStore {

    private val records = HashMap<Int, ByteArray>()
    private val usedIds = HashSet<Int>()
    private val lastResortIds = HashSet<Int>()
    // kyber id + signed pre key id + base key of every use of a last resort key
    private val lastResortUses = HashSet<Triple<Int, Int, PublicKey>>()

    override fun loadKyberPreKey(id: Int): KyberPreKeyRecord {
        val bytes = records[id] ?: throw InvalidKeyIdException("No Kyber pre key with id $id", null, id)
        return KyberPreKeyRecord.deserialize(bytes)
    }

    override fun storeKyberPreKey(id: Int, record: KyberPreKeyRecord, lastResort: Boolean) {
        records[id] = record.serialize()
        if (lastResort) {
            lastResortIds.add(id)
        } else {
            lastResortIds.remove(id)
        }
    }

    override fun markKyberPreKeyUsed(id: Int, signedPreKeyId: Int, baseKey: PublicKey) {
        if (!lastResortIds.contains(id)) {
            usedIds.add(id)
            records.remove(id)
            return
        }
        // add returns false if it was already there
        if (!lastResortUses.add(Triple(id, signedPreKeyId, baseKey))) {
            throw ReusedBaseKeyException("Kyber pre key $id was already used with this base key")
        }
        usedIds.add(id)
    }

    public fun containsKyberPreKey(id: Int): Boolean {
        return records.containsKey(id)
    }

    public fun isKyberPreKeyUsed(id: Int): Boolean {
        return usedIds.contains(id)
    }

    public fun isLastResortKyberPreKey(id: Int): Boolean {
        return lastResortIds.contains(id)
    }
}

public class InMemorySessionStore : SessionStore {

    private val sessions = HashMap<ProtocolAddress, ByteArray>()

    override fun loadSession(address: ProtocolAddress): SessionRecord? {
        val bytes = sessions[address] ?: return null
        return SessionRecord.deserialize(bytes)
    }

    override fun storeSession(address: ProtocolAddress, record: SessionRecord) {
        sessions[address] = record.serialize()
    }

    override fun containsSession(address: ProtocolAddress): Boolean {
        return sessions.containsKey(address)
    }

    override fun deleteSession(address: ProtocolAddress) {
        sessions.remove(address)
    }

    override fun deleteAllSessions(name: String) {
        for (deviceId in getDeviceIds(name)) {
            sessions.remove(ProtocolAddress(name, deviceId))
        }
    }

    override fun getDeviceIds(name: String): List<Int> {
        val result = mutableListOf<Int>()
        for ((name1, deviceId) in sessions.keys) {
            if (name1 == name) {
                result.add(deviceId)
            }
        }
        result.sort()
        return result
    }
}

public class InMemorySenderKeyStore : SenderKeyStore {

    // key is sender + distributionId
    private val records = HashMap<Pair<ProtocolAddress, Uuid>, ByteArray>()

    override fun storeSenderKey(sender: ProtocolAddress, distributionId: Uuid, record: SenderKeyRecord) {
        records[Pair(sender, distributionId)] = record.serialize()
    }

    override fun loadSenderKey(sender: ProtocolAddress, distributionId: Uuid): SenderKeyRecord? {
        val bytes = records[Pair(sender, distributionId)] ?: return null
        return SenderKeyRecord.deserialize(bytes)
    }
}

// all the in memory stores together
public class InMemoryProtocolStore(
    identityKeyPair: IdentityKeyPair,
    registrationId: Int,
    public val identityKeyStore: InMemoryIdentityKeyStore = InMemoryIdentityKeyStore(identityKeyPair, registrationId),
    public val preKeyStore: InMemoryPreKeyStore = InMemoryPreKeyStore(),
    public val signedPreKeyStore: InMemorySignedPreKeyStore = InMemorySignedPreKeyStore(),
    public val kyberPreKeyStore: InMemoryKyberPreKeyStore = InMemoryKyberPreKeyStore(),
    public val sessionStore: InMemorySessionStore = InMemorySessionStore(),
    public val senderKeyStore: InMemorySenderKeyStore = InMemorySenderKeyStore()
) : ProtocolStore,
    IdentityKeyStore by identityKeyStore,
    PreKeyStore by preKeyStore,
    SignedPreKeyStore by signedPreKeyStore,
    KyberPreKeyStore by kyberPreKeyStore,
    SessionStore by sessionStore,
    SenderKeyStore by senderKeyStore
