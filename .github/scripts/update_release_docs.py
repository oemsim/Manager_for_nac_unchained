#!/usr/bin/env python3
"""Update README.md and Download_APK.md with the latest GitHub APK release info and links."""

import os
import re
import sys
from pathlib import Path
from urllib.parse import quote


def replace_block(content: str, marker: str, replacement: str) -> str:
    start = f"<!-- {marker}:START -->"
    end = f"<!-- {marker}:END -->"
    pattern = re.compile(rf"{re.escape(start)}.*?{re.escape(end)}", re.DOTALL)
    block = f"{start}\n{replacement}\n{end}"
    if pattern.search(content):
        return pattern.sub(lambda _: block, content, count=1)
    raise ValueError(f"Missing marker block {start} ... {end}")


def badge_escape(value: str) -> str:
    """Escape characters reserved by shields.io static badge paths."""
    return value.replace("-", "--").replace("_", "__").replace(" ", "%20")


def main() -> int:
    repo = os.environ["REPO"].strip()
    release_tag = os.environ["RELEASE_TAG"].strip()
    version_name = os.environ["VERSION_NAME"].strip()
    version_code = os.environ["VERSION_CODE"].strip()
    app_id = os.environ["APP_ID"].strip()
    upstream_tag = os.environ["UPSTREAM_TAG"].strip()
    apk_filename = os.environ["APK_FILENAME"].strip()
    apk_size = os.environ["APK_SIZE"].strip()
    apk_sha256 = os.environ["APK_SHA256"].strip()
    cert_sha256 = os.environ.get("CERT_SHA256", "").strip()
    build_kind = os.environ["BUILD_KIND"].strip()
    test_outcome = os.environ["TEST_OUTCOME"].strip()
    commit_sha = os.environ["COMMIT_SHA"].strip()
    release_date = os.environ["RELEASE_DATE"].strip()
    is_prerelease = os.environ.get("IS_PRERELEASE", "true").strip().lower() == "true"
    release_channel = os.environ.get("RELEASE_CHANNEL", "").strip().lower()
    manager_major = os.environ.get("MANAGER_MAJOR", "").strip()
    channel_label_env = os.environ.get("CHANNEL_LABEL", "").strip()

    root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(".")

    repo_url = f"https://github.com/{repo}"
    releases_url = f"{repo_url}/releases"
    versioning_url = f"{repo_url}/blob/main/VERSIONING.md"
    tag_encoded = quote(release_tag, safe="")
    apk_encoded = quote(apk_filename, safe="")
    release_url = f"{releases_url}/tag/{tag_encoded}"
    apk_url = f"{releases_url}/download/{tag_encoded}/{apk_encoded}"
    sha_filename = f"{apk_filename}.sha256"
    sha_url = f"{releases_url}/download/{tag_encoded}/{quote(sha_filename, safe='')}"
    commit_url = f"{repo_url}/commit/{commit_sha}"
    short_sha = commit_sha[:7]
    if channel_label_env:
        channel_label = f"{channel_label_env} (Pre-release)" if is_prerelease else f"{channel_label_env} (Active)"
    else:
        channel_label = "Pre-release (Testers)" if is_prerelease else "Release"

    badge_color = {
        "alpha": "lightgrey",
        "beta": "orange",
        "rc": "yellowgreen",
        "stable": "brightgreen",
    }.get(release_channel, "orange" if is_prerelease else "brightgreen")

    # Extract clean short label from upstream tag (e.g. Nac_Unchained_v2.1 -> v2.1)
    upstream_short = re.sub(r"^.*?([vV][0-9].*)$", r"\1", upstream_tag)
    if not upstream_short:
        upstream_short = upstream_tag

    version_display = (
        f"`v{version_name}` (`versionCode {version_code}`)"
        if f"-b{version_code}" not in version_name
        else f"`v{version_name}` (`versionCode {version_code}`)"
    )
    scheme_note = (
        f"upstream `{upstream_short}` · channel `{release_channel}` · major `{manager_major}` · build `{version_code}`"
        if release_channel and manager_major != ""
        else f"build `{version_code}`"
    )

    readme_path = root / "README.md"
    download_path = root / "Download_APK.md"

    # --- Update README.md ---
    readme = readme_path.read_text(encoding="utf-8")

    app_badge = (
        f"[![Latest APK](https://img.shields.io/badge/APK-{badge_escape(release_tag)}-{badge_color})]"
        f"({release_url})"
    )
    upstream_badge = (
        f"[![Aligned Release](https://img.shields.io/badge/nac__unchained-"
        f"{badge_escape(upstream_short)}-blue)](https://github.com/Omelnyk55/nac_unchained/releases)"
    )
    readme = replace_block(readme, "RELEASE_BADGES", f"{upstream_badge}\n{app_badge}")

    package_line = (
        f"- **App Package:** `{app_id}` (version `v{version_name}`, build `{version_code}`, "
        f"aligned with `{upstream_tag}`, updated `{release_date}`)."
    )
    readme = replace_block(readme, "APP_PACKAGE", package_line)

    readme_latest = "\n".join([
        f"**Latest Build:** [`{release_tag}`]({release_url}) ({channel_label}) — released `{release_date}` · commit [`{short_sha}`]({commit_url})",
        "",
        "| Field | Details |",
        "| :--- | :--- |",
        f"| **Direct Download** | [**`{apk_filename}`**]({apk_url}) ({apk_size}) |",
        f"| **APK File SHA-256** | [`{sha_filename}`]({sha_url}) · `{apk_sha256}` |",
        *(
            [f"| **Signing Cert SHA-256** | `{cert_sha256}` *(stays identical across updates)* |"]
            if cert_sha256 else []
        ),
        f"| **App Version** | {version_display} · `{app_id}` |",
        f"| **Version Scheme** | {scheme_note} · [VERSIONING.md]({versioning_url}) |",
        f"| **Aligned Upstream** | [`{upstream_tag}`](https://github.com/Omelnyk55/nac_unchained/releases/tag/{quote(upstream_tag, safe='')}) |",
        f"| **Build / Tests** | {build_kind} · Unit tests: `{test_outcome}` |",
        f"| **All Releases** | [{releases_url}]({releases_url}) *(legacy `v1–v29` archived as Alpha / Pre-release)* |",
    ])
    readme = replace_block(readme, "LATEST_RELEASE", readme_latest)
    readme_path.write_text(readme, encoding="utf-8")

    # --- Update Download_APK.md ---
    dl = download_path.read_text(encoding="utf-8")

    download_info = "\n".join([
        f"| Field | Latest Release (`{release_date}`) |",
        "| :--- | :--- |",
        f"| **Release Tag** | [**`{release_tag}`**]({release_url}) ({channel_label}) |",
        f"| **Direct APK Download** | [**`{apk_filename}`**]({apk_url}) ({apk_size}) |",
        f"| **SHA-256 File** | [**`{sha_filename}`**]({sha_url}) |",
        f"| **APK File SHA-256** | `{apk_sha256}` *(changes every build)* |",
        *(
            [f"| **Signing Cert SHA-256** | `{cert_sha256}` *(stays identical across updates)* |"]
            if cert_sha256 else []
        ),
        f"| **Version / Build** | {version_display} |",
        f"| **Version Scheme** | {scheme_note} · [VERSIONING.md]({versioning_url}) |",
        f"| **Package ID** | `{app_id}` |",
        f"| **Aligned `nac_unchained`** | [`{upstream_tag}`](https://github.com/Omelnyk55/nac_unchained/releases/tag/{quote(upstream_tag, safe='')}) |",
        f"| **Build / Tests** | {build_kind} · Unit tests: `{test_outcome}` |",
        f"| **Source Commit** | [`{short_sha}`]({commit_url}) |",
        f"| **All Releases** | [Browse all releases]({releases_url}) *(legacy `v1–v29` archived as Alpha / Pre-release)* |",
    ])
    dl = replace_block(dl, "DOWNLOAD_INFO", download_info)

    checksum_lines = [
        "- **Linux / macOS (file checksum):**",
        "  ```bash",
        f"  sha256sum {apk_filename}",
        "  ```",
        "- **Windows PowerShell (file checksum):**",
        "  ```powershell",
        f"  Get-FileHash .\\{apk_filename} -Algorithm SHA256",
        "  ```",
        "",
        f"Expected **APK File SHA-256** *(changes every build)*: `{apk_sha256}`",
    ]
    if cert_sha256:
        checksum_lines.extend([
            "",
            "- **Verify Signing Certificate (optional, Android SDK `apksigner`):**",
            "  ```bash",
            f"  apksigner verify --print-certs {apk_filename}",
            "  ```",
            f"Expected **Signing Cert SHA-256** *(must match across updates)*: `{cert_sha256}`",
        ])
    dl = replace_block(dl, "CHECKSUM_CMDS", "\n".join(checksum_lines))
    download_path.write_text(dl, encoding="utf-8")

    print(f"Updated README.md and Download_APK.md for {release_tag} ({apk_filename})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
