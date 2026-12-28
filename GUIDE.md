# Installation, Update & Uninstall Guide

This guide mirrors the official [**Omelnyk55/nac_unchained**](https://github.com/Omelnyk55/nac_unchained) `Nac_Unchained_v2.0` workflow used inside **Manager for nac_unchained (Omelnyk55)**.

> **Wave 4 Only:** Never run any script on **NAC Wave 2**. Verify your head unit is **NAC Wave 4 (HW19 or HW21)** running a supported firmware (`44.07.33.32`, `44.06.44.22`, `44.07.05.22`, or `44.02.16.52`).
>
> **Need the app first?** See [Download_APK.md](Download_APK.md) for downloading and installing the tester APK from GitHub Releases.

---

## 1. Fresh Installation

1. **Verify Prerequisites**
   - Park the vehicle safely and keep the engine or ignition stable while installing.
   - Confirm NAC Wave 4 (`HW19`/`HW21`), supported firmware, and root SSH access (for example via [`open-my-nac`](https://github.com/ludwig-v/open-my-nac)).
   - Connect your phone to the same Wi-Fi / hotspot network as the NAC. On Android 17+, grant **Local Network** permission when prompted.

2. **Download & Locally Verify `Nac_Unchained_v2.0`**
   - Download the full release archive in the Manager.
   - The app checks mandatory root files (`install-all.sh`, `uninstall-all.sh`, `README.md`, `LICENSE`), `_framework`, modules `01`–`10`, individual file sizes, MD5 checksums, and the archive SHA-256 hash.
   - Installation remains locked if local integrity verification fails.

   <img src="docs/screenshots/home_overview.jpg" alt="Home overview and integrity check preview" width="280" />

3. **Connect via SSH**
   - Use **Find NAC** to scan the `192.168.4.x` subnet, or enter the NAC IP address directly.
   - Note: `192.168.4.1` is usually the ESP32-S3 web UI, not the NAC itself.
   - Username defaults to `root`; leave password blank unless you configured one manually.

4. **Select Modules & Review Pre-Install Settings**
   - Select the modules you want to install (if none are selected, all non-deprecated modules are targeted).
   - Expand **Pre-Install Settings**:
     - Only configurations belonging to **selected modules** (plus any global/root config files) are shown.
     - Every option displays its **default value**, a **hint** (from file comments or verified `v2.0` documentation), and a **Modified** badge when changed.
     - If **Module 06** is selected, choose **Ask on Install (6 Cars)** to pick your vehicle preset live during installation:
       - Peugeot 3008 / 5008 (pre-2020)
       - Peugeot 3008 / 5008 (post-2020)
       - Peugeot 508
       - Peugeot 2008
       - Citroën C5 Aircross
       - Opel Corsa F
     - Editable `payload/config` keys documented in `v2.0`:
       - `PICTURE` — margins / scaling for the projection or cluster display
       - `CROP_...` — crop area applied to the map on the cluster
       - `SIZE_...` — map placement and size on the cluster
       - `CROP_FULL_ROUTE` / `CROP_WINDOW_ROUTE` — crop area while an active route is displayed on the cluster

   | Selecting Modules | Pre-Install Settings (Selected Only) |
   | :---: | :---: |
   | <img src="docs/screenshots/modules_catalog.jpg" alt="Modules catalog preview" width="260" /> | <img src="docs/screenshots/unit_preinstall_config.jpg" alt="Pre-install settings preview" width="260" /> |

5. **Upload, Double-Verify & Install**
   - Confirm the safety checklist dialogs (Wave 4 confirmed, vehicle parked, license/risk accepted).
   - The Manager clears and recreates `/var/temp/NAC_UNCHAINED`.
   - It streams a single verified `.tar` archive to the NAC, verifies size and MD5 on the unit, and extracts it (automatically falling back to per-file SFTP if `tar` transfer fails).
   - After remote integrity passes, any overrides for the **selected modules** are written with strict Unix **LF** line endings (preserving comments and quoting).
   - The official command `sh install-all.sh <nums...>` runs interactively; answer any prompts in the top **NAC Waiting for Input** card.
   - **Reboot the NAC unit once** after installation finishes.

---

## 2. Updating (e.g., from `v1.6` to `v2.0`)

1. **Back Up Custom Files First**
   - Upgrading clears and recreates `/var/temp/NAC_UNCHAINED`. Save any personal files stored in that folder beforehand.

2. **Never Mix Module Versions**
   - The `_framework` directory differs across releases (for example between `v1.6` and `v2.0`).
   - Reinstall **all** currently active modules together from the `v2.0` package. The Manager warns you if currently installed modules are missing from your selection and offers a one-tap button to include them.

3. **Keep Module 06 Settings**
   - If Module 06 is already installed, select **Keep Existing (Enter)** in Pre-Install Settings (or press Enter at the live prompt). Picking a new car preset overwrites your existing layout settings.

4. **Notify-Only Updates**
   - The Manager never auto-updates installer scripts or module definitions. When GitHub changes beyond `Nac_Unchained_v2.0`, you receive an informational notice only.

---

## 3. Pausing vs. Uninstalling

### Temporary Pause (`DISABLED`)
- To turn a feature off temporarily without removing it, use Pause in the Manager (creates `/opt/nac-unchained/features/<module>/DISABLED`).
- Delete the `DISABLED` file (or tap Enable) to turn it back on. Original factory backups remain untouched.

### Full Uninstall
1. The Manager checks that the official uninstall script exists on the NAC.
2. It runs `sh uninstall-all.sh <num>` (or `<module>/uninstall.sh`), reverting only the targeted lines/bytes changed by that module.
3. Original factory backups remain safely stored under `/opt/nac-unchained/backup/`.
4. Removing the last installed feature automatically removes `nac-unchained.service`.
5. **Reboot the NAC**, then optionally run the read-only `check-clean.sh` script (supported by modules `01`, `03`, and `07`) to verify no leftovers remain.

---

## 4. Manual USB / ZIP Export Fallback

If SSH is unavailable or unstable:
1. Download and locally verify `Nac_Unchained_v2.0` in the Manager.
2. Tap **Save USB / ZIP** to export the verified archive to a folder or USB drive.
3. Transfer and run the official commands from a computer following the upstream [`Omelnyk55/nac_unchained`](https://github.com/Omelnyk55/nac_unchained) README.
