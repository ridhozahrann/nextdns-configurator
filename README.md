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
  - **Community Presets & Checklist (Home):** Built-in presets and interactive configuration checklist with selectable GitHub reference guides from [`yokoffing/NextDNS-Config`](https://github.com/yokoffing/NextDNS-Config) and [`khanh0209q/NextDNS-Config-Set-And-Forget`](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget) (details below).
  - **Lists (Denylist & Allowlist):** Domain format validation, instant search, per-domain `active` toggle without deleting entries, and delete with Undo.
  - **Logs & Analytics:** Query summary stats, top blocked domains, status filters, domain search, cursor pagination, and quick Allowlist/Denylist actions from log entries.
  - **Settings:** One-tap copy & Android Private DNS shortcut (`<profile-id>.dns.nextdns.io`), log retention/location controls, Block Page, Performance tweaks, Web3 (`BETA`), Material You Dynamic Color (Android 12+), and encrypted API key management.

---

## Community Presets & Live Guide Sync

The **Home** screen lets you choose between two community-maintained GitHub reference guides and apply them directly to your profile:

1. **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** — **Set & Forget**, **Balanced (PRO)**, and **Strict (PRO++)** tiers, 24 optional High-Risk TLDs, Native Tracking brands, and curated Denylist/Allowlist packs.
2. **[khanh0209q/NextDNS-Config-Set-And-Forget](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)** — **Phone & Laptop**, **Home & PC**, and **Office** zero-breakage presets tailored around `HaGeZi Multi NORMAL + OISD` and split profile guidance (`AI-Driven Threat Detection` and `Local Network Addresses`).

- **Live GitHub Sync + Offline Fallback:** Automatically fetches each selected repo's `README.md` with `ETag` (`If-None-Match`) caching every 24 hours, preserves valid local cache on errors, and falls back offline to bundled snapshots ([`yokoffing_readme_fallback.md`](app/src/main/assets/yokoffing_readme_fallback.md) and [`khanh_readme_fallback.md`](app/src/main/assets/khanh_readme_fallback.md)).
- **Curated Packs & Per-Item Checklist:** Inspect individual Security, Privacy, Parental Control, and Settings matches against the selected guide before applying changes.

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

- **[@yokoffing](https://github.com/yokoffing)** & **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** — Huge thanks for maintaining the comprehensive NextDNS configuration guide used as a primary preset reference, tier baseline, TLD list, and domain pack source in this app.
- **[@khanh0209q](https://github.com/khanh0209q)** & **[khanh0209q/NextDNS-Config-Set-And-Forget](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)** — Thanks for the pragmatic zero-breakage Home, Mobile, and Office NextDNS presets included as a selectable reference guide in the app.
- **[NextDNS](https://nextdns.io)** — For providing the NextDNS service and REST API.
- **Blocklist Maintainers** — [HaGeZi](https://github.com/hagezi/dns-blocklists), [OISD](https://oisd.nl), [AdGuard DNS](https://github.com/AdguardTeam/AdguardDNS), [StevenBlack](https://github.com/StevenBlack/hosts), and EasyList / EasyPrivacy.

---

## License

Licensed under the [MIT License](LICENSE).
