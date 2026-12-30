# Download & Install APK (Testers)

How to download, verify, install, and update **Manager for nac_unchained (Omelnyk55)** from **GitHub Releases**.

> **Important:** This app is an experimental utility for **PSA / Stellantis NAC Wave 4 (HW19 & HW21)** only. **Never run on NAC Wave 2.** Read [DISCLAIMER.md](DISCLAIMER.md) before connecting to a vehicle.

---

## 1. Download the Latest APK

<!-- DOWNLOAD_INFO:START -->
| Field | Latest Release (`2026-12-29`) |
| :--- | :--- |
| **Release Tag** | [**`v26.0-b26`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v26.0-b26) (Pre-release (Testers)) |
| **Direct APK Download** | [**`nac-unchained-manager-v26.0-b26-test.apk`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v26.0-b26/nac-unchained-manager-v26.0-b26-test.apk) (27M) |
| **SHA-256 File** | [**`nac-unchained-manager-v26.0-b26-test.apk.sha256`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v26.0-b26/nac-unchained-manager-v26.0-b26-test.apk.sha256) |
| **SHA-256 Hash** | `abc6dae728fa6b0063a6ff8c4861c02fce125d092e9bcbcb77428bf7748e03f0` |
| **Version / Build** | `v26.0` (`versionCode 26`) |
| **Package ID** | `com.aistudio.nacunchained.xkrpvm` |
| **Aligned `nac_unchained`** | [`Nac_Unchained_v2.1`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.1) |
| **Build / Tests** | test (debug-signed) · Unit tests: `failure` |
| **Source Commit** | [`2fa9b13`](https://github.com/oemsim/Manager_for_nac_unchained/commit/2fa9b131781dcf13aa33716b08252ace7fb2732c) |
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
  sha256sum nac-unchained-manager-v26.0-b26-test.apk
  ```
- **Windows (PowerShell):**
  ```powershell
  Get-FileHash .\nac-unchained-manager-v26.0-b26-test.apk -Algorithm SHA256
  ```

Expected SHA-256: `abc6dae728fa6b0063a6ff8c4861c02fce125d092e9bcbcb77428bf7748e03f0`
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
- [GUIDE.md](GUIDE.md) — Vehicle install, update, pre-install config & uninstall guide
- [HELP.md](HELP.md) — SSH troubleshooting & FAQ
- [DISCLAIMER.md](DISCLAIMER.md) — Warnings & zero-liability notice
