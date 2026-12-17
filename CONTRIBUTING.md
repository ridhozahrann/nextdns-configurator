# Contributing to NextDNS Configurator

Thank you for your interest in contributing to **NextDNS Configurator**! This guide covers how the project is organized, how to set up your local environment, and the conventions we follow.

---

## Ways to Contribute

- **Bug Reports:** Open an issue with your Android version, app version, steps to reproduce, and expected vs. actual behavior. Never include your `X-Api-Key` or private profile IDs in screenshots or logs.
- **Feature Requests:** Describe the use case clearly and explain how it fits a calm, safe-by-default NextDNS client.
- **Copy & Terminology:** Improve English UI copy in [`AppStrings.kt`](app/src/main/java/id/ridhozahrann/nextdns/core/i18n/AppStrings.kt).
- **Catalog & Guide Metadata:** Keep descriptions, risk badges, and blocklist metadata accurate in [`features_catalog.json`](app/src/main/assets/features_catalog.json).
- **Code & Tests:** Fix bugs, improve UI/UX, or add tests via pull requests.

---

## Development Setup

### Prerequisites

- **JDK:** 17 or 21
- **Android SDK:** `compileSdk 36`, `minSdk 26` (Android 8.0+)
- **Android Studio** (recent stable release) or command-line Gradle

### Build & Run Tests

From the repository root:

```bash
# Linux / macOS / Git Bash
./gradlew testDebugUnitTest assembleDebug
```

```powershell
# Windows PowerShell
.\gradlew.bat testDebugUnitTest assembleDebug
```

To build an R8-minified release APK locally (signed with the debug keystore unless `RELEASE_KEYSTORE_*` environment variables are set):

```bash
./gradlew assembleRelease
```

---

## Project Structure & Principles

Source code lives under `app/src/main/java/id/ridhozahrann/nextdns/`:

- `core/` — Security (`BiometricAuthHelper`), encrypted storage (`ApiKeyStore` using `AndroidKeyStore` AES-256-GCM), backup/compare (`ProfileBackupManager`, `ProfileCompareEngine`), health audit (`ProfileHealthAuditor`), localization (`AppStrings`), update checker, and helpers.
- `data/` — `NextDnsApiClient`, data models, community guide parsers/repository (`yokoffing` & `khanh0209q`), and regional blocklist registry.
- `ui/` — Jetpack Compose screens (`screens/`), reusable components (`components/`), state & coordinators (`state/`), and Material 3 theme (`theme/`).
- `tile/` — Android Quick Settings tile (`NextDnsTileService`).

### Core Project Principles

- **Lean Footprint & Zero Telemetry:** Do not add third-party analytics, crash-reporting, or heavy DI/networking frameworks without strong justification.
- **Security & Privacy First:** Keep `usesCleartextTraffic="false"`, `allowBackup="false"`, and minimal permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC`). Never log or transmit `X-Api-Key` anywhere other than `api.nextdns.io`.
- **3-Layer API Future-Proofing:** Preserve defensive JSON parsing (`ignoreUnknownKeys`), dynamic boolean toggle discovery, and the decoupled `features_catalog.json` metadata catalog.
- **Safe-by-Default UX:** Destructive or risky changes should warn clearly, support optimistic rollback on API failure, and offer Undo/non-destructive pause where appropriate.

---

## Coding, UI/UX & Localization Guidelines

- **Kotlin & Compose Material 3:** Follow existing Kotlin idioms and Material Design 3 patterns. Use `NextDnsThemeTokens.semantic` (from `Theme.kt`) for success/warning semantic colors instead of hardcoding colors.
- **UI Copy:** The app is English-only; add user-facing strings to `AppStrings.En` in `AppStrings.kt` and avoid hardcoded UI text in screens or components.
- **Catalog Integrity:** When modifying `app/src/main/assets/features_catalog.json`, ensure JSON structure and required fields remain valid.
- **Keep Screens Modular:** Prefer extracting self-contained Compose components rather than growing large screen or ViewModel files further.

---

## Testing

All pull requests must pass the unit test suite before merging:

```bash
./gradlew testDebugUnitTest
```

The project includes **20 unit test suites** in `app/src/test/` (including `LocalizationTest`, `CatalogIntegrityTest`, `NextDnsApiClientTest` with `MockWebServer`, parser tests, and `MainViewModelTest`) plus Compose UI tests in `app/src/androidTest/`.

- Add unit tests for new business logic, markdown/JSON parsers, and bug fixes.
- Run `LocalizationTest` and `CatalogIntegrityTest` whenever you touch `AppStrings.kt` or `features_catalog.json`.

---

## Pull Request & Commit Conventions

- **Commit messages:** Follow Conventional Commits, e.g.:
  - `feat: add ...`
  - `fix: resolve ...`
  - `ui: declutter ...`
  - `docs: update ...`
  - `refactor: extract ...`
  - `test: add ...`
- **Focused PRs:** Keep each pull request scoped to a single feature, fix, or refactor.
- **PR Checklist:**
  1. `./gradlew testDebugUnitTest` passes with zero failures.
  2. All user-facing strings are placed in `AppStrings.En` (if UI text changed).
  3. No API keys, tokens, keystores (`.jks`), or personal profile IDs are committed.
  4. Documentation (`README.md` or `docs/`) is updated if user-facing behavior or permissions changed.
