![libsignal-kmp](docs/banner.png)

[![Maven Central](https://img.shields.io/maven-central/v/de.appfussel/libsignal-kmp)](https://central.sonatype.com/artifact/de.appfussel/libsignal-kmp)
[![Build](https://github.com/appfussel/libsignal-kmp/actions/workflows/build.yml/badge.svg)](https://github.com/appfussel/libsignal-kmp/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)
![Platforms](https://img.shields.io/badge/platforms-android%20%7C%20jvm-lightgrey)
![libsignal](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fappfussel%2Flibsignal-kmp%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.libsignal&label=libsignal)
![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fappfussel%2Flibsignal-kmp%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.kotlin&label=kotlin&logo=kotlin&logoColor=white&color=7F52FF)
![Android API](https://img.shields.io/badge/API-26%2B-brightgreen?logo=android)

Kotlin Multiplatform wrapper around [libsignal](https://github.com/signalapp/libsignal) (the Signal Protocol library
from Signal) for Android and JVM.

I wrote this simply because there was no KMP version of libsignal yet. I'm also planning a few social apps
with KMP that will need this kind of encryption, so it made sense to build it once as a library.
It's still early, 1:1 chats and group chats work but the API might still change.

Under the hood it uses the official Java libraries from Signal:
- Android: `org.signal:libsignal-android`
- JVM: `org.signal:libsignal-client`

**No iOS support (for now):** I don't have any Apple devices to build or test on, and I'm not planning to buy
any as long as I'd have to pay for them privately. So right now there is no iOS target.

## Setup

It's on Maven Central. You also need the maven repo from Signal, they don't publish to maven central anymore:

```kotlin
repositories {
    mavenCentral()
    maven("https://build-artifacts.signal.org/libraries/maven/") {
        content { includeGroup("org.signal") }
    }
}

dependencies {
    implementation("de.appfussel:libsignal-kmp:<version>")
}
```

For local testing `./gradlew :libsignal-kmp:publishToMavenLocal` + `mavenLocal()` also works.

### Android

libsignal-android needs some extra stuff in the app, otherwise the build fails or the APK gets huge:

```kotlin
android {
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        resources {
            // desktop libraries from libsignal-client, not needed on android
            excludes += setOf("libsignal_jni*.so", "libsignal_jni*.dylib", "signal_jni*.dll")
        }
        jniLibs {
            // only used for libsignal's own tests
            excludes += "lib/*/libsignal_jni_testing.so"
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:<version>")
}
```

Also: `libsignal_jni.so` is about 120 MB per ABI because of debug info. Gradle strips it to around 10 MB,
but only if you have the NDK installed.

## How to use

### Stores

libsignal saves everything in "stores" (`IdentityKeyStore`, `PreKeyStore`, `SignedPreKeyStore`, `KyberPreKeyStore`,
`SessionStore`, `SenderKeyStore`, or all together as `ProtocolStore`). You have to implement them yourself,
e.g. with a local database.

Important: they get called in the middle of encrypting/decrypting, so don't do network calls in there.
Also only the public keys should ever leave the device!

For tests there is `InMemoryProtocolStore`, but that one forgets everything when the app closes.

### Uploading keys

Every device creates its keys once and uploads the public parts to the server:

```kotlin
val store = InMemoryProtocolStore(IdentityKeyPair.generate(), KeyHelper.generateRegistrationId())

// saves the private keys in the store and returns the public ones
val upload = KeyHelper.generatePreKeyUpload(store, deviceId = 1, signedPreKeyId = 1, kyberPreKeyId = 1, preKeyStart = 1, preKeyCount = 100, kyberPreKeyStart = 2, kyberPreKeyCount = 100)

// upload.identityKey, upload.signedPreKey, upload.kyberPreKey, upload.preKeys and upload.kyberPreKeys -> server
```

The server should give out one of the one-time pre keys and one of the one-time Kyber keys per request and
delete them after that. When the one-time Kyber keys are used up, it gives out `kyberPreKey` (the last resort key).

### 1:1 chat

```kotlin
val samus = ProtocolAddress("samus", 1)
val zelda = ProtocolAddress("zelda", 1)

// samus gets zelda's keys from the server and starts the session
SessionBuilder(samusStore, zelda, samus).process(
    PreKeyBundle(registrationId, deviceId, identityKey, signedPreKey, kyberPreKey, preKey)
)
val message = SessionCipher(samusStore, zelda, samus).encrypt("Hi Zelda".encodeToByteArray())
// send message.type and message.serialize() to zelda

// zelda
val text = when (type) {
    CiphertextMessageType.PREKEY -> SessionCipher(zeldaStore, samus, zelda).decrypt(PreKeySignalMessage.deserialize(bytes))
    CiphertextMessageType.WHISPER -> SessionCipher(zeldaStore, samus, zelda).decrypt(SignalMessage.deserialize(bytes))
    else -> throw IllegalStateException("not a 1:1 message")
}
```

### Group chat

Groups work with sender keys. Every member creates a sender key for the group and sends it to the
others with a normal 1:1 message. After that a group message only has to be encrypted once.

```kotlin
val groupId = Uuid.random()

// samus, once per group
val distribution = GroupSessionBuilder(samusStore).create(samus, groupId)
// send distribution.serialize() to every member

// zelda, after receiving it
GroupSessionBuilder(zeldaStore).process(samus, SenderKeyDistributionMessage.deserialize(bytes))

// samus sends something
val message = GroupCipher(samusStore, samus).encrypt(groupId, "Hi all".encodeToByteArray())

// zelda
val text = GroupCipher(zeldaStore, samus).decrypt(message.serialize())
```

Watch out: libsignal doesn't know who is in a group. If someone gets removed, you need a new group id
and new sender keys, otherwise they can still read the new messages.

### Safety numbers

To check that nobody is sitting in the middle, both sides can compare a safety number (same as in Signal).
Use something stable as identifier, e.g. the user id:

```kotlin
val fingerprint = NumericFingerprintGenerator().createFor(
    "samus".encodeToByteArray(), samusIdentityKey,
    "zelda".encodeToByteArray(), zeldaIdentityKey
)

fingerprint.formattedText() // 60 digits, the same for samus and zelda

// or as QR code: show fingerprint.serializeScannable(), the other side scans it and checks with
fingerprint.compareScannable(scannedBytes)
```

If an identity key changes, the safety number changes too.

### Errors

Everything that goes wrong is a `SignalException` (e.g. `UntrustedIdentityException`, `NoSessionException`,
`DuplicateMessageException`, `InvalidMessageException`).

## Building

```
./gradlew build
```

builds everything and runs the tests. If the public API changed, `./gradlew check` fails, then run
`./gradlew apiDump`.

New release: push a tag like `v0.1.0`, the GitHub action uploads it to Maven Central and creates the release
with the text from [CHANGELOG.md](CHANGELOG.md).

Updating libsignal: change the version in `gradle/libs.versions.toml`. There are tests with messages from an older
version (`MessageCompatibilityTest`, `GroupTest`), so if an update breaks old messages they fail.

## Support

If you want to support my work, you can do that on [Steady](https://steady.page/de/appfussel)
or [Patreon](https://www.patreon.com/cw/appfussel).

## License

AGPL-3.0, because libsignal is AGPL too. See [LICENSE](LICENSE).

## AI Disclosure

👤 Human only · 🤝 AI-assisted (reviewed and adjusted by a human) · 🤖 AI-generated

### Design & Planning
- 👤 Concept & feature planning
- 👤 Interface and Usability
- 👤 Architecture decisions

### Development
- 👤 Writing application code
- 👤 Refactoring
- 👤 Debugging
- 👤 Bug fixing
- 👤 Code review

### Testing
- 👤 Writing automated tests
- 👤 Manual testing

### Build & Deployment
- 👤 CI/CD pipeline
- 👤 Release management & publishing

### Documentation & Assets
- 👤 README
- 👤 JSdoc / rustdoc

> All AI-assisted work was done with the Enterprise Plan of Claude Code, which means none of the given input is allowed for AI training. Which in this project is... nothing.
