<div align="center">

<img src="docs/logo.svg" alt="NextDNS Configurator Logo" width="96" height="96" />

# NextDNS Configurator

**A lightweight Android client for managing [NextDNS](https://nextdns.io) profiles.**

Choose your protection, see why a domain was blocked, and fix everyday DNS problems with confidence.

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
  <a href="https://github.com/ridhozahrann/nextdns-configurator/releases/latest"><b>Download APK</b></a> •
  <a href="#quick-start">Quick Start</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#key-features">Features</a> •
  <a href="#reference-guides">Reference Guides</a> •
  <a href="#troubleshooting">Troubleshooting</a> •
  <a href="https://ridhozahrann.github.io/nextdns-configurator/">Wiki</a>
</p>

</div>

---

## Why NextDNS Configurator?

Managing DNS protection should feel straightforward, especially when WhatsApp, banking, or another everyday app stops working.

- See whether your device is connected to NextDNS and whether your profile needs attention.
- Use a community preset or keep your own configuration with an easy side-by-side comparison.
- Find blocked domains, understand the reason, and allow specific domains when needed.
- Get a lightweight native app with no background VPN overhead. The [v1.16.0 release](https://github.com/ridhozahrann/nextdns-configurator/releases/tag/v1.16.0) APK is approximately **2.09 MB**.

> [!NOTE]
> The app manages your **NextDNS cloud profile** through the official [NextDNS REST API](https://docs.nextdns.io/api). Android's native **Private DNS (DoT)** handles device-level DNS encryption. The app provides your hostname and checks the live connection.

---

## Quick Start

1. Download the signed APK from [GitHub Releases](https://github.com/ridhozahrann/nextdns-configurator/releases/latest) and install it on Android 8.0 or later.
2. Open the app, copy your X-Api-Key from the **API** section of [my.nextdns.io/account](https://my.nextdns.io/account), and connect your account. Select the profile you want to manage.
3. In the onboarding wizard, choose **Yokoffing**, **Khanh**, or **Custom**. Custom keeps your existing profile settings. When using a reference guide, review the changes on Home before applying a preset.
4. Follow the wizard to copy your hostname and enable **Private DNS provider hostname** in Android settings.
5. Complete the live connection check. Home shows device Private DNS status and profile health separately, with a suggested action when attention is needed.

> [!TIP]
> The wizard can be reopened from Settings. If you use [Obtainium](https://obtainium.imranr.dev/), add this repository to track updates. Releases also include a companion `.apk.sha256` file for verifying APK integrity.

---

## Screenshots

Screenshots from an earlier version of the app.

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

### Home

- **Device DNS and profile health.** Verify the live connection, review security and list conflicts, and get practical fixes.
- **Protection presets and Custom.** Preview preset changes, compare your own settings with both guides, and adjust optional regional ad filters.
- **Troubleshooter.** Inspect recently blocked domains and find the related Logs or Allowlist rules.

### Logs & Analytics

- Search domains, filter by status, device, or blocking reason, and inspect **Why blocked?** before taking action.
- Allow an exact domain or a root domain, or manage the related existing Allowlist rule.
- Track query counts, quota, and detailed analytics with optional Live refresh. Logs and detailed analytics load when needed, and recent summaries are reused to reduce API requests.
- Clear profile logs with confirmation.

### Lists

- Add domains to **Allowlist** for exceptions or **Denylist** to block them, with warnings about important domains and conflicting rules.
- Pause or resume a rule without losing it. Search, filter, or sort rules to find what you need.
- Review individual domains inside curated app troubleshooting and domain packs.

### Settings

- Find profile controls, backups, and common preferences easily, with technical DNS controls under **Advanced**.
- Manage multiple accounts and profiles with Owner, Editor, and Viewer permissions.
- Compare two profiles, export JSON backups, review changes before importing, and restore rollback snapshots.
- Configure device names, biometric app lock, update checks, and Light, Dark, or System themes with Material You support. Layouts adapt to smaller screens and larger text.

For detailed feature guides, see the [project wiki](https://ridhozahrann.github.io/nextdns-configurator/#features).

---

## Reference Guides

Choose a protection approach during setup or change it later from Home.

| Protection | Scenarios / Tiers | Focus |
| :--- | :--- | :--- |
| **[Yokoffing](https://github.com/yokoffing/NextDNS-Config)** | Set & Forget · Balanced (PRO) · Strict (PRO++) | Tiered protection with optional stricter blocklists and security settings. |
| **[Khanh](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)** | Phone & Laptop · Home & PC · Office | Everyday protection focused on compatibility and straightforward settings. |
| **Custom** | Your own settings | Keep your configuration and use the two guides as optional references. |

With Custom selected, tap **Protection mode** on Home to open **Compare your setup**. See how your profile differs from each guide's everyday preset. The comparison is read-only, with a shortcut to Settings for editing.

### Protection comparison

The tables show the everyday preset targets used by the app, Yokoffing **Set & Forget** and Khanh **Phone & Laptop**. Custom keeps the settings of your active NextDNS profile, so each value depends on your own configuration.

**Legend** — 🟢 Enabled · 🟡 Disabled · — Unspecified by the guide · Your setting = current profile value. The colors describe toggle states.

#### Security

| Setting | Custom | Khanh (Phone & Laptop) | Yokoffing (Set & Forget) |
| :--- | :---: | :---: | :---: |
| Threat intelligence feeds | Your setting | 🟢 Enabled | 🟢 Enabled |
| AI-driven threat detection | Your setting | 🟡 Disabled | 🟡 Disabled |
| Google Safe Browsing | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block newly registered domains (NRD) | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block newly active domains | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block algorithmically generated domains (DGA) | Your setting | 🟢 Enabled | 🟢 Enabled |
| Block free hosting domains | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block dynamic DNS hostnames (DDNS) | Your setting | 🟢 Enabled | 🟢 Enabled |
| Block tunneling endpoints | Your setting | 🟡 Disabled | 🟢 Enabled |
| Block untrusted certificates | Your setting | 🟢 Enabled | 🟡 Disabled |
| Block residential hosting | Your setting | 🟡 Disabled | 🟡 Disabled |
| Disrupt DNS payload delivery | Your setting | 🟡 Disabled | 🟢 Enabled |
| Block data drop services | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block local network addresses (DNS rebinding) | Your setting | 🟡 Disabled | 🟢 Enabled |
| Block cryptocurrency mining | Your setting | 🟢 Enabled | 🟡 Disabled |
| Block decentralized web gateways | Your setting | 🟢 Enabled | 🟢 Enabled |
| Block high-risk TLDs | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block parked domains | Your setting | 🟢 Enabled | 🟢 Enabled |
| Block child sexual abuse material (CSAM) | Your setting | 🟢 Enabled | 🟢 Enabled |

#### Privacy & parental control

| Setting | Custom | Khanh (Phone & Laptop) | Yokoffing (Set & Forget) |
| :--- | :---: | :---: | :---: |
| HaGeZi Multi NORMAL blocklist | Your setting | 🟢 Enabled | 🟢 Enabled |
| OISD blocklist | Your setting | 🟢 Enabled | 🟢 Enabled |
| NextDNS default ads & trackers blocklist | Your setting | 🟡 Disabled | 🟡 Disabled |
| AdGuard DNS Filter | Your setting | 🟡 Disabled | — |
| Block rotating ad domains | Your setting | 🟢 Enabled | 🟢 Enabled |
| Block disguised third-party trackers | Your setting | 🟡 Disabled | 🟡 Disabled |
| Allow tracking links | Your setting | 🟢 Enabled | 🟢 Enabled |
| Native tracking brands | Your setting | None | — |
| SafeSearch | Your setting | 🟡 Disabled | — |
| YouTube Restricted Mode | Your setting | 🟡 Disabled | 🟡 Disabled |
| Block bypass methods | Your setting | 🟡 Disabled | 🟡 Disabled |
| Parental categories | Your setting | Gambling | — |
| Restricted websites, apps & games | Your setting | None | — |

Blocklist states describe the recommended bundle and explicitly omitted lists. Removal of existing extra lists depends on the optional cleanup settings.

Khanh's source guide also recommends ABPVN and hostsVN for Vietnam. The app uses regional filter suggestions for optional local coverage. Yokoffing's guide includes optional native tracking brands and troubleshooting domain packs.

#### Logs & other settings

| Setting | Custom | Khanh (Phone & Laptop) | Yokoffing (Set & Forget) |
| :--- | :---: | :---: | :---: |
| Query logging | Your setting | 🟢 Enabled | — |
| Log client IP addresses | Your setting | 🟢 Enabled | — |
| Log domains | Your setting | 🟢 Enabled | — |
| Log retention | Your setting | 1 week | — |
| Log storage location | Your setting | Switzerland | Switzerland |
| Block page | Your setting | 🟡 Disabled | 🟡 Disabled |
| Anonymized EDNS Client Subnet (ECS) | Your setting | 🟡 Disabled | 🟢 Enabled |
| Cache Boost | Your setting | 🟢 Enabled¹ | 🟢 Enabled |
| CNAME Flattening | Your setting | 🟡 Disabled | 🟡 Disabled |
| Bypass Age Verification | Your setting | 🟡 Disabled | 🟢 Enabled |
| Web3 | Your setting | 🟡 Disabled | 🟡 Disabled |

¹ The app enables Cache Boost for Khanh's Phone & Laptop preset. The original guide treats it as optional for those devices and recommends disabling it for TTL accuracy. Khanh's Home & PC and Office presets disable Cache Boost and enable DNS rebinding protection. Office also enables AI threat detection and targets pornography, gambling, dating, and piracy categories. Yokoffing's Balanced and Strict tiers enable NRD blocking and use HaGeZi Multi PRO and PRO++, respectively.

Guide settings can evolve through live sync, and the app applies supported NextDNS API toggles. For the current values of your own profile and any changes to the guides, use **Compare your setup** in the app.

Source references are [Yokoffing's guide](https://github.com/yokoffing/NextDNS-Config/blob/main/README.md), [Khanh's guide](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget/blob/main/README.md), the app's [bundled Yokoffing reference](app/src/main/assets/yokoffing_readme_fallback.md), [bundled Khanh reference](app/src/main/assets/khanh_readme_fallback.md), and [preset parsing logic](app/src/main/java/id/ridhozahrann/nextdns/data/guide/).

Before applying a community preset, review settings that could affect access to apps or websites. Existing Allowlist and Denylist entries are preserved by default. Optional cleanup, Undo, and recovery are available. Guides are cached for offline use.

---

## Troubleshooting

If an app or website stops loading:

1. Open Home and tap **Something not loading?** to start the Troubleshooter.
2. Check the recent blocked domains or search for the affected domain, then select **Open blocked Logs**.
3. Tap **Why blocked?** on a query to see the reason and available actions.
4. If the domain needs to be allowed, choose the exact domain first. If it already has an Allowlist rule, tap **View in Allowlist** to check whether that rule is active or paused.

The same domain can be searched directly in Logs whenever needed. For more guidance, see the [troubleshooting FAQ](https://ridhozahrann.github.io/nextdns-configurator/#faq).

---

## Security & Architecture

- **Privacy.** HTTPS-only connections, minimal Android permissions, and zero third-party analytics or telemetry SDKs. Device backup excludes stored credentials.
- **Encrypted credentials.** API keys are stored locally with AES-256-GCM through Android Keystore and sent only to `api.nextdns.io`.
- **Efficient networking.** On-demand Logs, recent analytics caching, debounced changes, and retries reduce unnecessary requests.
- **Reliable state.** Failed configuration loads preserve the last complete profile data, and Undo or Retry actions apply to their originating profile session.
- **API compatibility.** Defensive JSON parsing and dynamic boolean discovery support evolving NextDNS settings, with metadata in [`features_catalog.json`](app/src/main/assets/features_catalog.json).

Read more in the [security and privacy documentation](https://ridhozahrann.github.io/nextdns-configurator/#security).

### Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & Concurrency | Kotlin, Coroutines, `StateFlow` / `SharedFlow` |
| UI | Jetpack Compose, Material Design 3, Dynamic Color (Android 12+) |
| Networking & JSON | OkHttp 4, `kotlinx.serialization` |
| Security | `AndroidKeyStore` (`AES/GCM/NoPadding`) |
| Testing | JUnit 4, Coroutines Test, OkHttp `MockWebServer`, and Compose UI tests |
| Build & CI/CD | Gradle Kotlin DSL, R8 Minification & Resource Shrinking, GitHub Actions Auto-Release |

---

## Building & Release Signing

### Local Development Build

```bash
# JDK 21 (as used in CI) and Android SDK Platform 36
./gradlew testDebugUnitTest assembleDebug
```

For an R8-minified release build:

```bash
./gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

For Windows commands, project structure, and testing conventions, see the [Contributing Guide](CONTRIBUTING.md). For distribution packaging, see [F-Droid / IzzyOnDroid metadata](docs/fdroid-izzyondroid.md).

### Persistent Release Keystore Signing (In-Place Updates)

By default, local builds fall back to Android's debug keystore. To sign GitHub Actions releases with a **consistent certificate** so Android updates install cleanly over previous versions without uninstalling:

1. Generate a keystore once locally (keep the `.jks` file and passwords backed up safely; never commit it to Git):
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

## Contributing

Contributions are welcome — whether it's reporting a bug, suggesting a feature, improving English copy, updating [`features_catalog.json`](app/src/main/assets/features_catalog.json), or submitting a pull request.

Please read the [**Contributing Guide**](CONTRIBUTING.md) before opening an issue or pull request.

---

## Credits

- **[@yokoffing](https://github.com/yokoffing)** & **[yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config)**: Primary community guide for low-breakage NextDNS presets, TLD recommendations, and domain packs.
- **[@khanh0209q](https://github.com/khanh0209q)** & **[khanh0209q/NextDNS-Config-Set-And-Forget](https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget)**: Practical Mobile, Home, and Office preset guide focused on compatibility.
- **[NextDNS](https://nextdns.io)**: DNS service and official REST API.
- **Blocklist Maintainers**: [HaGeZi](https://github.com/hagezi/dns-blocklists), [OISD](https://oisd.nl), [AdGuard DNS](https://github.com/AdguardTeam/AdguardDNS), [StevenBlack](https://github.com/StevenBlack/hosts), and EasyList / EasyPrivacy.

---

## Disclaimer & License

This is an independent open-source project and is not affiliated with, endorsed by, or sponsored by NextDNS.

Licensed under the [MIT License](LICENSE).
