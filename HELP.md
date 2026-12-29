# Help, Troubleshooting & FAQ

Quick solutions for connecting to your **PSA / Stellantis NAC Wave 4 (HW19/HW21)** head unit and using **Manager for nac_unchained (Omelnyk55)**.

---

## Troubleshooting

<img src="docs/screenshots/help_guide.jpg" alt="In-app Help Center and Troubleshooting preview" width="280" />

### 1. Finding the Real NAC IP Address
- On the `OPEN-MY-NAC` Wi-Fi network, `192.168.4.1` is normally the **ESP32-S3 web UI**, not the NAC SSH server.
- Tap **Find NAC** in the Manager to scan `192.168.4.x`, or open `http://192.168.4.1` and run:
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
- If you see an algorithm or handshake timeout error, inspect the top SSH log lines inside the Deploy screen.

### 5. Answering Live Installer Prompts
- Whenever `install-all.sh` or an uninstall script waits for input, the **NAC Waiting for Input** card appears at the top of the Deploy screen.
- It provides quick buttons (**Yes (`y`)**, **No (`n`)**, numbered choices up to 8 car presets, **`all`**), a free-text input box, **Enter**, and **Ctrl+C** abort.

### 6. Using the Manual USB / ZIP Fallback
- If SSH cannot be established reliably, tap **Save USB / ZIP** after downloading and verifying the package, then follow the manual installation steps from a computer.

---

## Frequently Asked Questions (FAQ)

### Should I leave the SSH password blank?
Yes. `open-my-nac` configures passwordless root SSH by default. Only enter a password if you manually set one.

### What should I pick when updating Module 06?
If Module 06 is already installed, choose **Keep Existing (Enter)**. Selecting one of the 6 car presets replaces your existing layout settings.

### Why are some module settings hidden under Pre-Install Settings?
To prevent clutter and accidental edits, Pre-Install Settings only shows configurations for **currently selected modules** (plus any global/root config files). The Module 06 preset section is also hidden unless Module 06 is selected.

### What do the Default values and hints mean?
Each config entry displays its original value from the archive (`Default: ...`, or `(empty)` if blank), a hint from the file's comments or verified `v2.1` documentation, and a **Modified** badge whenever you change it. Overrides are applied after remote integrity verification with strict Unix LF line endings.

<img src="docs/screenshots/unit_preinstall_config.jpg" alt="Pre-install settings with defaults, hints, and Modified badge preview" width="280" />

### What is the difference between Pause (`DISABLED`) and Uninstall?
- **Pause** creates `/opt/nac-unchained/features/<module>/DISABLED` and keeps all factory backups intact.
- **Uninstall** runs the official `uninstall-all.sh` / `uninstall.sh` script to revert the targeted changes and restore original files.

### Why shouldn't I mix module versions (e.g., `v2.0` and `v2.1`)?
The shared `_framework` and IPC protocol files change between releases. Mixing versions can cause broken wireless CarPlay track/maneuver or framework behavior — always reinstall all active modules together from the same release (especially `02`, `06`, and `10` in `v2.1`).

### Wireless CarPlay maneuvers are missing on the cluster?
Make sure **both** `02_Wireless_AA_CarPlay` and `06_AA_Proxy_Cluster_Map` are installed from `v2.1` (with `CP_TRACK=1`). You can run `feature-apply.sh --status` to diagnose whether wireless CarPlay maneuvers are coming through. Note that Apple Maps always works, Google Maps may miss maneuvers at route start, and Waze does not send maneuvers (same as wired).

### Do I need to back up `/var/temp/NAC_UNCHAINED` before updating?
Yes, if you placed any personal files there. Before deploying a fresh package, the Manager deletes and recreates `/var/temp/NAC_UNCHAINED`.

### Why doesn't the Manager auto-update scripts?
For head-unit safety, the Manager stays pinned to the verified `Nac_Unchained_v2.1` baseline and only displays an informational notice when newer upstream changes appear on GitHub.
