<div align="center">

<img src="docs/logo.svg" alt="NextDNS Configurator Logo" width="96" height="96" />

# NextDNS Configurator

**A calm, safe-by-default native Android client for managing [NextDNS](https://nextdns.io) profiles.**

Built with **Kotlin**, **Jetpack Compose**, and **Material Design 3** — designed to make DNS security, privacy, and troubleshooting effortless without overthinking.

<p>
  <a href="https://ridhozahrann.github.io/nextdns-configurator/">
    <img src="https://img.shields.io/badge/Wiki_%26_Docs-Live_Site-0061A4?style=for-the-badge&logo=readthedocs&logoColor=white" alt="Wiki & Docs" />
  </a>
  <a href="https://github.com/ridhozahrann/nextdns-configurator/releases/latest">
    <img src="https://img.shields.io/github/v/release/ridhozahrann/nextdns-configurator?style=for-the-badge&logo=android&color=2E7D32" alt="Latest Release" />
  </a>
  <a href="https://github.com/ridhozahrann/nextdns-configurator/actions/workflows/release.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/ridhozahrann/nextdns-configurator/release.yml?branch=main&style=for-the-badge&logo=githubactions&label=CI%20%26%20Tests" alt="CI Status" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin & Compose M3" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/ridhozahrann/nextdns-configurator?style=for-the-badge&color=1565C0" alt="MIT License" />
  </a>
</p>

<p>
  <a href="https://ridhozahrann.github.io/nextdns-configurator/">Wiki Website</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#key-features">Features</a> •
  <a href="#reference-guides">Reference Guides</a> •
  <a href="#quick-start">Quick Start</a> •
  <a href="#security--architecture">Security & Architecture</a> •
  <a href="#building--release-signing">Building & Signing</a> •
  <a href="#credits">Credits</a>
</p>

</div>

---

## Why NextDNS Configurator?

Managing NextDNS on mobile often means juggling dense web dashboards, wondering whether a toggle will break WhatsApp or banking apps, and guessing whether your phone is actually using the profile you just edited.

**NextDNS Configurator** solves this by pairing the official [NextDNS REST API](https://docs.nextdns.io/api) (`https://api.nextdns.io`) with live device verification (`https://test.nextdns.io`), real-time domain safety guardrails, and live-synced community presets — all inside a lightweight **~2 MB** R8-minified native Android app with **zero background VPN overhead**.

> [!NOTE]
> This app configures your **NextDNS cloud profile** via the NextDNS REST API. Device-level DNS encryption on Android continues to use native OS **Private DNS (DoT)** (`<profile-id>.dns.nextdns.io`), which you can copy and verify in one tap inside the app.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/01-home.jpg" alt="Home & Reference Guides" width="175" /><br />
      <sub><b>Home &amp; Presets</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/02-logs.jpg" alt="DNS Logs & Analytics" width="175" /><br />
      <sub><b>Logs &amp; Analytics</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/03-troubleshooter.jpg" alt="Instant Troubleshooter" width="175" /><br />
      <sub><b>Troubleshooter</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/05-lists.jpg" alt="Denylist & Allowlist" width="175" /><br />
      <sub><b>Lists &amp; Packs</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/04-settings-backup.jpg" alt="Controls & JSON Backup" width="175" /><br />
      <sub><b>Controls &amp; Backup</b></sub>
    </td>
  </tr>
</table>

---

## Key Features

### 1. Home — Calm Protection & Instant Health Check
- **Live DNS Connection Check (`test.nextdns.io`):** Verifies profile fingerprint matching via `test.nextdns.io`, distinguishes 3 Android Private DNS modes (including reversed DoT hostnames), and provides one-tap **Copy Private DNS Hostname** and **Open Android Network Settings**.
- **Profile Health Audit (`0–100`):** Audits core security, daily-app safety (WhatsApp, push notifications, banking), blocklist overlap, performance/quota efficiency, and Denylist/Allowlist conflicts — complete with **1-tap Fix** buttons.
- **Selectable Community Presets:** Switch between curated GitHub guides with a compact preset switcher and expandable guide notes, apply resiliently per step with partial-failure retry and optional Allowlist/Denylist cleanup, or revert anytime via **Undo** or **Reset to Set & Forget**.
- **Privacy-First Regional Ad Filters (20 Regions):** Suggests optional regional blocklists using local device locale/timezone or manual selection — zero GPS or IP tracking.
- **Instant Troubleshooter:** When an app or link fails to load, inspect recently blocked domains and allow them in one tap, or apply curated app troubleshooting packs.

### 2. Logs & Analytics — Visibility & Quota Tracking
- **Query Summary & Free-Tier 300K Quota Meter:** Track total, blocked, and allowed queries alongside your monthly free-tier quota usage.
- **Detailed Analytics (Lazy-Loaded):** Query activity timeline (`1h`, `24h`, `7d`, `30d`), encrypted DNS & DNSSEC percentages, DNS protocol breakdown, top blocking reasons, active devices, and GAFAM traffic share.
- **Powerful Log Filtering & Live Mode:** Toggle **Live** auto-refresh mode, spot when query logging is disabled via the status banner, filter by status (`All`, `Blocked`, `Allowed`, `Error`, `Rewritten`, `Relayed`), search domains, filter by **Device** or **Blocking Reason**, inspect top blocked domains per reason, and allow/block straight from any row.
- **Log Management:** Clear profile logs safely with confirmation and region-change warnings.

### 3. Lists — Anti-Overthinking Denylist & Allowlist
- **Real-Time Domain Safety Guardrails:** Warns *before* you block essential daily domains (WhatsApp, Google, banking, `nextdns.io`), warns about ad trade-offs before allowing shared ad-network domains (e.g., `pubads.g.doubleclick.net`), and flags Denylist/Allowlist conflicts.
- **Non-Destructive Pause & Conflict Badges:** Turning a switch off pauses a domain safely without deleting it; Denylist entries overridden by Allowlist display a clear `Also in Allowlist` badge.
- **Expandable Curated Packs:** Expand any Allowlist or Denylist pack to inspect every domain inside, toggle individual domains, and read plain-language trade-off explanations before enabling.

### 4. Settings & Multi-Profile Management
- **Full Profile Lifecycle & Shared Roles:** Switch, create, rename, delete, or leave shared profiles, with automatic **Owner / Editor / Viewer (read-only)** role enforcement.
- **Private DNS Device Naming:** Generate clean DoT (`<Device>--<id>.dns.nextdns.io`) and DoH URLs so your phone appears by name in Logs & Analytics.
- **Manual Profile Controls:** Full granular access to Security, Privacy (Blocklists with coverage & sample domains + Native Tracking), Parental Control (Categories, Services, Recreation Time), and Settings (Log Retention, Storage Region, Block Page, ECS, Cache Boost, CNAME Flattening, CSAM, BAV, Web3).
- **JSON Backup, Live Diff Preview & Rollback Snapshots:** Export your full profile configuration to a `.json` file, import via file picker or direct **Paste JSON** with live diff preview before restoring, and roll back via automatic snapshots created prior to restores.
- **In-App Update Checker:** Checks [GitHub Releases](https://github.com/ridhozahrann/nextdns-configurator/releases) directly from Settings with companion `.apk.sha256` verification.
- **Bilingual & Material You:** Seamless **English** and **Bahasa Indonesia** localization, Light/Dark/System themes, Dynamic Color (Android 12+), and Material You monochrome themed launcher icon (Android 13+).

---

## Reference Guides

Choose between two community-maintained GitHub reference guides directly on the **Home** screen:

| Guide | Scenarios / Tiers | Focus |
| :--- | :--- | :--- |
| **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** | **Set & Forget** · **Balanced (PRO)** · **Strict (PRO++)** | Comprehensive low-breakage standard with tiered HaGeZi/OISD plans, 24 optional High-Risk TLDs, Native Tracking brands, and troubleshooting allowlist packs. |
| **[khanh0209q/NextDNS-Config-Set-And-Forget](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)** | **Phone & Laptop** · **Home & PC** · **Office** | Zero-breakage daily-driver setup built on `HaGeZi Multi NORMAL + OISD`, split `AI Threat` & `Local Network` rules, 1-week log retention, split Parental categories, and minimal `nextdns.io`-only Allowlist. |

- **Live GitHub Sync with `ETag` Caching:** Fetches each repo's `README.md` via `If-None-Match` every 24 hours, keeping local cache valid on network errors and falling back offline to bundled snapshots ([`yokoffing_readme_fallback.md`](app/src/main/assets/yokoffing_readme_fallback.md) and [`khanh_readme_fallback.md`](app/src/main/assets/khanh_readme_fallback.md)).
- **Safe Non-Destructive Apply + Optional Cleanup:** Applying a guide preserves your existing Allowlist/Denylist by default, or optionally cleans extra entries to match the guide 100% — with full **Undo** support.

---

## Quick Start

1. **Download & Install:** Grab the latest APK from [GitHub Releases](https://github.com/ridhozahrann/nextdns-configurator/releases/latest) (Android 8.0+ / API 26+).
2. **Connect Account:** Tap **Open my.nextdns.io/account** on the login screen, copy your `X-Api-Key` from the **API** section, and paste it into the app.
3. **Apply & Verify:** Pick a reference guide & protection level on **Home**, tap **Health check** to verify `test.nextdns.io`, and paste your Private DNS hostname into Android's **Network & Internet → Private DNS** if not already configured.

> [!TIP]
> **Obtainium & Checksum Verification:** You can track and install updates automatically with [Obtainium](https://obtainium.imranr.dev/) by adding `https://github.com/ridhozahrann/nextdns-configurator`. Every release includes a companion `.apk.sha256` file for verifying APK integrity.

---

## Security & Architecture

- **Minimal Permissions & Network Footprint:** Requests only `INTERNET` and `ACCESS_NETWORK_STATE`, enforces `android:allowBackup="false"`, `android:dataExtractionRules` (excluding the Keystore vault from Android 12+ device transfers), and `android:usesCleartextTraffic="false"` (HTTPS-only), communicating exclusively with `api.nextdns.io`, `test.nextdns.io`, `raw.githubusercontent.com`, and `api.github.com` / `github.com` (for optional in-app GitHub Release update & SHA-256 verification) — zero third-party analytics or telemetry SDKs.
- **Hardware-Backed Key Storage:** Your `X-Api-Key` is encrypted at rest using **AES-256-GCM** backed by `AndroidKeyStore`, stored locally only, never logged, and never transmitted to any host other than `api.nextdns.io`.
- **Resilient Networking:** Keyed debouncing prevents HTTP `429` bursts; transient rate limits retry cleanly with `Retry-After`; optimistic UI switches roll back automatically on failure and expose Snackbar **Undo** actions.
- **3-Layer API Future-Proofing:**
  1. *Defensive JSON Parsing* — safely ignores unknown fields and tolerates NextDNS Beta schema changes.
  2. *Dynamic Boolean Discovery* — newly added NextDNS API boolean toggles are detected and rendered automatically without requiring an app update.
  3. *Decoupled Metadata Catalog* — descriptions, risk badges, and blocklist details live in [`app/src/main/assets/features_catalog.json`](app/src/main/assets/features_catalog.json).

### Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & Concurrency | Kotlin, Coroutines, `StateFlow` / `SharedFlow` |
| UI | Jetpack Compose, Material Design 3, Dynamic Color (Android 12+) |
| Networking & JSON | OkHttp 4, `kotlinx.serialization` |
| Security | `AndroidKeyStore` (`AES/GCM/NoPadding`) |
| Testing | JUnit 4, Coroutines Test, OkHttp `MockWebServer` (107 unit tests) |
| Build & CI/CD | Gradle Kotlin DSL, R8 Minification & Resource Shrinking, GitHub Actions Auto-Release |

---

## Building & Release Signing

### Local Development Build

```bash
# Requires JDK 17 or JDK 21 and Android SDK (compileSdk 35)
bash gradlew testDebugUnitTest assembleDebug
```

For an R8-minified release build:

```bash
bash gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

### Persistent Release Keystore Signing (In-Place Updates)

By default, local builds fall back to Android's debug keystore. To sign GitHub Actions releases with a **consistent certificate** so Android updates install cleanly over previous versions without uninstalling:

1. Generate a keystore once locally (keep the `.jks` file and passwords backed up safely — never commit it to Git):
   ```bash
   keytool -genkeypair -v \
     -keystore nextdns-release.jks \
     -storetype PKCS12 \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -alias nextdns-release
   ```
2. Base64-encode the keystore:
   ```bash
   # Linux / Git Bash
   base64 -w 0 nextdns-release.jks
   ```
3. Add four repository secrets in **GitHub → Settings → Secrets and variables → Actions**:
   - `RELEASE_KEYSTORE_BASE64`
   - `RELEASE_KEYSTORE_PASSWORD`
   - `RELEASE_KEY_ALIAS`
   - `RELEASE_KEY_PASSWORD`
4. Every subsequent release built by [`.github/workflows/release.yml`](.github/workflows/release.yml) (or triggered via **Actions → Run workflow**) will be signed with your persistent release certificate.

---

## Credits

- **[@yokoffing](https://github.com/yokoffing)** & **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)** — Primary community guide for low-breakage NextDNS presets, TLD recommendations, and domain packs.
- **[@khanh0209q](https://github.com/khanh0209q)** & **[khanh0209q/NextDNS-Config-Set-And-Forget](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)** — Pragmatic zero-breakage Mobile, Home, and Office preset guide.
- **[NextDNS](https://nextdns.io)** — DNS service and official REST API.
- **Blocklist Maintainers** — [HaGeZi](https://github.com/hagezi/dns-blocklists), [OISD](https://oisd.nl), [AdGuard DNS](https://github.com/AdguardTeam/AdguardDNS), [StevenBlack](https://github.com/StevenBlack/hosts), and EasyList / EasyPrivacy.

---

## Disclaimer & License

This is an independent open-source project and is not affiliated with, endorsed by, or sponsored by NextDNS.

Licensed under the [MIT License](LICENSE).
