package com.example.domain

enum class UpstreamCompatLevel {
    MATCHES_BASELINE,
    NEWER_MINOR_OR_COMMIT,
    MAJOR_OR_MODULE_CHANGE,
    NOT_CHECKED,
}

data class UpstreamCompatReport(
    val level: UpstreamCompatLevel,
    val baselineTag: String,
    val remoteTag: String,
    val remoteCommitShort: String,
    val addedModules: List<String>,
    val removedModules: List<String>,
    val tagChanged: Boolean,
    val commitChanged: Boolean,
    val headline: String,
    val findings: List<String>,
    val recommendation: String,
    val allowAutoInstall: Boolean = false,
)

/**
 * Pure read-only analyzer that compares a fetched GitHub [RepoSnapshot] against the pinned
 * [VerifiedBaseline.VERIFIED_RELEASE_TAG]. Never modifies or auto-installs upstream packages.
 */
object UpstreamCompatReporter {

    fun evaluate(snapshot: RepoSnapshot?): UpstreamCompatReport {
        val baseline = VerifiedBaseline.VERIFIED_RELEASE_TAG
        if (snapshot == null || snapshot.lastCheckedMillis <= 0L) {
            return UpstreamCompatReport(
                level = UpstreamCompatLevel.NOT_CHECKED,
                baselineTag = baseline,
                remoteTag = "",
                remoteCommitShort = "",
                addedModules = emptyList(),
                removedModules = emptyList(),
                tagChanged = false,
                commitChanged = false,
                headline = baseline,
                findings = emptyList(),
                recommendation = "CHECK_UPSTREAM",
            )
        }

        val remoteTag = snapshot.latestRelease?.tagName?.trim().orEmpty()
        val remoteShort = snapshot.latestCommitSha.trim().take(7)
        val tagChanged = remoteTag.isNotBlank() && !VerifiedBaseline.matchesVerifiedTag(remoteTag)
        val commitChanged = snapshot.baselineCommitSha.isNotBlank() &&
            snapshot.latestCommitSha.isNotBlank() &&
            snapshot.baselineCommitSha != snapshot.latestCommitSha
        val added = snapshot.upstreamNewModuleIds.sorted()
        val removed = snapshot.upstreamRemovedModuleIds.sorted()

        val hasModuleDelta = added.isNotEmpty() || removed.isNotEmpty()
        val majorChanged = tagChanged && isMajorChange(baseline, remoteTag)

        val level = when {
            hasModuleDelta || majorChanged -> UpstreamCompatLevel.MAJOR_OR_MODULE_CHANGE
            tagChanged || commitChanged -> UpstreamCompatLevel.NEWER_MINOR_OR_COMMIT
            else -> UpstreamCompatLevel.MATCHES_BASELINE
        }

        val findings = buildList {
            if (tagChanged) {
                add("Tag: $baseline → $remoteTag")
            } else if (remoteTag.isNotBlank()) {
                add("Tag: $remoteTag (= $baseline)")
            }
            if (commitChanged) {
                add("Commit: ${snapshot.baselineCommitSha.take(7)} → $remoteShort")
            }
            if (added.isNotEmpty()) {
                add("+ ${added.joinToString(", ")}")
            }
            if (removed.isNotEmpty()) {
                add("- ${removed.joinToString(", ")}")
            }
            if (snapshot.latestRelease?.name?.isNotBlank() == true && tagChanged) {
                add(snapshot.latestRelease.name)
            }
        }

        val recommendation = when (level) {
            UpstreamCompatLevel.MATCHES_BASELINE -> "SAFE_BASELINE"
            UpstreamCompatLevel.NEWER_MINOR_OR_COMMIT -> "REVIEW_RELEASE_ONLY"
            UpstreamCompatLevel.MAJOR_OR_MODULE_CHANGE -> "WAIT_FOR_MANAGER_UPDATE"
            UpstreamCompatLevel.NOT_CHECKED -> "CHECK_UPSTREAM"
        }

        val headline = when {
            tagChanged -> remoteTag
            remoteTag.isNotBlank() -> remoteTag
            remoteShort.isNotBlank() -> remoteShort
            else -> baseline
        }

        return UpstreamCompatReport(
            level = level,
            baselineTag = baseline,
            remoteTag = remoteTag,
            remoteCommitShort = remoteShort,
            addedModules = added,
            removedModules = removed,
            tagChanged = tagChanged,
            commitChanged = commitChanged,
            headline = headline,
            findings = findings,
            recommendation = recommendation,
            allowAutoInstall = false,
        )
    }

    private fun extractMajor(tag: String): Int? {
        val m = Regex("""(?i)v?(\d+)(?:\.\d+)+""").find(tag.trim()) ?: return null
        return m.groupValues[1].toIntOrNull()
    }

    private fun isMajorChange(baselineTag: String, remoteTag: String): Boolean {
        val b = extractMajor(baselineTag) ?: return false
        val r = extractMajor(remoteTag) ?: return false
        return r != b
    }
}
