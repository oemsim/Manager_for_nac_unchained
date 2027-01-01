# Download & Install APK (Testers)

How to download, verify, install, and update **Manager for nac_unchained (Omelnyk55)** from **GitHub Releases**.

> **Important:** This app is an experimental utility for **PSA / Stellantis NAC Wave 4 (HW19 & HW21)** only. **Never run on NAC Wave 2.** Read [DISCLAIMER.md](DISCLAIMER.md) before connecting to a vehicle.

---

## 1. Download the Latest APK

> **Release Candidate (`v2.2-rc.1-b35`):** Live-tested on a **2024 Citroën C5 Aircross (NAC Wave 4)**. Pushing this update to `main` automatically builds the signed RC APK and refreshes the table below via GitHub Actions.

<!-- DOWNLOAD_INFO:START -->
| Field | Latest Release (`2027-01-01`) |
| :--- | :--- |
| **Release Tag** | [**`v2.2-beta.1-b34`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-beta.1-b34) (Beta (Active)) |
| **Direct APK Download** | [**`nac-unchained-manager-v2.2-beta.1-b34-release.apk`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v2.2-beta.1-b34/nac-unchained-manager-v2.2-beta.1-b34-release.apk) (20M) |
| **SHA-256 File** | [**`nac-unchained-manager-v2.2-beta.1-b34-release.apk.sha256`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v2.2-beta.1-b34/nac-unchained-manager-v2.2-beta.1-b34-release.apk.sha256) |
| **APK File SHA-256** | `9085f8622d6f350e7b20c5adc29fb97348eacf97ac0cbcf0425c7eebb0a45add` *(changes every build)* |
| **Signing Cert SHA-256** | `0B:C1:15:5A:C5:25:8B:94:3B:9C:E2:B1:12:9C:50:F3:5D:EF:83:DB:CA:54:87:AB:42:75:12:A7:AD:7C:A3:A2` *(stays identical across updates)* |
| **Version / Build** | `v2.2-beta.1-b34` (`versionCode 34`) |
| **Version Scheme** | upstream `v2.2` · channel `beta` · major `1` · build `34` · [VERSIONING.md](https://github.com/oemsim/Manager_for_nac_unchained/blob/main/VERSIONING.md) |
| **Package ID** | `com.aistudio.nacunchained.xkrpvm` |
| **Aligned `nac_unchained`** | [`Nac_Unchained_v2.2`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.2) |
| **Build / Tests** | release (signed) · Unit tests: `success` |
| **Source Commit** | [`c29005a`](https://github.com/oemsim/Manager_for_nac_unchained/commit/c29005a4c455583c6b08305b699470d8b67f43c9) |
| **All Releases** | [Browse all releases](https://github.com/oemsim/Manager_for_nac_unchained/releases) *(legacy `v1–v29` archived as Alpha / Pre-release)* |
<!-- DOWNLOAD_INFO:END -->

1. Click the **Direct APK Download** link above (or open the repository's **Releases** tab on GitHub).
2. Optionally download the matching `.sha256` checksum file to verify integrity.

> **No release listed yet?** Pushing a commit to `main` automatically creates one — or run **Actions → Build & Publish APK Release → Run workflow** anytime.

---

## 2. Verify the File Checksum (Recommended)

Compare the downloaded APK against the `.sha256` hash listed in the Release notes:

<!-- CHECKSUM_CMDS:START -->
- **Linux / macOS (file checksum):**
  ```bash
  sha256sum nac-unchained-manager-v2.2-beta.1-b34-release.apk
  ```
- **Windows PowerShell (file checksum):**
  ```powershell
  Get-FileHash .\nac-unchained-manager-v2.2-beta.1-b34-release.apk -Algorithm SHA256
  ```

Expected **APK File SHA-256** *(changes every build)*: `9085f8622d6f350e7b20c5adc29fb97348eacf97ac0cbcf0425c7eebb0a45add`

- **Verify Signing Certificate (optional, Android SDK `apksigner`):**
  ```bash
  apksigner verify --print-certs nac-unchained-manager-v2.2-beta.1-b34-release.apk
  ```
Expected **Signing Cert SHA-256** *(must match across updates)*: `0B:C1:15:5A:C5:25:8B:94:3B:9C:E2:B1:12:9C:50:F3:5D:EF:83:DB:CA:54:87:AB:42:75:12:A7:AD:7C:A3:A2`
<!-- CHECKSUM_CMDS:END -->

Only install if the hash matches character-for-character.

---

## 3. Install on Android (Android 7.0+ / API 24–37)

1. Tap the downloaded `.apk` file in your browser **Downloads** or **Files** app.
2. If Android asks, allow **"Install unknown apps"** for that browser or file manager.
3. Tap **Install** (if Google Play Protect warns about an unrecognized developer / sideloaded test build, tap **More details → Install anyway** only if you downloaded it directly from this repository's Releases page and verified the SHA-256).
4. Open **Manager for nac_unchained**.
5. Accept the **Disclaimer** on first launch and grant **Local Network** permission on **Android 17+** when connecting to your NAC (`192.168.4.x`).

---

## 4. Updating to a Newer Build

- **File SHA-256 vs. App Signature:** The **APK File SHA-256** changes on every new build because code and version numbers change. The **Signing Cert SHA-256** (published in every release table) is the actual app signature and stays identical across updates.
- GitHub Actions reuses the same keystore (`RELEASE_KEYSTORE_BASE64` secrets for release builds, or `debug.keystore.base64` for tester builds) and **refuses to generate a random keystore**, so newer builds install directly **over** older builds of the same channel without losing saved settings, history, or language preference.
- **Note:** If a build switches from a debug-signed `-test.apk` to a release-signed `-release.apk` (or Google Play build), or from an AI Studio direct export to a GitHub Release build, Android requires uninstalling the previous version first because the signing certificates differ.

---

## 5. Uninstalling the Manager App

- Uninstall **Manager for nac_unchained** like any normal Android app (**App Info → Uninstall**).
- Uninstalling the Android app does **not** alter or remove any `nac_unchained` modules already installed on your vehicle's NAC unit. To pause or uninstall head-unit modules, follow [GUIDE.md](GUIDE.md#3-pausing-vs-uninstalling).

---

## Related Docs

- [README.md](README.md) — Overview, features & module table
- [VERSIONING.md](VERSIONING.md) — Unified `<upstream>-<channel>.<major>-b<build>` versioning (current: `v2.2-rc.1-b35`) & archived legacy releases (`v1–v29`)
- [CHANGELOG.md](CHANGELOG.md) — Release history & live-test notes
- [GUIDE.md](GUIDE.md) — Vehicle install, update, pre-install config & uninstall guide
- [HELP.md](HELP.md) — SSH troubleshooting & FAQ
- [DISCLAIMER.md](DISCLAIMER.md) — Warnings & zero-liability notice
