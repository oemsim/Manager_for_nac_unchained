# Help, Troubleshooting & FAQ

Quick solutions for connecting to your **PSA / Stellantis NAC Wave 4 (HW19/HW21)** head unit and using **Manager for nac_unchained (Omelnyk55)** (`v2.2-rc.1-b35`, live-tested on **2024 Citroën C5 Aircross**).

---

## Troubleshooting

<img src="docs/screenshots/help_guide.jpg" alt="In-app Info and Changelog preview" width="280" />

### 1. Finding the Real NAC IP Address
- On the `OPEN-MY-NAC` Wi-Fi network, `192.168.4.1` is normally the **ESP32-S3 web UI**, not the NAC SSH server.
- On the **Unit** tab, tap **Find NAC** to scan `192.168.4.x`, or open `http://192.168.4.1` and run:
  ```sh
  ip -4 addr show scope global
  ```
- The NAC address is typically `192.168.4.2` or `192.168.4.3`.

### 2. Android 17+ Local Network Permission
- On Android 17+, LAN traffic to `192.168.4.x` is silently dropped (causing timeouts) until the **Local Network** (`ACCESS_LOCAL_NETWORK`) permission is granted.
- Tap **Allow** when prompted, or enable it in Android **App Info → Permissions**.

### 3. Wi-Fi Routing, Mobile Data & VPN
- Because `OPEN-MY-NAC` does not provide internet access, some phones silently route local packets over cellular data or an active VPN.
- Temporarily disable **Mobile Data** and any **VPN** if connections time out or refuse.

### 4. SSH Key & Algorithm Support (`OpenSSH 8.5`)
- NAC OpenSSH 8.5 may require `curve25519-sha256` and `ssh-ed25519`.
- The Manager enables these automatically via `mwiede/jsch` and lightweight Bouncy Castle adapters (including passwordless root login).
- If you see an algorithm or handshake timeout error, expand the collapsible **Activity Log** on the **Unit**, **Install**, or **Uninstall** tab.

### 5. Answering Live Installer Prompts
- Whenever `install-all.sh` or an uninstall script waits for input, the **NAC Waiting for Input** card appears at the top of the screen.
- It provides quick buttons (**Yes (`y`)**, **No (`n`)**, numbered choices up to 8 car presets, **`all`**), a free-text input box, **Enter**, and **Ctrl+C** abort.

### 6. Using the Manual USB / ZIP Fallback
- If SSH cannot be established reliably, tap **Save USB / ZIP** on the **Install** tab after downloading and verifying `Nac_Unchained_v2.2`, then follow the manual installation steps from a computer.

---

## Frequently Asked Questions (FAQ)

### Should I leave the SSH password blank?
Yes. `open-my-nac` configures passwordless root SSH by default. Only enter a password if you manually set one.

### Why is Install / USB export locked after updating the app?
If your phone still has an older cached package (such as `Nac_Unchained_v2.1`), the Manager displays its real version, warns you that it is outdated, and blocks deployment, USB export, and config scanning until you download **`Nac_Unchained_v2.2`**. Tap **Download `Nac_Unchained_v2.2`** to resolve it.

### Why did the app warn about a newer `nac_unchained` release without downloading it?
For head-unit safety, downloads are strictly pinned to the verified **`Nac_Unchained_v2.2`** baseline. Newer upstream releases are shown as **info/warning notices only** until the Manager app itself is verified and updated for them.

### Where are the fine-grained pre-install settings?
On the **Install** tab, expand or check a module — its own config options appear **directly underneath that module** (including **Module `06` presets** under `06`). Any module-independent (global) config files appear in a separate **Global Pre-Install Settings** card when present.

<img src="docs/screenshots/modules_catalog.jpg" alt="Install screen with inline per-module configs" width="280" />

### What should I pick when updating Module 06?
If Module `06` is already installed, choose **Keep Existing (Enter)**. Selecting one of the 6 car presets replaces your existing layout settings.

### What is new in Module `08` and Module `10` in `v2.2`?
- **Module `08` (`08_Rear_Camera_Tweaks`):** New **IVI-style camera screen** (view buttons on the left, bottom bar removed for full-height feed, enlarged car/sensor panel) and **VP2 dual-camera (front & rear)** auto-detection. Editable keys include `MENU`, `VIEW`, `CONTRAST`, and `TWO_CAMERAS`.
- **Module `10` (`10_Misc_Stuff`):** Adds `CAR_KEY` (hold 2 s to toggle camera on dual-camera cars) and `COVER_NO_LEAK` (RAM leak fix), alongside `NAVI_KEY`, `CARPLAY_TEXT`, `CARPLAY_COVER`, and `COVER_FRESH`.

### How does the Factory Backup Vault work?
On the **Unit** tab, **Factory Backup Vault** creates a read-only copy of `/opt/nac-unchained/backup/` inside the app (`filesDir/nac_backups/`) and optionally in a folder you choose on your device via Android SAF. Both copies are verified with SHA-256 and survive app updates or uninstalls.

### What is the difference between Pause (`DISABLED`) and Uninstall?
- **Pause** (on the **Uninstall** tab) creates `/opt/nac-unchained/features/<module>/DISABLED` and keeps all factory backups intact.
- **Uninstall** runs the official `uninstall-all.sh` / `uninstall.sh` script to revert targeted changes and restore original files.

### Why shouldn't I mix module versions (e.g., `v2.1` and `v2.2`)?
The shared `_framework` and IPC protocol files change between releases. Mixing versions can cause broken behavior — always reinstall all active modules together from `Nac_Unchained_v2.2` (especially `02`, `06`, and `10`).

### Wireless CarPlay maneuvers are missing on the cluster?
Make sure **both** `02_Wireless_AA_CarPlay` and `06_AA_Proxy_Cluster_Map` are installed from `v2.2` (with `CP_TRACK=1`). Run `feature-apply.sh --status` from the **Unit** or **Uninstall** tab to diagnose whether wireless CarPlay maneuvers are coming through. Apple Maps always works, Google Maps may miss maneuvers at route start, and Waze does not send maneuvers (same as wired).

### Where can I see what changed in each Manager version?
Open **Info → Changelog** inside the app (or view [`CHANGELOG.md`](CHANGELOG.md) on GitHub).
