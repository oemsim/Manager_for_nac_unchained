package com.example

import com.example.domain.RepoRelease
import com.example.domain.RepoSnapshot
import com.example.domain.UpstreamCompatLevel
import com.example.domain.UpstreamCompatReporter
import com.example.domain.VerifiedBaseline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpstreamCompatReporterTest {

    private fun baseSnapshot(
        tag: String = VerifiedBaseline.VERIFIED_RELEASE_TAG,
        commit: String = "abcdef1234567890",
        baselineCommit: String = "abcdef1234567890",
        added: List<String> = emptyList(),
        removed: List<String> = emptyList(),
        checkedMillis: Long = 1000L,
    ) = RepoSnapshot(
        owner = "Omelnyk55",
        repo = "nac_unchained",
        branch = "main",
        description = "",
        stars = 100,
        openIssues = 0,
        licenseName = "PolyForm",
        latestCommitSha = commit,
        latestCommitMessage = "update",
        latestCommitDate = "2026-12-30",
        htmlUrl = VerifiedBaseline.REPO_URL,
        lastCheckedMillis = checkedMillis,
        baselineCommitSha = baselineCommit,
        upstreamNewModuleIds = added,
        upstreamRemovedModuleIds = removed,
        latestRelease = RepoRelease(
            tagName = tag,
            name = tag,
            body = "",
            htmlUrl = VerifiedBaseline.RELEASES_URL,
            publishedAt = "2026-12-30",
        ),
    )

    @Test
    fun matchesBaseline_returnsSafeWithoutAutoInstall() {
        val report = UpstreamCompatReporter.evaluate(baseSnapshot())
        assertEquals(UpstreamCompatLevel.MATCHES_BASELINE, report.level)
        assertFalse(report.tagChanged)
        assertFalse(report.allowAutoInstall)
    }

    @Test
    fun newerMinorTag_returnsReviewOnly() {
        val report = UpstreamCompatReporter.evaluate(baseSnapshot(tag = "Nac_Unchained_v2.2"))
        assertEquals(UpstreamCompatLevel.NEWER_MINOR_OR_COMMIT, report.level)
        assertTrue(report.tagChanged)
        assertEquals("REVIEW_RELEASE_ONLY", report.recommendation)
        assertFalse(report.allowAutoInstall)
    }

    @Test
    fun newModuleOrMajorBump_returnsWaitForManagerUpdate() {
        val modReport = UpstreamCompatReporter.evaluate(
            baseSnapshot(added = listOf("11_New_Feature"))
        )
        assertEquals(UpstreamCompatLevel.MAJOR_OR_MODULE_CHANGE, modReport.level)
        assertEquals("WAIT_FOR_MANAGER_UPDATE", modReport.recommendation)
        assertTrue(modReport.findings.any { it.contains("11_New_Feature") })

        val majorReport = UpstreamCompatReporter.evaluate(
            baseSnapshot(tag = "Nac_Unchained_v3.0")
        )
        assertEquals(UpstreamCompatLevel.MAJOR_OR_MODULE_CHANGE, majorReport.level)
        assertFalse(majorReport.allowAutoInstall)
    }

    @Test
    fun nullSnapshot_returnsNotChecked() {
        val report = UpstreamCompatReporter.evaluate(null)
        assertEquals(UpstreamCompatLevel.NOT_CHECKED, report.level)
    }
}
