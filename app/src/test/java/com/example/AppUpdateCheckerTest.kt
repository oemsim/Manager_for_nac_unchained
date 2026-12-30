package com.example

import com.example.domain.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun parseOwnerRepo_validInputs() {
        assertEquals("myuser" to "nac-manager", AppUpdateChecker.parseOwnerRepo("myuser/nac-manager"))
        assertEquals(
            "myuser" to "nac-manager",
            AppUpdateChecker.parseOwnerRepo("https://github.com/myuser/nac-manager"),
        )
        assertEquals(
            "myuser" to "nac-manager",
            AppUpdateChecker.parseOwnerRepo("https://github.com/myuser/nac-manager.git"),
        )
        assertEquals(
            "myuser" to "nac-manager",
            AppUpdateChecker.parseOwnerRepo("  https://github.com/myuser/nac-manager/releases  "),
        )
    }

    @Test
    fun parseOwnerRepo_rejectsInvalidOrNonGitHubInputs() {
        assertNull(AppUpdateChecker.parseOwnerRepo(""))
        assertNull(AppUpdateChecker.parseOwnerRepo("only-one-segment"))
        assertNull(AppUpdateChecker.parseOwnerRepo("https://gitlab.com/user/repo"))
        assertNull(AppUpdateChecker.parseOwnerRepo("https://evil.com/user/repo"))
        assertNull(AppUpdateChecker.parseOwnerRepo("../evil"))
        assertNull(AppUpdateChecker.parseOwnerRepo("user/.."))
    }

    @Test
    fun isNewerVersion_comparesVersionPartsAndBuildNumber() {
        assertTrue(AppUpdateChecker.isNewerVersion("v24.0-b24", "23.0", 23))
        assertTrue(AppUpdateChecker.isNewerVersion("v23.0-b24", "23.0", 23))
        assertTrue(AppUpdateChecker.isNewerVersion("v23.1", "23.0", 23))
        assertTrue(AppUpdateChecker.isNewerVersion("v23.0.1", "23.0", 23))
        assertTrue(AppUpdateChecker.isNewerVersion("v24", "23.0", 23))
        assertTrue(AppUpdateChecker.isNewerVersion("build-25", "23.0", 23))

        assertFalse(AppUpdateChecker.isNewerVersion("v23.0-b23", "23.0", 23))
        assertFalse(AppUpdateChecker.isNewerVersion("v23.0", "23.0", 23))
        assertFalse(AppUpdateChecker.isNewerVersion("v22.9-b25", "23.0", 23))
        assertFalse(AppUpdateChecker.isNewerVersion("v23.0-test", "23.0", 23))
        assertFalse(AppUpdateChecker.isNewerVersion("v23.0-b22", "23.0", 23))
    }

    @Test
    fun isNewerVersion_supportsUnifiedSchemeAndIgnoresArchivedLegacyTags() {
        // Same upstream/major/channel -> build number decides
        assertTrue(AppUpdateChecker.isNewerVersion("v2.1-beta.0-b31", "2.1-beta.0-b30", 30))
        assertFalse(AppUpdateChecker.isNewerVersion("v2.1-beta.0-b30", "2.1-beta.0-b30", 30))
        assertFalse(AppUpdateChecker.isNewerVersion("v2.1-beta.0-b29", "2.1-beta.0-b30", 30))

        // Channel promotion: alpha < beta < rc < stable
        assertFalse(AppUpdateChecker.isNewerVersion("v2.1-alpha.0-b35", "2.1-beta.0-b30", 30))
        assertTrue(AppUpdateChecker.isNewerVersion("v2.1-rc.0-b30", "2.1-beta.0-b30", 30))
        assertTrue(AppUpdateChecker.isNewerVersion("v2.1-stable.0-b30", "2.1-rc.0-b30", 30))

        // Manager major version & upstream version bumps
        assertTrue(AppUpdateChecker.isNewerVersion("v2.1-beta.1-b1", "2.1-beta.0-b30", 30))
        assertTrue(AppUpdateChecker.isNewerVersion("v2.2-alpha.0-b1", "2.1-stable.1-b99", 99))

        // Archived legacy tags must NEVER look newer than the new scheme
        assertFalse(AppUpdateChecker.isNewerVersion("v29.0-b29", "2.1-beta.0-b30", 30))
        assertFalse(AppUpdateChecker.isNewerVersion("v26.0-b26", "2.1-beta.0-b30", 30))
        assertFalse(AppUpdateChecker.isNewerVersion("v100.0", "2.1-beta.0-b30", 30))

        // Users still on legacy builds see the unified scheme as an upgrade
        assertTrue(AppUpdateChecker.isNewerVersion("v2.1-beta.0-b30", "29.0", 29))

        // Legacy detection helper
        assertTrue(AppUpdateChecker.isLegacyVersionTag("v26.0-b26"))
        assertTrue(AppUpdateChecker.isLegacyVersionTag("v29.0-b29"))
        assertFalse(AppUpdateChecker.isLegacyVersionTag("v2.1-beta.0-b30"))
        assertFalse(AppUpdateChecker.isLegacyVersionTag("v2.1-alpha.0-b1"))
        assertFalse(AppUpdateChecker.isLegacyVersionTag("v2.2-stable.1-b45"))
    }

    @Test
    fun isSafeGitHubUrl_allowsOnlyHttpsGitHubHosts() {
        assertTrue(AppUpdateChecker.isSafeGitHubUrl("https://github.com/u/r/releases/download/v24.0/app.apk"))
        assertTrue(AppUpdateChecker.isSafeGitHubUrl("https://objects.githubusercontent.com/assets/app.apk"))
        assertTrue(AppUpdateChecker.isSafeGitHubUrl("https://release-assets.githubusercontent.com/assets/app.apk"))

        assertFalse(AppUpdateChecker.isSafeGitHubUrl("http://github.com/u/r/releases/tag/v24.0"))
        assertFalse(AppUpdateChecker.isSafeGitHubUrl("https://evil.com/github.com/app.apk"))
        assertFalse(AppUpdateChecker.isSafeGitHubUrl("https://github.com.evil.com/app.apk"))
        assertFalse(AppUpdateChecker.isSafeGitHubUrl(""))
    }

    @Test
    fun formatFileSizeMb_formatsPositivelyAndHandlesNull() {
        assertEquals("", AppUpdateChecker.formatFileSizeMb(null))
        assertEquals("", AppUpdateChecker.formatFileSizeMb(0L))
        assertTrue(AppUpdateChecker.formatFileSizeMb(5L * 1024L * 1024L).contains("5"))
    }
}
