package com.example.domain

import java.net.URI

data class AppUpdateInfo(
    val tagName: String,
    val releaseTitle: String,
    val notes: String,
    val releasePageUrl: String,
    val downloadUrl: String,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null,
    val isPrerelease: Boolean = false,
    val publishedAt: String = "",
)

object AppUpdateChecker {
    private val buildRegex = Regex("""(?i)(?:^|[^a-z0-9])b(?:uild)?[-_\s]?(\d+)\b""")
    private val versionRegex = Regex("""(?i)v?(\d+(?:\.\d+)+)""")
    private val singleMajorRegex = Regex("""(?i)^v(\d+)(?:[-_]|$)""")
    private val newSchemeRegex = Regex(
        """(?i)^v?(\d+(?:\.\d+)+)-(alpha|beta|rc|stable)\.(\d+)(?:[-.+]b?(\d+))?$"""
    )
    private val safeRepoPartRegex = Regex("""^[A-Za-z0-9._-]+$""")

    private val channelRank = mapOf(
        "alpha" to 0,
        "beta" to 1,
        "rc" to 2,
        "stable" to 3,
    )

    /**
     * Parses either `owner/repo` or `https://github.com/owner/repo(.git)` safely.
     */
    fun parseOwnerRepo(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        val pathPart = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            if (!uri.host.equals("github.com", ignoreCase = true)) return null
            uri.path.orEmpty()
        } else {
            trimmed
        }

        val segments = pathPart.trim('/').split('/').filter { it.isNotBlank() }
        if (segments.size < 2) return null

        val owner = segments[0].trim()
        val repo = segments[1].trim().removeSuffix(".git")
        if (!safeRepoPartRegex.matches(owner) || !safeRepoPartRegex.matches(repo)) return null
        if (owner == "." || owner == ".." || repo == "." || repo == "..") return null
        return owner to repo
    }

    /**
     * Returns true when [tag] belongs to the archived pre-migration scheme (e.g. `v26.0-b26`, `v29.0-b29`)
     * rather than the unified `<upstream>-<channel>.<major>-b<build>` scheme (e.g. `v2.1-beta.0-b30`).
     */
    fun isLegacyVersionTag(tag: String): Boolean {
        return !newSchemeRegex.matches(tag.trim())
    }

    /**
     * Returns true only when [remoteTag] represents a strictly newer version or build number
     * than [currentVersionName] / [currentVersionCode].
     *
     * Rules:
     * - New scheme (`v2.1-beta.0-b30`) vs legacy archived tag (`v26.0-b26`..`v29.0-b29`) -> always `false`.
     * - Legacy current vs new scheme remote -> always `true` (smooth migration path).
     * - New scheme vs new scheme -> compares upstream version, manager major, channel rank
     *   (`alpha < beta < rc < stable`), then build number.
     * - Legacy vs legacy -> compares numeric version parts, then build number.
     */
    fun isNewerVersion(
        remoteTag: String,
        currentVersionName: String,
        currentVersionCode: Int,
    ): Boolean {
        val remoteNew = parseNewScheme(remoteTag)
        val currentNew = parseNewScheme(currentVersionName)?.let {
            it.copy(build = it.build ?: currentVersionCode)
        }

        if (currentNew != null && remoteNew == null) {
            // Never treat archived legacy tags (v26.0-b26, v29.0-b29, etc.) as newer.
            return false
        }
        if (currentNew == null && remoteNew != null) {
            // Allow users on legacy builds to upgrade seamlessly to the new scheme.
            return true
        }
        if (currentNew != null && remoteNew != null) {
            val upstreamCmp = comparePartLists(remoteNew.upstreamParts, currentNew.upstreamParts)
            if (upstreamCmp != 0) return upstreamCmp > 0
            if (remoteNew.managerMajor != currentNew.managerMajor) {
                return remoteNew.managerMajor > currentNew.managerMajor
            }
            if (remoteNew.channelOrder != currentNew.channelOrder) {
                return remoteNew.channelOrder > currentNew.channelOrder
            }
            val remoteBuild = remoteNew.build
            if (remoteBuild != null) {
                return remoteBuild > (currentNew.build ?: currentVersionCode)
            }
            return false
        }

        val remote = parseLegacyVersion(remoteTag)
        val current = parseLegacyVersion(currentVersionName).copy(build = currentVersionCode)

        if (remote.parts.isNotEmpty() && current.parts.isNotEmpty()) {
            val partCmp = comparePartLists(remote.parts, current.parts)
            if (partCmp != 0) return partCmp > 0
            if (remote.build != null) {
                return remote.build > currentVersionCode
            }
            return false
        }

        if (remote.build != null) {
            return remote.build > currentVersionCode
        }
        return false
    }

    /**
     * Allows only HTTPS URLs pointing to github.com or *.githubusercontent.com.
     */
    fun isSafeGitHubUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "github.com" ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    fun formatFileSizeMb(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.1f MB", mb)
    }

    private fun comparePartLists(a: List<Int>, b: List<Int>): Int {
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private data class NewSchemeVersion(
        val upstreamParts: List<Int>,
        val channelOrder: Int,
        val managerMajor: Int,
        val build: Int?,
    )

    private fun parseNewScheme(raw: String): NewSchemeVersion? {
        val match = newSchemeRegex.matchEntire(raw.trim()) ?: return null
        val upstreamParts = match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }
        if (upstreamParts.isEmpty()) return null
        val channel = match.groupValues[2].lowercase()
        val channelOrder = channelRank[channel] ?: return null
        val managerMajor = match.groupValues[3].toIntOrNull() ?: return null
        val build = match.groupValues[4].takeIf { it.isNotBlank() }?.toIntOrNull()
        return NewSchemeVersion(
            upstreamParts = upstreamParts,
            channelOrder = channelOrder,
            managerMajor = managerMajor,
            build = build,
        )
    }

    private data class ParsedVersion(
        val parts: List<Int>,
        val build: Int?,
    )

    private fun parseLegacyVersion(raw: String): ParsedVersion {
        val clean = raw.trim()
        val versionMatch = versionRegex.find(clean)
        val parts = if (versionMatch != null) {
            versionMatch.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }
        } else {
            val major = singleMajorRegex.find(clean)?.groupValues?.get(1)?.toIntOrNull()
            if (major != null) listOf(major) else emptyList()
        }
        val build = buildRegex.find(clean)?.groupValues?.get(1)?.toIntOrNull()
        return ParsedVersion(parts = parts, build = build)
    }
}
