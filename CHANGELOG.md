# Changelog

All notable changes to **Manager for nac_unchained (Omelnyk55)** are documented in this file.

Versioning follows [`VERSIONING.md`](VERSIONING.md): `<UPSTREAM_VERSION>-<RELEASE_CHANNEL>.<MANAGER_MAJOR>-b<BUILD_NUMBER>` (single source of truth: [`version.properties`](version.properties)).

---

## [v2.2-rc.1-b35] — 2027-01-01

**Release Candidate (Live-Tested on 2024 Citroën C5 Aircross)** · Aligned with [`Nac_Unchained_v2.2`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.2)

### Changed
- **Promoted to Release Candidate (`rc`):** Verified on live hardware — **2024 Citroën C5 Aircross (NAC Wave 4)** — and promoted `version.properties` from `v2.2-beta.1-b34` to **`v2.2-rc.1-b35`** (`versionCode 35`).
- **Refreshed Documentation & Screenshots:** Updated `README.md`, `GUIDE.md`, `HELP.md`, `VERSIONING.md`, `CREDITS.md`, `DISCLAIMER.md`, `Download_APK.md`, and all 4 preview screenshots (`docs/screenshots/`) to match the 5-tab Material 3 UI, inline per-module configs, Factory Backup Vault, pinned `Nac_Unchained_v2.2` lock, and in-app Changelog.

---

## [v2.2-beta.1-b34] — 2027-01-01

**Strict Baseline Package Enforcement & Inline Module Configs** · Aligned with [`Nac_Unchained_v2.2`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.2)

### Fixed
- **Outdated Local Package Detection:** Added `LocalPackageInfo.matchesVerifiedBaseline` / `isReadyForVerifiedDeploy` and `PreflightCode.PACKAGE_OUTDATED` blocker so cached older packages (e.g., `Nac_Unchained_v2.1`) are never displayed as compatible or labeled as `Nac_Unchained_v2.2`.
- **Real Downloaded Version & Warning Prompt:** Home, Install, Version Status Card, sync, and verify flows now display the actual cached tag, warn clearly when outdated, prompt downloading `Nac_Unchained_v2.2`, and lock deploy / USB export / config scanning until updated.

### Changed
- **Pinned Download Policy:** Enforced in `PackageDownloader` and `NacRepository` that downloads are strictly restricted to `Nac_Unchained_v2.2`; newer unverified upstream releases remain **info/warning only**.
- **Inline Per-Module Configs on `Install`:** Replaced the single bottom pre-install config card with expandable `InlineModuleConfigPanel` sections rendered directly underneath each selected module (including Module `06` presets under `06`), with per-module reset and a separate `GlobalPreInstallConfigCard` shown only when module-independent config files exist.
- **Localization & Tests:** Added EN/TR/FR/RU strings for outdated package warnings, info-only upstream notices, and inline config headers; added `evaluateDeployPreflight_blocksOutdatedLocalPackage` and format-string tests.

---

## [v2.2-beta.1-b33] — 2026-12-31

**Upstream Alignment Release** · Aligned with [`Nac_Unchained_v2.2`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.2)

### Added
- **Module `08` Rear Camera v2.2 Support:** Documents and supports the new **IVI-style camera screen** (view buttons moved to the left for single-touch switching, bottom bar removed for full-height feed, enlarged car/parking-sensor panel) and **VP2 dual-camera (front & rear)** auto-detection.
- **New Pre-Install Config Hints:** Added localized fallback hints in EN/TR/FR/RU for Module `08` (`MENU`, `VIEW`, `CONTRAST`, `TWO_CAMERAS`) and Module `10` (`CAR_KEY`, `COVER_NO_LEAK`).
- **v2.2 Unit Tests:** Updated baseline & compatibility reporter tests for `Nac_Unchained_v2.2` and added `PackageConfigScannerTest` coverage for `08_Rear_Camera_Tweaks/payload/config` and `10_Misc_Stuff/payload/config`.

### Changed
- **Pinned Verified Baseline:** Updated `VerifiedBaseline` and `version.properties` to `Nac_Unchained_v2.2` (`v2.2-beta.1-b33`, `versionCode 33`).
- **Localization & Docs:** Updated all EN/TR/FR/RU strings, module catalog descriptions, guides, FAQs, diagnostics labels, SSH warnings, downloader `User-Agent`/fallback ref, `README.md`, `VERSIONING.md`, and in-app `AppChangelog`.

---

## [v2.1-beta.1-b32] — 2026-12-31

**Major Manager Release** · Aligned with [`Nac_Unchained_v2.1`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.1)

### Added
- **5-Tab Navigation Architecture:** Reorganized the app into **Home**, **Unit**, **Install**, **Uninstall**, and **Info**, with **Settings** accessible from the top app bar (`NavigationRail` automatically enabled on wide screens).
- **Dedicated `Uninstall` Screen:** Always-visible lifecycle controls even when disconnected from SSH (clearly marked with a connection prompt): per-module **Pause/Resume (`DISABLED`)**, **Single Uninstall**, **Single `check-clean.sh`**, batch **`feature-apply.sh --status`** & **`check-clean.sh`**, and **Full Removal (`uninstall-all.sh`)** with backup safety notice.
- **Unified `Install` Flow:** Combined local package download/verify/USB actions, the full module catalog (`01`–`10`) with search & filters, selected-module pre-install configuration, and the 2-step confirmation flow.
- **Collapsible Activity Log:** Technical SSH output now lives in a clean expandable card that stays tucked away when idle and auto-expands during active operations.
- **Changelog (GitHub & In-App):** Added this `CHANGELOG.md` and an in-app **Changelog** tab inside **Info** (plus a shortcut in **Settings**).

### Changed
- **Modernized Visual Design:** Replaced the dark neon/terminal look with refined **Sapphire/Graphite (Dark)** and **Cobalt/Pearl (Light)** Material 3 palettes, **Plus Jakarta Sans + Inter** typography (monospace reserved for raw logs, paths, and hashes), and softer elevated cards.
- **Default Theme:** Switched default appearance to follow **System** theme.
- **Modular Screens:** Split the monolithic `DeployScreen.kt` and `ModulesScreen.kt` into focused `UnitScreen.kt`, `InstallScreen.kt`, `UninstallScreen.kt`, and reusable cards/dialogs (`SshConnectionCard.kt`, `DeviceStatusCard.kt`, `InstallConfirmDialogs.kt`).
- **Release Docs Automation:** GitHub Release notes now link directly to `CHANGELOG.md`.

---

## [v2.1-beta.0-b31] — 2026-12-31

### Changed
- Incremented monotonic `BUILD_NUMBER` (`versionCode`) to `31` while preserving the unified `v2.1-beta.0-b31` version format.

---

## [v2.1-beta.0-b30] — 2026-12-31

**Unified Versioning & v2.1 Audit** · Aligned with [`Nac_Unchained_v2.1`](https://github.com/Omelnyk55/nac_unchained/releases/tag/Nac_Unchained_v2.1)

### Added
- **Unified Versioning System (`version.properties` & `VERSIONING.md`):** Gradle and GitHub Actions read one file so APK tags, badges, docs, and update checks stay synchronized.
- **Durable Factory Backup Vault:** Read-only copy of `/opt/nac-unchained/backup/` stored both inside the app (`filesDir/nac_backups/`) and exported to a user-selected device folder via Android SAF (survives app uninstall/update), with SHA-256 verification.
- **v2.1 Read-Only Diagnostics:** Added `feature-apply.sh --status` and batch `check-clean.sh` across modules.
- **Home Dual Version Check (`VersionStatusCard`):** Displays and checks both the Manager app version and the pinned `nac_unchained` upstream release with timestamps.
- **Read-Only Upstream Compatibility Report (`UpstreamCompatCard`):** Evaluates upstream changes for informational reporting only (automatic installation of unverified releases remains disabled).
- **Home Hero Logo:** Displays the custom app logo inside the Home hero card.
- **Strict Release Signing & Cert Verification:** GitHub Actions requires `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias `upload`), publishes **Signing Cert SHA-256** alongside **APK File SHA-256**, and supports optional `EXPECTED_CERT_SHA256` verification.
- **Legacy Release Archiving:** Added `.github/scripts/archive_legacy_releases.py` to non-destructively mark pre-migration releases as **`[Archived / Alpha]` (Pre-release)** and updated `AppUpdateChecker` ranking (`alpha < beta < rc < stable`).

---

## [v1.0-b1 – v29.0-b29] — Archived / Alpha

Legacy sequential releases published before adopting the unified versioning scheme. All historical releases remain preserved on GitHub as **`[Archived / Alpha]` (Pre-release)** without deletion.

### Key Milestones
- Pinned alignment with **`Nac_Unchained_v2.1`** (Modules `01`–`10`, `check-clean.sh`, D-Bus reboot fix, wireless CarPlay track/cover & cluster maneuvers).
- Double integrity verification (local archive structure + MD5/SHA-256, remote `/var/temp/NAC_UNCHAINED` verification before executing `install-all.sh`).
- Selected-module pre-install configuration editor preserving comments, quoting, and strict Unix LF line endings (including Module `06` vehicle/cluster presets).
- Live interactive PTY prompt bar (`Yes`/`No`, numbered choices, custom input, Ctrl+C).
- Modern OpenSSH 8.5 compatibility via JSch + Bouncy Castle, passwordless root login, and ESP32-S3 SoftAP (`192.168.4.x`) LAN scanner.
- Manual USB / ZIP export fallback.
- Full localization in **English**, **Turkish**, **French**, and **Russian**.
- Android 17+ `ACCESS_LOCAL_NETWORK` permission flow and automated GitHub Actions APK builds.

---

[v2.2-rc.1-b35]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-rc.1-b35
[v2.2-beta.1-b34]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-beta.1-b34
[v2.2-beta.1-b33]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.2-beta.1-b33
[v2.1-beta.1-b32]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.1-beta.1-b32
[v2.1-beta.0-b31]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.1-beta.0-b31
[v2.1-beta.0-b30]: https://github.com/oemsim/Manager_for_nac_unchained/releases/tag/v2.1-beta.0-b30
[v1.0-b1 – v29.0-b29]: https://github.com/oemsim/Manager_for_nac_unchained/releases
