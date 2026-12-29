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
    private val safeRepoPartRegex = Regex("""^[A-Za-z0-9._-]+$""")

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
     * Returns true only when [remoteTag] represents a strictly newer version or build number
     * than [currentVersionName] / [currentVersionCode].
     */
    fun isNewerVersion(
        remoteTag: String,
        currentVersionName: String,
        currentVersionCode: Int,
    ): Boolean {
        val remote = parseVersion(remoteTag)
        val current = parseVersion(currentVersionName).copy(build = currentVersionCode)

        if (remote.parts.isNotEmpty() && current.parts.isNotEmpty()) {
            val maxLen = maxOf(remote.parts.size, current.parts.size)
            for (i in 0 until maxLen) {
                val r = remote.parts.getOrElse(i) { 0 }
                val c = current.parts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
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

    private data class ParsedVersion(
        val parts: List<Int>,
        val build: Int?,
    )

    private fun parseVersion(raw: String): ParsedVersion {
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
