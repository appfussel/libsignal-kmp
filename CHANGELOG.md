# Changelog

## 0.3.0 (upcoming)

- uses libsignal 0.108.7 (was 0.106.0)
- better exceptions: `address` + `identityKey` in `UntrustedIdentityException`, `address` in
  `NoSessionException`, `keyId` in `InvalidKeyIdException` (your own stores should pass the id)
- `SessionStore` has `containsSession`, `deleteSession`, `deleteAllSessions` and `getDeviceIds` now.
  **Breaking:** your own `SessionStore` has to implement them
- `SessionCipher.decrypt(type, bytes)` for messages as they come from the server
- `SessionRecord.hasCurrentState()` and `archiveCurrentState()`, e.g. to start over with a new
  bundle when a session is broken
- `KeyHelper.generateFirstPreKeyId()` (random start, so a reinstalled device doesn't reuse old ids)
  and `KeyHelper.nextPreKeyId(start, count)` to keep your own id counter
- one-time Kyber keys: `KeyHelper.generateKyberPreKeys`, `kyberPreKeyStart`/`kyberPreKeyCount` in
  `generatePreKeyUpload`, `PreKeyUpload.kyberPreKeys`. `toBundle()` takes a one-time Kyber key if there is one.
  **Breaking:** `KyberPreKeyStore.storeKyberPreKey` has a `lastResort` parameter now, your own store has to
  remove one-time keys in `markKyberPreKeyUsed`
- `ReusedBaseKeyException`: your own `KyberPreKeyStore` should throw it in `markKyberPreKeyUsed` when a
  last resort key comes with the same signed pre key id and base key again (someone replays a message)

## 0.2.0

- safety numbers with `NumericFingerprintGenerator` (60 digits + scannable QR code part)
- now on Maven Central, no more zip in the GitHub release

## 0.1.0

First version, uses libsignal 0.106.0. Android + JVM.

- keys (normal + kyber), pre keys and KeyHelper (incl. `generatePreKeyUpload`)
- 1:1 chats with SessionBuilder / SessionCipher
- group chats with GroupSessionBuilder / GroupCipher
- store interfaces + in memory stores for testing
