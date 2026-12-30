#!/usr/bin/env python3
"""Safely archive legacy (pre-migration) GitHub Releases as pre-release / alpha.

- Never deletes any release, tag, or APK asset.
- Skips the current release and any release matching the unified scheme:
    v<upstream>-<alpha|beta|rc|stable>.<major>-b<build>
- Idempotent: releases already marked prerelease with [Archived / Alpha] and the
  archive notice marker are skipped without making extra API calls.
"""

import json
import os
import re
import sys
import urllib.error
import urllib.request

NEW_SCHEME_RE = re.compile(
    r"^v\d+(?:\.\d+)+-(?:alpha|beta|rc|stable)\.\d+-b\d+$",
    re.IGNORECASE,
)
ARCHIVE_PREFIX = "[Archived / Alpha]"
ARCHIVE_MARKER = "<!-- LEGACY_ARCHIVE_NOTICE -->"


def github_request(method: str, url: str, token: str, payload: dict | None = None):
    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {token}",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "nac-unchained-manager-release-archiver",
    }
    data = None
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=30) as resp:
        raw = resp.read().decode("utf-8")
        return json.loads(raw) if raw else None


def build_archive_banner(repo: str, current_tag: str) -> str:
    latest_url = f"https://github.com/{repo}/releases/latest"
    versioning_url = f"https://github.com/{repo}/blob/main/VERSIONING.md"
    return (
        f"{ARCHIVE_MARKER}\n"
        f"> **Archived Legacy Build (Alpha / Pre-release)**  \n"
        f"> This release uses the old numbering scheme and has been archived for reference only.  \n"
        f"> Please install the latest active build (**`{current_tag}`**) from "
        f"[Releases]({latest_url}). See [VERSIONING.md]({versioning_url}) for the new version format.\n\n"
        f"---\n\n"
    )


def main() -> int:
    repo = os.environ.get("REPO", "").strip()
    token = os.environ.get("GITHUB_TOKEN", "").strip()
    current_tag = os.environ.get("CURRENT_RELEASE_TAG", "").strip()
    dry_run = os.environ.get("DRY_RUN", "").strip().lower() in ("1", "true", "yes")

    if not repo or (not token and not dry_run):
        print("Missing REPO or GITHUB_TOKEN; skipping legacy release archiving.")
        return 0

    banner = build_archive_banner(repo, current_tag or "latest")
    archived_count = 0
    skipped_count = 0

    page = 1
    while True:
        url = f"https://api.github.com/repos/{repo}/releases?per_page=100&page={page}"
        try:
            releases = github_request("GET", url, token)
        except urllib.error.HTTPError as exc:
            print(f"::warning::Failed to list releases (page {page}): HTTP {exc.code}")
            return 0
        if not releases:
            break

        for rel in releases:
            tag = (rel.get("tag_name") or "").strip()
            rel_id = rel.get("id")
            if not tag or rel_id is None:
                continue
            if rel.get("draft"):
                skipped_count += 1
                continue
            if tag == current_tag or NEW_SCHEME_RE.match(tag):
                skipped_count += 1
                continue

            old_name = (rel.get("name") or tag).strip()
            old_body = rel.get("body") or ""
            is_pre = bool(rel.get("prerelease"))

            already_prefixed = old_name.startswith(ARCHIVE_PREFIX)
            already_noted = ARCHIVE_MARKER in old_body

            if is_pre and already_prefixed and already_noted:
                skipped_count += 1
                continue

            new_name = old_name if already_prefixed else f"{ARCHIVE_PREFIX} {old_name}"
            new_body = old_body if already_noted else banner + old_body

            if dry_run:
                print(f"[DRY RUN] Would archive legacy release {tag} -> {new_name}")
                archived_count += 1
                continue

            patch_url = f"https://api.github.com/repos/{repo}/releases/{rel_id}"
            payload = {
                "name": new_name,
                "body": new_body,
                "prerelease": True,
                "make_latest": "false",
            }
            try:
                github_request("PATCH", patch_url, token, payload)
                print(f"Archived legacy release: {tag} (marked as pre-release / alpha)")
                archived_count += 1
            except urllib.error.HTTPError as exc:
                print(f"::warning::Failed to archive release {tag}: HTTP {exc.code}")

        if len(releases) < 100:
            break
        page += 1

    print(
        f"Legacy release archiving complete: {archived_count} archived, {skipped_count} skipped."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
