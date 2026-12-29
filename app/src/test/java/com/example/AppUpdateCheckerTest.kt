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
