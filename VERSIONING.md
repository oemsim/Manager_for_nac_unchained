# Versioning Policy (`VERSIONING.md`)

All version numbers for **Manager for nac_unchained (Omelnyk55)** are controlled from a single file at the repository root: **[`version.properties`](version.properties)**.

Both Android Gradle (`app/build.gradle.kts`) and GitHub Actions (`.github/workflows/build-apk.yml`) read this file directly so APK metadata, release tags, filenames, badges, and in-app update checks never drift.

---

## Format

```text
<UPSTREAM_VERSION>-<RELEASE_CHANNEL>.<MANAGER_MAJOR>-b<BUILD_NUMBER>
```

Current active version: **`2.1-beta.1-b32`** (GitHub Release tag: **`v2.1-beta.1-b32`**)

| Segment | Property | Example | Meaning |
| :--- | :--- | :---: | :--- |
| `<UPSTREAM_VERSION>` | `UPSTREAM_VERSION` | `2.1` | Matched `Omelnyk55/nac_unchained` release version (`Nac_Unchained_v2.1`) |
| `<RELEASE_CHANNEL>` | `RELEASE_CHANNEL` | `beta` | Release channel: `alpha`, `beta`, `rc`, or `stable` |
| `<MANAGER_MAJOR>` | `MANAGER_MAJOR` | `0` | Manager app's own major version (starts at `0`) |
| `<BUILD_NUMBER>` | `BUILD_NUMBER` | `30` | Strictly increasing Android `versionCode` (never decrease!) |

### Why `-b<build>` instead of `+`?
GitHub Release URLs, shields.io badges, and shell scripts stay 100% URL-safe without `%2B` escaping while still keeping the exact meaning: **upstream `2.1` + channel `beta` + manager major `0` + build `30`**.

---

## Release Channels

| Channel | GitHub Pre-release | Rank in Update Checker | Intended Use |
| :--- | :---: | :---: | :--- |
| `alpha` | Yes (`pre-release`) | 0 | Early internal / experimental builds |
| `beta` | No (Active / Latest) | 1 | Public beta builds aligned with current upstream release |
| `rc` | No (Active / Latest) | 2 | Release candidate builds before promoting to stable |
| `stable` | No (Active / Latest) | 3 | Final verified release for a manager major version |

Update comparison order (when both are on the new scheme):
1. **`UPSTREAM_VERSION`** (`2.2` > `2.1`)
2. **`MANAGER_MAJOR`** (`1` > `0`)
3. **`RELEASE_CHANNEL`** (`alpha` < `beta` < `rc` < `stable`)
4. **`BUILD_NUMBER`** (`b31` > `b30`)

---

## How to Bump Versions

Edit only **[`version.properties`](version.properties)**:
- **Regular build / bugfix:** Increase `BUILD_NUMBER` by 1 (`30` → `31`).
- **Promote channel:** Change `RELEASE_CHANNEL` (`beta` → `rc` → `stable`) and increase `BUILD_NUMBER`.
- **New Manager milestone:** Increase `MANAGER_MAJOR` (`0` → `1`) and increase `BUILD_NUMBER`.
- **New upstream `nac_unchained` release:** Update `UPSTREAM_VERSION` (e.g., `2.1` → `2.2`), update `VerifiedBaseline.kt`, and increase `BUILD_NUMBER`.

> **Android Rule:** Never decrease `BUILD_NUMBER` (`versionCode`). Devices already on `versionCode 29` cannot install-over a lower `versionCode` without uninstalling first.

---

## Archived Legacy Releases (`v1.x` – `v29.x`)

Before adopting this unified scheme, releases were numbered sequentially (`v1.0-b1` … `v29.0-b29`), which made it unclear which upstream `nac_unchained` release each APK matched.

- On GitHub Releases, `.github/scripts/archive_legacy_releases.py` runs automatically after publishing a release and **non-destructively** marks every pre-migration release as **`Pre-release`** with the title prefix **`[Archived / Alpha]`** and an archive notice banner (no tags or APK files are deleted).
- Inside the app, `AppUpdateChecker` **never** treats legacy tags (`v1.x`–`v29.x`) as newer than the unified scheme (`v2.1-beta.0-b30+`), while users still on legacy builds see `v2.1-beta.0-b30` as a valid upgrade.

---

## Kısa Özet (Türkçe)

- **Biçim:** `v<unchained_sürümü>-<kanal>.<ana_sürüm>-b<build>` (şu an: **`v2.1-beta.1-b32`**).
- **Tek kaynak:** Tüm sürüm ayarları yalnızca kök dizindeki **`version.properties`** dosyasından değiştirilir; Gradle ve GitHub Actions otomatik okur.
- **Eski sürümler:** `v1–v29` arası tüm eski sürümler silinmeden otomatik olarak GitHub üzerinde **`[Archived / Alpha]` (Pre-release)** olarak işaretlenir ve uygulama içi güncelleyici eski sürümleri hiçbir zaman yeni sürüm gibi göstermez.
