# NextDNS Configurator

Android app for managing NextDNS profiles, monitoring DNS logs and analytics, and managing domain rules and configuration backups.

## Structure and stack

- `app/` is the only application module (`:app`). Kotlin source code lives in `app/src/main/java/id/ridhozahrann/nextdns/`.
  - `MainActivity.kt` is the app entry point. `ui/screens/`, `ui/components/`, and `ui/theme/` contain the Compose UI. `ui/state/` contains `MainViewModel` and controllers/coordinators for logs, domain lists, guides, and backups.
  - `data/api/` contains the `NextDnsRepository` contract and `NextDnsApiClient` implementation. `data/model/` contains data models, while `data/guide/` handles parsers and community guide sources.
  - `core/` handles credential and preference storage, biometrics, profile backup and comparison, profile auditing, and UI strings. `tile/` contains the Android Quick Settings tile service.
- `app/src/main/assets/` contains the feature catalog and bundled guide fallbacks. `app/src/main/res/` contains Android resources. JVM tests live in `app/src/test/` and instrumented UI tests live in `app/src/androidTest/`.
- `gradle/wrapper/` pins the Gradle version. `.github/workflows/` runs CI and releases. `docs/` contains the documentation site, while `fastlane/` and `fdroid/` contain distribution metadata.

The primary stack uses Kotlin, Jetpack Compose Material 3, AndroidX ViewModel, coroutines and `StateFlow`, OkHttp, and `kotlinx.serialization`. Credentials are encrypted with AES-GCM via Android Keystore. Builds use Gradle Kotlin DSL and Android Gradle Plugin, targeting JVM 17 bytecode, `compileSdk` and `targetSdk` 36, and `minSdk` 26.

## Build and test

Use JDK 21 as in CI and install Android SDK Platform 36. Run the Gradle Wrapper from the repository root.

```powershell
# Windows PowerShell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat connectedDebugAndroidTest
```

```bash
# Linux or macOS
./gradlew testDebugUnitTest assembleDebug
./gradlew connectedDebugAndroidTest
```

- `testDebugUnitTest` runs JVM tests with JUnit 4, Coroutines Test, and MockWebServer. CI also runs `assembleDebug`, which outputs the APK to `app/build/outputs/apk/debug/`.
- `connectedDebugAndroidTest` runs Compose tests on a running emulator or connected Android device.
- Use `assembleRelease` to verify builds with R8 minification and resource shrinking. Follow the signing section in [README.md](README.md) for release APKs.

## When adding features or fixing bugs

- **State and profile switching.** Trace events from screens to `MainViewModel` and the relevant controller or coordinator. For asynchronous operations, ensure responses from stale sessions cannot overwrite the active profile's state. Preserve rollback on API failure and existing Undo actions. Add regression tests in `MainViewModelTest` for state behavior changes.
- **API contracts and catalog.** Preserve defensive JSON parsing, dynamic boolean toggle detection, and metadata in `app/src/main/assets/features_catalog.json`. For payload or response-handling changes, update `NextDnsApiClientTest` with MockWebServer and the relevant parser tests.
- **Privacy and data compatibility.** Send `X-Api-Key` only to `api.nextdns.io` and keep credentials out of logs, backups, and fixtures. Preserve the HTTPS and backup settings in the manifest. When changing account storage, preferences, or backup formats, verify backward-compatible reading of older data and restore flows.
- **UI and strings.** Keep English UI strings in `AppStrings.En`. Reuse existing Compose components and semantic color tokens from the theme. Run `LocalizationTest` and `CatalogIntegrityTest` when changing strings or the catalog. Check `CriticalFlowsComposeTest` when changing primary UI flows.

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution conventions and [PRD.md](PRD.md) for product requirements.
