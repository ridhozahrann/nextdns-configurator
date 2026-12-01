# NextDNS Mobile Configurator (Material 3)

A lightweight native Android app built with **Kotlin + Jetpack Compose (Material Design 3)** to manage [NextDNS](https://nextdns.io) profile configurations via the NextDNS REST API (`https://api.nextdns.io`) with a clean, safe-by-default interface.

Download the latest release APK (~1.6 MB R8-minified, Android 8.0+ / API 26+) on the [GitHub Releases](https://github.com/ridhozahrann/nextdns-configurator/releases/latest) page.

---

## Key Features

- **Hardware-Backed API Key Security:** `X-Api-Key` is encrypted with **AES-256-GCM** via `AndroidKeyStore` and never written to logs.
- **Clear, Safe-by-Default UX:**
  - Every toggle includes plain-language descriptions, real-world internet connectivity impact notes, and risk badges (`Aman` / `Perlu Perhatian` / `Ketat`).
  - **Simple Mode (Default) vs. Advanced Mode:** Hide technical toggles for everyday users/family members, or unlock full granular controls in one tap.
  - **High-Impact Confirmation Dialogs:** Prompts before disabling core security protections or enabling broad category blocks.
  - **Optimistic UI + Debounce + Rollback + Undo:** Instant switch responsiveness, keyed debouncing (prevents HTTP 429), automatic rollback if a network request fails, and Snackbar **Undo** actions.
  - **Safe Preset Recovery:** One-tap balanced recovery preset if a profile feels overly restrictive.
- **3-Layer Future-Proofing Against API & Beta Changes:**
  1. *Defensive Deserialization* — safely ignores unknown JSON keys and tolerates Beta field type changes without crashing.
  2. *Hybrid Rendering* — pairs a curated static catalog with automatic detection of newly added API boolean keys, rendering interactive switches that send `PATCH` directly with the raw API key.
  3. *Bundled Catalog* — UI metadata is decoupled in [`app/src/main/assets/features_catalog.json`](app/src/main/assets/features_catalog.json).
- **Five Core Modules:**
  - **Protection:** Security, Privacy (Blocklists & Native Tracking Protection), and Parental Control (SafeSearch, YouTube Restricted Mode, Block Bypass, Content Categories, Services/Apps, Recreation Time).
  - **Guide (Yokoffing Presets & Checklist):** Built-in presets and interactive configuration checklist referenced from [`yokoffing/NextDNS-Config`](https://github.com/yokoffing/NextDNS-Config) (details below).
  - **Lists (Denylist & Allowlist):** Domain format validation, instant search, per-domain `active` toggle without deleting entries, and delete with Undo.
  - **Logs & Analytics:** Query summary stats, top blocked domains, status filters, domain search, cursor pagination, and quick Allowlist/Denylist actions from log entries.
  - **Settings:** One-tap copy & Android Private DNS shortcut (`<profile-id>.dns.nextdns.io`), log retention/location controls, Block Page, Performance tweaks, Web3 (`BETA`), Material You Dynamic Color (Android 12+), and encrypted API key management.

---

## Yokoffing Presets & Live Guide Sync

The **Guide** tab and its built-in configuration presets are created using **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** as the reference guide:

- **3 One-Tap Blocklist & Recommendation Tiers:** **Set & Forget**, **Recommended (PRO)**, and **Strict (PRO++)** (referencing HaGeZi / OISD tiers) with Undo support.
- **Live GitHub Sync + Offline Fallback:** Automatically checks `raw.githubusercontent.com/yokoffing/NextDNS-Config/main/README.md` using `ETag` (`If-None-Match`) caching every 24 hours, preserves valid local cache on errors, and falls back to the bundled [`app/src/main/assets/yokoffing_readme_fallback.md`](app/src/main/assets/yokoffing_readme_fallback.md) when offline.
- **Curated Packs & Per-Item Checklist:** Toggle individual Security, Privacy, Parental Control, and Settings recommendations with short explanations from the guide, apply the **24 High-Risk TLDs** pack, Native Tracking recommendations, and quick Denylist/Allowlist packs (including `nextdns.io`, `iCloud Private Relay`, and troubleshooting allowlists).

> **Architecture Note:** This app manages your NextDNS cloud profile via the NextDNS REST API. Device-level DNS routing on Android continues to use the OS **Private DNS** setting (`<profile-id>.dns.nextdns.io`).

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (Dynamic Color on Android 12+)
- **Networking & Serialization:** OkHttp + `kotlinx.serialization`
- **Security:** `AndroidKeyStore` (`AES/GCM/NoPadding`)
- **Build & Optimization:** Gradle + R8 Minification & Resource Shrinking (`minSdk 26`, `targetSdk 35`)

---

## Building Locally

```powershell
# Ensure JAVA_HOME points to JDK 17 or JDK 21
.\gradlew.bat testDebugUnitTest assembleRelease
```

On Linux/macOS:

```bash
./gradlew testDebugUnitTest assembleRelease
```

The minified release APK is output to `app/build/outputs/apk/release/app-release.apk`.  
*(For Play Store / production distribution, configure your own release signing keystore in `app/build.gradle.kts`.)*

---

## Credits & Acknowledgements

- **[@yokoffing](https://github.com/yokoffing)** & **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** — Huge thanks for maintaining the comprehensive NextDNS configuration guide, which serves as the direct reference for the built-in Guide presets, tier recommendations, TLD list, and domain packs in this app.
- **[NextDNS](https://nextdns.io)** — For providing the NextDNS service and REST API.
- **Blocklist Maintainers** — [HaGeZi](https://github.com/hagezi/dns-blocklists), [OISD](https://oisd.nl), [AdGuard DNS](https://github.com/AdguardTeam/AdguardDNS), [StevenBlack](https://github.com/StevenBlack/hosts), and EasyList / EasyPrivacy.

---

## License

Licensed under the [MIT License](LICENSE).
