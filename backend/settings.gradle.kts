// Lets Gradle download the Java 25 toolchain from build.gradle.kts when the machine doesn't have it,
// so ./gradlew runs on any JDK that Gradle itself supports (17 or newer).
plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

rootProject.name = "account-management"
