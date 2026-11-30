import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    // api check, run "./gradlew apiDump" after changing the public api
    alias(libs.plugins.binary.compatibility.validator)
    alias(libs.plugins.maven.publish)
}

group = "de.appfussel"
// the release workflow sets the version with -Pversion=...
val versionProperty = providers.gradleProperty("version").orNull
version = if (versionProperty != null && versionProperty != "unspecified") {
    versionProperty
} else {
    "0.1.0-SNAPSHOT"
}

mavenPublishing {
    // false for now to check if everything works as intended
    publishToMavenCentral(automaticRelease = false)

    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }

    coordinates("de.appfussel", "libsignal-kmp", version.toString())

    pom {
        name = "libsignal-kmp"
        description = "Kotlin Multiplatform bindings for libsignal, the Signal Protocol implementation"
        url = "https://github.com/appfussel/libsignal-kmp"
        licenses {
            license {
                name = "AGPL-3.0-only"
                url = "https://www.gnu.org/licenses/agpl-3.0.txt"
            }
        }
        developers {
            developer {
                id = "webfussel"
                name = "Fiona Urban"
                url = "https://github.com/appfussel"
            }
        }
        scm {
            url = "https://github.com/appfussel/libsignal-kmp"
            connection = "scm:git:https://github.com/appfussel/libsignal-kmp.git"
            developerConnection = "scm:git:ssh://git@github.com/appfussel/libsignal-kmp.git"
        }
    }
}

kotlin {
    explicitApi()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    jvmToolchain(21)

    jvm {
        compilerOptions.jvmTarget = JvmTarget.JVM_17
    }

    android {
        namespace = "de.appfussel.libsignal"
        // has to be like this, otherwise the IDE doesn't find android-37.0
        compileSdk {
            version = release(37) { minorApiLevel = 0 }
        }
        minSdk = 26

        withHostTest {}

        compilerOptions.jvmTarget = JvmTarget.JVM_17
    }

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmCommon") {
                withJvm()
                // withAndroidTarget() didn't work with the new android plugin
                withCompilations { it.platformType == KotlinPlatformType.androidJvm }
            }
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        getByName("jvmCommonMain").dependencies {
            implementation(libs.libsignal.client)
        }
        androidMain.dependencies {
            implementation(libs.libsignal.android)
        }
    }
}
