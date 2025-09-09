```markdown
# Spec 06 — Dependencies & Build Matrix

Purpose: record the concrete, pinned dependency and tool versions used by this prototype and provide clear upgrade guidance so the project stays reproducible and consistent across environments.

This file is authoritative for development and CI configuration. When a dependency is upgraded, update `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, and this spec together.

## Current pinned matrix (single source of truth is `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties`)

- Gradle wrapper: `8.11.1` (see `gradle/wrapper/gradle-wrapper.properties`)
- Android Gradle Plugin (AGP): `8.10.1` (`libs.versions.toml` `agp`)
- Kotlin: `2.1.0` (`libs.versions.toml` `kotlin`) — requires Java 17
- Java (toolchain / jvmTarget): `17` (enforced in `build.gradle.kts`)
- Android compileSdk: `35` (see `app/build.gradle.kts`)
- Android minSdk: `24`, targetSdk: `35` (see `app/build.gradle.kts`)

Libraries (from `gradle/libs.versions.toml`):

- `core-ktx`: `1.16.0` (alias `coreKtx`)
- `lifecycle-runtime-ktx`: `2.7.0`
- `activity-compose`: `1.9.0`
- Compose BOM: `2024.04.00` (compose platform pin)
- `desugar_jdk_libs`: `2.0.4`
- `junit`: `4.13.2` (unit tests)
- `androidx.test.ext:junit`: `1.1.5` (androidTest)
- `espresso-core`: `3.5.1`
- Chaquopy Gradle plugin: `16.0.0` (libraries table) and Chaquopy runtime configured in `app/build.gradle.kts` as `3.12` — NOTE: runtime vs plugin version differ and must be reconciled when upgrading.

Other direct implementation libs pinned in `app/build.gradle.kts`:

- `androidx.appcompat:appcompat:1.6.1`
- `com.google.android.material:material:1.9.0`
- `com.google.android.gms:play-services-location:21.0.1`

NDK
- `ndkVersion = "25.2.9519653"` (see `app/build.gradle.kts`) — keep in sync with installed NDK on dev machines/CI

Chaquopy
- The project uses Chaquopy for Python interop. There are two places where Chaquopy versions appear:
  - the Gradle plugin entry in `gradle/libs.versions.toml` (`plugins.chaquopy` = `16.0.0`) and
  - the `chaquopy { version = "3.12" }` entry in `app/build.gradle.kts` (this configures the runtime packaging behavior).

  These must be kept compatible. When upgrading Chaquopy, consult Chaquopy release notes and the Gradle plugin docs; prefer keeping plugin/runtime pairs recommended by Chaquopy.

Notes & upgrade guidance
- Kotlin 2.x requires Java 17. Do not upgrade Kotlin to a newer major release without verifying Java toolchain compatibility.
- AGP upgrades are sensitive: upgrade AGP and Gradle together using the Android Gradle Plugin upgrade guide. Test the full build on CI after any AGP/Gradle bump.
- Compose BOM: prefer upgrading via compose BOM to keep Compose modules consistent; use the BOM change as the single upgrade point for Compose artifacts.
- When upgrading `desugar_jdk_libs`, be careful of runtime compatibility on minSdk 24; test on devices/emulators for regressions.
- Keep NDK pinned for reproducible native builds; update only when necessary for toolchain/ABI support.

CI notes
- CI must use Gradle wrapper from the repo (`./gradlew`) to ensure consistent Gradle version.
- Ensure CI images include Java 17, Android SDK 35 (or newer compatible with compileSdk 35), and the pinned NDK version if native parts are built.

How to update versions safely (recommended process)
1. Create a branch `deps/upgrade-X` with changes to `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties` and `docs/specs/spec06-Dependencies.md`.
2. Run a full build and tests locally: `./gradlew clean assembleDebug test`.
3. Run instrumentation and smoke tests on emulator/device if available.
4. If failures appear, revert and file an issue; otherwise open a PR linking the change to the spec update.

Where to update in the repo
- Primary version pins: `gradle/libs.versions.toml`
- Gradle wrapper: `gradle/wrapper/gradle-wrapper.properties`
- Local build settings: `build.gradle.kts` and `app/build.gradle.kts`
- Document the change in `docs/specs/spec06-Dependencies.md` (this file).

Acceptance criteria
- `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, and `docs/specs/spec06-Dependencies.md` must be consistent (same versions recorded in spec and files) and documented with upgrade steps.

``` 
