# F-Droid, IzzyOnDroid & Obtainium Distribution Guide

Repository checklist already configured:
- MIT License (`LICENSE`)
- Clean Gradle build with `dependenciesInfo { includeInApk = false; includeInBundle = false }` (omits Google Play proprietary signing block)
- Pure FOSS dependencies (`androidx.*`, `kotlinx.*`, `okhttp3`, Material Icons Extended)
- Reproducible Fastlane metadata in `fastlane/metadata/android/` including 512x512 `icon.png`, screenshots, and localized `changelogs/`
- Reference `fdroiddata` recipe in `fdroid/id.ridhozahrann.nextdns.yml`

---

## Option 1: IzzyOnDroid (Fastest — Tracks Official Signed GitHub Releases)

IzzyOnDroid mirrors your signed `.apk` releases directly from GitHub Releases and reads your `fastlane/` metadata automatically.

1. Make sure a tagged GitHub Release includes the signed `.apk` (and commit the Fastlane `icon.png` + `dependenciesInfo` changes).
2. Open a new issue in the IzzyOnDroid Inclusion Repo (`https://gitlab.com/izzyondroid/repo/-/issues/new`) using a description like:

```markdown
- App Name: NextDNS Configurator
- Package ID: id.ridhozahrann.nextdns
- Source Repo: https://github.com/ridhozahrann/nextdns-configurator
- License: MIT
- Releases URL: https://github.com/ridhozahrann/nextdns-configurator/releases
- Fastlane metadata: Yes (`fastlane/metadata/android/en-US` and `id`)
- Google dependenciesInfo block excluded: Yes
- Reproducible / APK verification: Signed release APK uploaded by GitHub Actions on tag push (`vX.Y.Z`) with `.apk.sha256` checksum.
```

---

## Option 2: Official F-Droid (`fdroiddata` Built from Source)

F-Droid builds APKs independently from your git tag and signs with F-Droid's release key (or reproducible signing if configured).

1. Fork `https://gitlab.com/fdroid/fdroiddata`.
2. Copy [`fdroid/id.ridhozahrann.nextdns.yml`](../fdroid/id.ridhozahrann.nextdns.yml) into `metadata/id.ridhozahrann.nextdns.yml` (update `versionName`, `versionCode`, and `commit` to match your latest tagged release).
3. Test locally with `fdroid build id.ridhozahrann.nextdns` (or `fdroid lint id.ridhozahrann.nextdns`).
4. Push a branch and open a Merge Request against `fdroid/fdroiddata`.

---

## Option 3: Obtainium (Immediate Direct Updates via GitHub Releases)

Users on Android can already track signed APK updates directly with Obtainium:
- App Source URL: `https://github.com/ridhozahrann/nextdns-configurator`
- Fallback version extraction: matches GitHub Release tags (`vX.Y.Z`) and `.apk` assets automatically.
