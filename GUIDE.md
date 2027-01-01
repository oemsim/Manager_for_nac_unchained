# Installation, Update & Uninstall Guide

This guide mirrors the official [**Omelnyk55/nac_unchained**](https://github.com/Omelnyk55/nac_unchained) `Nac_Unchained_v2.2` workflow used inside **Manager for nac_unchained (Omelnyk55)** (**`v2.2-rc.1-b35`**, live-tested on a **2024 Citroën C5 Aircross**).

> **Wave 4 Only:** Never run any script on **NAC Wave 2**. Verify your head unit is **NAC Wave 4 (HW19 or HW21)** running a supported firmware (`44.07.33.32`, `44.06.44.22`, `44.07.05.22`, or `44.02.16.52`).
>
> **Need the app first?** See [Download_APK.md](Download_APK.md) for downloading and installing the APK from GitHub Releases.

---

## Navigation Overview (5 Tabs + Settings)

- **Home** — Dual version check (Manager app + pinned `Nac_Unchained_v2.2`), upstream compatibility report, package readiness, and quick shortcuts.
- **Unit** — SSH connection & LAN scanner, Wave 4 device status, **Factory Backup Vault** (in-app + external folder copy with SHA-256), read-only diagnostics (`feature-apply.sh --status`, `check-clean.sh`), and collapsible Activity Log.
- **Install** — Pinned `Nac_Unchained_v2.2` download/verify/USB export, searchable module catalog (`01`–`10`), **inline per-module pre-install configs**, separate global config card (if present), and 2-step confirmation flow.
- **Uninstall** — Always-visible lifecycle controls even when disconnected: per-module **Pause/Resume (`DISABLED`)**, single uninstall, single & batch `check-clean.sh`, `feature-apply.sh --status`, and full removal (`uninstall-all.sh`).
- **Info** — Sub-tabs for **Status**, **About**, **Help**, **History**, and **Changelog**.
- **Settings (top-bar gear icon)** — Language (`EN / TR / FR / RU`), theme (`System / Light / Dark`), saved SSH defaults, and link to Changelog.

---

## 1. Fresh Installation

1. **Verify Prerequisites**
   - Park the vehicle safely and keep the engine or ignition stable while installing.
   - Confirm NAC Wave 4 (`HW19`/`HW21`), supported firmware, and root SSH access (for example via [`open-my-nac`](https://github.com/ludwig-v/open-my-nac)).
   - Connect your phone to the same Wi-Fi / hotspot network as the NAC. On Android 17+, grant **Local Network** permission when prompted.

2. **Download & Locally Verify `Nac_Unchained_v2.2`**
   - On **Home** or **Install**, download the verified `Nac_Unchained_v2.2` release archive.
   - Downloads are strictly pinned to **`Nac_Unchained_v2.2`**. If an older cached package (e.g., `v2.1`) is present, the app shows the actual version, warns you, and locks deploy, USB export, and config scanning until you download `v2.2`.
   - The app checks mandatory root files (`install-all.sh`, `uninstall-all.sh`, `README.md`, `LICENSE`), `_framework`, modules `01`–`10`, individual file sizes, MD5 checksums, and the archive SHA-256 hash.

   <img src="docs/screenshots/home_overview.jpg" alt="Home overview and dual version status preview" width="280" />

3. **Connect via SSH & Back Up (`Unit` Tab)**
   - Use **Find NAC** to scan the `192.168.4.x` subnet, or enter the NAC IP address directly (`192.168.4.1` is usually the ESP32-S3 web UI, not the NAC).
   - Username defaults to `root`; leave password blank unless you configured one manually.
   - Optionally use **Factory Backup Vault** (**Select Folder** + **Back Up Now**) to store a SHA-256-verified copy of `/opt/nac-unchained/backup/` both in-app and in a folder on your phone that survives app uninstall/update.

   <img src="docs/screenshots/unit_preinstall_config.jpg" alt="Unit connection, device status, and Factory Backup Vault preview" width="280" />

4. **Select Modules & Edit Inline Pre-Install Settings (`Install` Tab)**
   - Select the modules you want to install (if none are selected, all non-deprecated modules are targeted).
   - Fine-grained pre-install configurations expand **directly underneath each selected module**, with a per-module **Reset** button. Any module-independent (global) config files appear in a separate **Global Pre-Install Settings** card when present.
   - Every option displays its **default value**, a **hint** (from file comments or verified `v2.2` documentation), and a **Modified** badge when changed.
   - When **Module `06`** is selected, its **Vehicle / Cluster Preset** selector appears directly under `06`:
     - Peugeot 3008 / 5008 (pre-2020)
     - Peugeot 3008 / 5008 (post-2020)
     - Peugeot 508
     - Peugeot 2008
     - Citroën C5 Aircross *(live-tested on 2024 model)*
     - Opel Corsa F
   - Notable editable `payload/config` keys in **`v2.2`**:
     - **Module `02`:** `CP_TRACK=1`, `CP_TRACK_COVER=1`, `WIFI_BUS`, `BT_OFF` *(wireless CarPlay track info & album art; set `CP_TRACK=0` if NAC auto-switches to iPhone music)*
     - **Module `06`:** `CARPLAY_TURNS=1`, `CARPLAY_PICTURE`, `PICTURE`, `CROP_...`, `SIZE_...`, `CROP_FULL_ROUTE`, `CROP_WINDOW_ROUTE` *(wireless CarPlay maneuvers require both `02` and `06`)*
     - **Module `08`:** `MENU`, `VIEW`, `CONTRAST`, `TWO_CAMERAS` *(IVI-style camera screen with left view buttons, full-height feed, larger car/sensor panel, and VP2 dual-camera front & rear auto-detection)*
     - **Module `10`:** `NAVI_KEY=2` *(`2`: last AA/CarPlay view; `1`: phone's map; `0`: stock NAC navigation; hold **2 s** always opens stock)*, `CAR_KEY` *(2 s hold toggles camera on dual-camera cars)*, `COVER_NO_LEAK` *(RAM leak fix)*, `CARPLAY_TEXT`, `CARPLAY_COVER`, `COVER_FRESH`

   <img src="docs/screenshots/modules_catalog.jpg" alt="Install screen with inline per-module pre-install configs preview" width="280" />

5. **Upload, Double-Verify & Install**
   - Confirm the 2-step safety checklist dialogs (Wave 4 confirmed, vehicle parked, license/risk accepted).
   - The Manager clears and recreates `/var/temp/NAC_UNCHAINED`, streams a single verified `.tar` archive (with automatic per-file SFTP fallback), and verifies sizes and MD5 on the NAC.
   - After remote integrity passes, overrides for the **selected modules** are written with strict Unix **LF** line endings (preserving comments and quoting).
   - The official command `sh install-all.sh <nums...>` runs interactively; answer any prompts in the top **NAC Waiting for Input** card.
   - **Reboot the NAC unit once** after installation finishes (uses the D-Bus reboot fix with `systemctl --force reboot` fallback).

---

## 2. Updating (e.g., from `v2.1` to `v2.2`)

1. **Back Up Custom Files First**
   - Upgrading clears and recreates `/var/temp/NAC_UNCHAINED`. Save any personal files stored in that folder beforehand.
   - Run **Factory Backup Vault** on the **Unit** tab to keep an off-device copy of `/opt/nac-unchained/backup/`.

2. **Never Mix Module Versions**
   - The `_framework` and shared IPC files differ across releases (for example between `v2.1` and `v2.2`).
   - Reinstall **all** currently active modules together from `Nac_Unchained_v2.2` (especially **`02`, `06`, and `10` together** for wireless CarPlay track info, album cover, and cluster maneuvers). The Manager warns you if currently installed modules are missing from your selection and offers a one-tap button to include them.

3. **Keep Module 06 Settings**
   - If Module `06` is already installed, select **Keep Existing (Enter)** under Module `06` (or press Enter at the live prompt). Picking a new car preset overwrites your existing layout settings.

4. **Notify-Only Upstream Updates**
   - The Manager never auto-updates installer scripts or module definitions. When GitHub changes beyond `Nac_Unchained_v2.2`, you receive an **info/warning notice only**.

---

## 3. Pausing vs. Uninstalling (`Uninstall` Tab)

All controls remain visible even when disconnected from SSH (clearly showing a connection prompt until connected).

### Temporary Pause (`DISABLED`)
- To turn a feature off temporarily without removing it, use **Pause** on the **Uninstall** tab (creates `/opt/nac-unchained/features/<module>/DISABLED`).
- Tap **Enable** (deletes `DISABLED`) to turn it back on. Original factory backups remain untouched.

### Full Uninstall
1. The Manager checks that the official uninstall script exists on the NAC.
2. Run single uninstall (`sh uninstall-all.sh <num>` / `<module>/uninstall.sh`) or full removal (`uninstall-all.sh`).
3. Original factory backups remain safely stored under `/opt/nac-unchained/backup/` (and inside your **Factory Backup Vault** if exported).
4. Removing the last installed feature automatically removes `nac-unchained.service`.
5. **Reboot the NAC** (uses the D-Bus reboot fix), then run the read-only `check-clean.sh` script (supported by **all 10 modules, `01`–`10`**) to verify no leftovers remain.

---

## 4. Manual USB / ZIP Export Fallback

If SSH is unavailable or unstable:
1. Download and locally verify `Nac_Unchained_v2.2` on the **Install** tab (export is locked if an outdated package is cached).
2. Tap **Save USB / ZIP** to export the verified archive to a folder or USB drive.
3. Transfer and run the official commands from a computer following the upstream [`Omelnyk55/nac_unchained`](https://github.com/Omelnyk55/nac_unchained) README.
