# Manager for nac_unchained (Omelnyk55)

<!-- RELEASE_BADGES:START -->
[![Aligned Release](https://img.shields.io/badge/nac__unchained-v2.2-blue)](https://github.com/Omelnyk55/nac_unchained/releases)
[![Latest APK](https://img.shields.io/badge/APK-v2.2--beta.1--b33-orange)](https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-beta.1-b33)
<!-- RELEASE_BADGES:END -->
[![Target Hardware](https://img.shields.io/badge/Hardware-NAC%20Wave%204%20(HW19%20%2F%20HW21)-success)](#compatibility)
[![Languages](https://img.shields.io/badge/UI-EN%20%7C%20TR%20%7C%20FR%20%7C%20RU-informational)](#features)
[![Upstream License](https://img.shields.io/badge/Upstream%20License-PolyForm%20Noncommercial%201.0.0-orange)](https://github.com/Omelnyk55/nac_unchained/blob/main/LICENSE)

An experimental Android utility for deploying, configuring, updating, pausing, and uninstalling [**Omelnyk55/nac_unchained**](https://github.com/Omelnyk55/nac_unchained) (`Nac_Unchained_v2.2`) on rooted **PSA / Stellantis NAC Wave 4 (HW19 & HW21)** head units directly from an Android phone over SSH.

> **Important:** This app is an independent, experimental runner that executes the official `nac_unchained` scripts **verbatim** (`install-all.sh`, `uninstall-all.sh`, `check-clean.sh`). Read the [Disclaimer](DISCLAIMER.md) before connecting to a vehicle. **Never run on NAC Wave 2.**

---

## Documentation

| Document | Contents |
| :--- | :--- |
| **[Download_APK.md](Download_APK.md)** | Download, SHA-256 verify, install, and update tester APKs from GitHub Releases |
| **[VERSIONING.md](VERSIONING.md)** | Unified `<upstream>-<channel>.<major>-b<build>` version scheme (`version.properties`) & legacy archive policy |
| **[CHANGELOG.md](CHANGELOG.md)** | Release history, new features, UI changes, and archived legacy milestones |
| **[GUIDE.md](GUIDE.md)** | Step-by-step install, update, pre-install config, pause/uninstall, and USB/ZIP manual export |
| **[HELP.md](HELP.md)** | SSH/network troubleshooting, Android 17+ Local Network permission, interactive prompts, and FAQ |
| **[CREDITS.md](CREDITS.md)** | Upstream authors, community contributors, license summary, and Android open-source libraries |
| **[DISCLAIMER.md](DISCLAIMER.md)** | Zero-liability notice, Wave 4-only warning, and noncommercial terms |

---

## Screenshots

| Home & Compatibility | Modules Catalog | Pre-Install Settings | Help & Troubleshooting |
| :---: | :---: | :---: | :---: |
| ![Home overview](docs/screenshots/home_overview.jpg) | ![Modules catalog](docs/screenshots/modules_catalog.jpg) | ![Pre-install config](docs/screenshots/unit_preinstall_config.jpg) | ![Help and guide](docs/screenshots/help_guide.jpg) |

*Illustrative UI previews — exact appearance may vary slightly by screen size, theme, and selected language (EN / TR / FR / RU).*

---

## Compatibility

- **Supported Head Units:** PSA / Stellantis **NAC Wave 4 (HW19 & HW21)** only
- **Blocked:** **NAC Wave 2** (installation is blocked in-app when detected or warned)
- **Tested Firmwares (per `nac_unchained` v2.2):**
  - `44.07.33.32`
  - `44.06.44.22`
  - `44.07.05.22`
  - `44.02.16.52`
- **Root / SSH Access:** Requires root SSH access on the head unit (e.g., via [`ludwig-v/open-my-nac`](https://github.com/ludwig-v/open-my-nac) on ESP32-S3).
- **Android Minimum:** Android 7.0 (`minSdk 24`), tested through Android 17 (`targetSdk 37`).
<!-- APP_PACKAGE:START -->
- **App Package:** `com.aistudio.nacunchained.xkrpvm` (version `v2.2-beta.1-b33`, build `33`, aligned with `Nac_Unchained_v2.2`, updated `2027-01-01`).
<!-- APP_PACKAGE:END -->

---

## Modules (`Nac_Unchained_v2.2`, 01–10)

| # | Folder | Summary | `check-clean.sh` |
| :-: | :--- | :--- | :-: |
| 01 | `01_AA_AutoStart` | Automatically launches Android Auto when connected via USB, similar to CarPlay | Yes |
| 02 | `02_Wireless_AA_CarPlay` | Wireless Android Auto and Apple CarPlay via built-in Wi-Fi *(wireless CarPlay track info & album cover via `CP_TRACK`/`CP_TRACK_COVER`, Wi-Fi crash watcher fix — issue 97)* | Yes |
| 03 | `03_True_Fullscreen` | Expands AA/CarPlay to true 1920×720 fullscreen *(low-res/offset options & stock fallback)* | Yes |
| 04 | `04_Cluster_Nav_From_Phone` | Legacy cluster mirroring *(deprecated in favor of `06_AA_Proxy_Cluster_Map`)* | Yes |
| 05 | `05_Speed_And_Touch` | Doubles framerate (AA 60 FPS), improves touch response, drag CarPlay map with a finger | Yes |
| 06 | `06_AA_Proxy_Cluster_Map` | Streams Google Maps, Waze & Apple Maps to the digital cluster *(wireless CarPlay maneuvers with `02`, `feature-apply.sh --status`, 6 car presets, dynamic sizing, `payload/config`)* | Yes |
| 07 | `07_Debloating` | Disables 5 unnecessary engineering/diagnostic services to reduce CPU load | Yes |
| 08 | `08_Rear_Camera_Tweaks` | IVI-style camera screen (left view buttons, full-height feed, larger car/sensor panel), sharpening, 25 FPS, and VP2 dual-camera (front & rear) auto-detection *(`MENU`, `VIEW`, `CONTRAST`, `TWO_CAMERAS`)* | Yes |
| 09 | `09_Themes_Menus` | Peugeot only (VP1): replaces themes 3 & 5, adds DS themes 7 SAPPHIRE & 8 CASHMERE, fixes color sync | Yes |
| 10 | `10_Misc_Stuff` | Individual switches *(`NAVI_KEY=2/1/0`, `CAR_KEY` 2 s hold toggles camera on dual-camera cars, `COVER_NO_LEAK` RAM leak fix, wired & wireless CarPlay track info & album art)* | Yes |

---

## Features

- **Pinned Verified Baseline (`Nac_Unchained_v2.2`):** Never auto-updates installer scripts or module definitions. Checks GitHub for newer releases/commits and notifies you only.
- **Double Integrity Verification:**
  1. **Local:** Verifies archive structure (`_framework`, `install-all.sh`, `uninstall-all.sh`, `README.md`, `LICENSE`, `01`–`10`), file sizes, MD5, and SHA-256.
  2. **Remote (on NAC):** Transfers a single verified `.tar` archive (with automatic per-file SFTP fallback), verifies file sizes and MD5 inside `/var/temp/NAC_UNCHAINED`, and only then applies config overrides and executes `install-all.sh`.
- **Selected-Module Pre-Install Settings:**
  - Automatically hides configurations for modules you have not selected (including the **Module 06 Vehicle / Cluster Preset** section when Module 06 is excluded).
  - Displays each option's **default value**, a **hint** (parsed from single- or multi-line `#` / `;` comments and inline comments, with verified fallback descriptions for Module `06`, `08`, and `10` keys), and a **Modified** badge whenever a value differs from default.
  - Supports `v2.2` switches including Module `02` (`CP_TRACK`, `CP_TRACK_COVER`, `WIFI_BUS`, `BT_OFF`), Module `06` (`CARPLAY_TURNS`, `CARPLAY_PICTURE`, `CROP_...`, `SIZE_...`), Module `08` (`MENU`, `VIEW`, `CONTRAST`, `TWO_CAMERAS`), and Module `10` (`NAVI_KEY`, `CAR_KEY`, `COVER_NO_LEAK`, `CARPLAY_TEXT`, `CARPLAY_COVER`, `COVER_FRESH`).
  - Preserves comments, quoting, and strict Unix **LF** line endings when applying overrides after remote integrity verification.
  - Scopes deployed overrides and Module 06 auto-reply strictly to the target module selection.
- **Live Interactive PTY Prompts:** Surfaces a top prompt card during `install-all.sh` / uninstall execution with quick buttons (`Yes (y)`, `No (n)`, numbered car presets up to 8 choices, `all`), free text input, Enter, and Ctrl+C.
- **Safe Lifecycle Controls:** Temporary pause/resume via `/opt/nac-unchained/features/<module>/DISABLED`, official uninstall via `uninstall-all.sh`, factory backup verification under `/opt/nac-unchained/backup/`, read-only `check-clean.sh` execution across **all 10 modules**, and NAC D-Bus reboot (`DBUS_SYSTEM_BUS_ADDRESS=unix:path=/run/dbus/system_bus_socket reboot || systemctl --force reboot`, issues 82/96).
- **Modern SSH Compatibility:** Powered by `mwiede/jsch` with lightweight **Bouncy Castle** adapters (`curve25519-sha256`, `ssh-ed25519`, `chacha20-poly1305@openssh.com`) for NAC OpenSSH 8.5, including passwordless root login.
- **LAN Discovery:** Built-in SSH host scanner tuned for ESP32-S3 SoftAP (`192.168.4.x`) networks so you do not confuse `192.168.4.1` with the NAC IP.
- **Manual USB / ZIP Fallback:** Export the verified package locally if SSH is unavailable.
- **4 Languages & Adaptive M3 UI:** Full localization in **English**, **Turkish**, **French**, and **Russian**, with dynamic theming, dark/light/system mode, and accessible Material 3 layouts.

---

## Permissions

Only the minimum permissions required for GitHub release checks and local SSH communication are declared:

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` | Check/download `Omelnyk55/nac_unchained` from GitHub and connect to the NAC over SSH |
| `ACCESS_NETWORK_STATE` | Inspect connectivity state before network checks and LAN scanning |
| `ACCESS_LOCAL_NETWORK` | Reach LAN hosts (`192.168.4.x`) on Android 17+ without silent packet drops |

Cleartext HTTP traffic is disabled (`usesCleartextTraffic="false"`). No location, camera, microphone, or broad storage permissions are requested.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture:** MVVM with `ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`
- **Persistence:** Room (module cache & history), DataStore Preferences (settings, language, SSH profile, pre-install config)
- **Networking & Crypto:** Retrofit, OkHttp, Moshi, JSch (`com.github.mwiede:jsch`), Bouncy Castle (`bcprov-jdk18on`)
- **Images & Testing:** Coil, JUnit, Robolectric, Compose UI Test

---

## Build & Test

1. Open the repository in Android Studio (or use Gradle CLI with JDK 11+).
2. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. Assemble debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```

> **Note:** No API keys are required to use GitHub release checks or SSH deployment.

---

## Automated APK Releases

Every commit pushed to `main` (and every `v*` tag or manual run) triggers [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which automatically:

1. Builds a release-signed APK using your private keystore from GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`, alias `upload` — failing loudly instead of ever falling back to debug or random signing), and publishes both the **APK file SHA-256** and **signing certificate SHA-256**.
2. Runs unit & Robolectric tests and uploads the build artifacts.
3. Reads the unified version (`<upstream>-<channel>.<major>-b<build>`) from [`version.properties`](version.properties), publishes (or updates) the GitHub Release with direct download links, checksums, signing certificate fingerprint, aligned `nac_unchained` tag, and commit changelog.
4. Automatically archives legacy pre-migration releases (`v1–v29`) as **`[Archived / Alpha]` (Pre-release)** without deleting any historical APKs via [`.github/scripts/archive_legacy_releases.py`](.github/scripts/archive_legacy_releases.py).
5. Updates the badges, version info, checksum commands, signing certificate fingerprint, and download links in **`README.md`** and **`Download_APK.md`** and commits them back to `main` (`[skip ci]`).

<!-- LATEST_RELEASE:START -->
**Latest Build:** [`v2.2-beta.1-b33`](https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-beta.1-b33) (Beta (Active)) — released `2027-01-01` · commit [`359d5fb`](https://github.com/oemsim/Manager_for_nac_unchained/commit/359d5fb2f9c0e8a050b12b4b3e0fffd11a203721)

| Field | Details |
| :--- | :--- |
| **Direct Download** | [**`nac-unchained-manager-v2.2-beta.1-b33-release.apk`**](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v2.2-beta.1-b33/nac-unchained-manager-v2.2-beta.1-b33-release.apk) (20M) |
| **APK File SHA-256** | [`nac-unchained-manager-v2.2-beta.1-b33-release.apk.sha256`](https://github.com/oemsim/Manager_for_nac_unchained/releases/download/v2.2-beta.1-b33/nac-unchained-manager-v2.2-beta.1-b33-release.apk.sha256) · `497a0bf26b2fbe583b85bd96f8898200b8b58540f007afca0f951910693551fd` |
| **Signing Cert SHA-256** | `0B:C1:15:5A:C5:25:8B:94:3B:9C:E2:B1:12:9C:50:F3:5D:EF:83:DB:CA:54:87:AB:42:75:12:A7:AD:7C:A3:A2` *(stays identical across updates)* |
| **App Version** | `v2.2-beta.1-b33` (`versionCode 33`) · `com.aistudio.nacunchained.xkrpvm` |
| **Version Scheme** | upstream `v2.2` · channel `beta` · major `1` · build `33` · [VERSIONING.md](https://github.com/oemsim/Manager_for_nac_unchained/blob/main/VERSIONING.md) |
| **Aligned Upstream** | [`Nac_Unchained_v2.2`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.2) |
| **Build / Tests** | release (signed) · Unit tests: `success` |
| **All Releases** | [https://github.com/oemsim/Manager_for_nac_unchained/releases](https://github.com/oemsim/Manager_for_nac_unchained/releases) *(legacy `v1–v29` archived as Alpha / Pre-release)* |
<!-- LATEST_RELEASE:END -->

For step-by-step sideload and SHA-256 verification instructions, see **[Download_APK.md](Download_APK.md)**.

---

## License & Attribution

- Upstream project **`nac_unchained`** by **Omelnyk55** is licensed under [**PolyForm Noncommercial 1.0.0**](https://github.com/Omelnyk55/nac_unchained/blob/main/LICENSE) (personal, research, and hobby use only — commercial use, resale, or paid installation is strictly prohibited).
- Root & SSH tooling **`open-my-nac`** is created by **ludwig-v**.
- See [CREDITS.md](CREDITS.md) and [DISCLAIMER.md](DISCLAIMER.md) for full details.
