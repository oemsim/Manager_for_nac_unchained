# Download & Install APK (Testers)

How to download, verify, install, and update **Manager for nac_unchained (Omelnyk55)** from **GitHub Releases**.

> **Important:** This app is an experimental utility for **PSA / Stellantis NAC Wave 4 (HW19 & HW21)** only. **Never run on NAC Wave 2.** Read [DISCLAIMER.md](DISCLAIMER.md) before connecting to a vehicle.

---

## 1. Download the Latest APK

<!-- DOWNLOAD_INFO:START -->
| Field | Latest Release (`2026-12-29`) |
| :--- | :--- |
| **Release Tag** | [**`v24.0-b24`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v24.0-b24) (Pre-release (Testers)) |
| **Direct APK Download** | [**`nac-unchained-manager-v24.0-b24-test.apk`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v24.0-b24/nac-unchained-manager-v24.0-b24-test.apk) (27M) |
| **SHA-256 File** | [**`nac-unchained-manager-v24.0-b24-test.apk.sha256`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v24.0-b24/nac-unchained-manager-v24.0-b24-test.apk.sha256) |
| **SHA-256 Hash** | `ac801e2a6f80afd0995f6b545a4ad2223984d9652d9b30eb5a29a6c2d8d89f0e` |
| **Version / Build** | `v24.0` (`versionCode 24`) |
| **Package ID** | `com.aistudio.nacunchained.xkrpvm` |
| **Aligned `nac_unchained`** | [`Nac_Unchained_v2.1`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.1) |
| **Build / Tests** | test (debug-signed) · Unit tests: `success` |
| **Source Commit** | [`2c39c2c`](https://github.com/oemsim/Manager_for_nac_unchained/commit/2c39c2ceb4acf455612cf93771b2676308aac93d) |
| **All Releases** | [Browse all releases](https://github.com/oemsim/Manager_for_nac_unchained/releases) |
<!-- DOWNLOAD_INFO:END -->

1. Click the **Direct APK Download** link above (or open the repository's **Releases** tab on GitHub).
2. Optionally download the matching `.sha256` checksum file to verify integrity.

> **No release listed yet?** Pushing a commit to `main` automatically creates one — or run **Actions → Build & Publish APK Release → Run workflow** anytime.

---

## 2. Verify the File Checksum (Recommended)

Compare the downloaded APK against the `.sha256` hash listed in the Release notes:

<!-- CHECKSUM_CMDS:START -->
- **Linux / macOS:**
  ```bash
  sha256sum nac-unchained-manager-v24.0-b24-test.apk
  ```
- **Windows (PowerShell):**
  ```powershell
  Get-FileHash .\nac-unchained-manager-v24.0-b24-test.apk -Algorithm SHA256
  ```

Expected SHA-256: `ac801e2a6f80afd0995f6b545a4ad2223984d9652d9b30eb5a29a6c2d8d89f0e`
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

## 4. Updating to a Newer Test Build

- Tester APKs built via GitHub Actions reuse the same consistent project keystore (`debug.keystore.base64`), so newer builds install directly **over** older tester builds without losing your saved settings, history, or language preference.
- **Note:** If a build switches from a debug-signed `-test.apk` to a release-signed `-release.apk` (or Google Play build), Android requires uninstalling the previous version first because the signing certificates differ.

---

## 5. Uninstalling the Manager App

- Uninstall **Manager for nac_unchained** like any normal Android app (**App Info → Uninstall**).
- Uninstalling the Android app does **not** alter or remove any `nac_unchained` modules already installed on your vehicle's NAC unit. To pause or uninstall head-unit modules, follow [GUIDE.md](GUIDE.md#3-pausing-vs-uninstalling).

---

## Related Docs

- [README.md](README.md) — Overview, features & module table
- [GUIDE.md](GUIDE.md) — Vehicle install, update, pre-install config & uninstall guide
- [HELP.md](HELP.md) — SSH troubleshooting & FAQ
- [DISCLAIMER.md](DISCLAIMER.md) — Warnings & zero-liability notice
