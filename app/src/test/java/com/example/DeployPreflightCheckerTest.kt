package com.example

import com.example.domain.ClusterTypeChoice
import com.example.domain.DeployPreflightChecker
import com.example.domain.FirmwareCompatibility
import com.example.domain.InstalledComponentInfo
import com.example.domain.LocalPackageInfo
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacDeviceInfo
import com.example.domain.PreInstallConfig
import com.example.domain.PreflightCode
import com.example.domain.VersionComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeployPreflightCheckerTest {

    private val validPackage = LocalPackageInfo(
        commitSha = "abc123",
        branch = "Nac_Unchained_v2.2",
        filePath = "/tmp/pkg.zip",
        sizeBytes = 1024L,
        sha256 = "sha",
        downloadedAtMillis = 1L,
        hasFrameworkFolder = true,
        integrityPassed = true,
        hasUninstallAll = true,
        hasReadme = true,
        hasLicense = true,
    )

    private val healthyDevice = NacDeviceInfo(
        isConnected = true,
        firmwareHint = "44.07.33.32",
        firmwareCompatibility = FirmwareCompatibility.TESTED_WAVE4,
        freeSpaceTemp = "120M",
        backupFolders = listOf("01_AA_AutoStart", "06_AA_Proxy_Cluster_Map"),
        hasRemoteUninstallAll = true,
        installedVersionHint = "Nac_Unchained_v2.2",
        installedComponents = listOf(
            InstalledComponentInfo("01_AA_AutoStart", ModuleInstallStatus.INSTALLED, hasBackup = true),
            InstalledComponentInfo("06_AA_Proxy_Cluster_Map", ModuleInstallStatus.INSTALLED, hasBackup = true),
        ),
    )

    @Test
    fun compareVersionToBaseline_handlesAllCases() {
        assertEquals(VersionComparison.OLDER_INSTALLED, DeployPreflightChecker.compareVersionToBaseline("v1.6"))
        assertEquals(VersionComparison.OLDER_INSTALLED, DeployPreflightChecker.compareVersionToBaseline("Nac_Unchained_v2.1"))
        assertEquals(VersionComparison.SAME, DeployPreflightChecker.compareVersionToBaseline("Nac_Unchained_v2.2"))
        assertEquals(VersionComparison.SAME, DeployPreflightChecker.compareVersionToBaseline("v2.2.0"))
        assertEquals(VersionComparison.NEWER_INSTALLED, DeployPreflightChecker.compareVersionToBaseline("v2.3"))
        assertEquals(VersionComparison.NEWER_INSTALLED, DeployPreflightChecker.compareVersionToBaseline("Nac_Unchained_v3.0"))
        assertEquals(VersionComparison.UNKNOWN, DeployPreflightChecker.compareVersionToBaseline(""))
        assertEquals(VersionComparison.UNKNOWN, DeployPreflightChecker.compareVersionToBaseline("unknown"))
    }

    @Test
    fun parseFreeSpaceToMb_parsesCommonUnits() {
        assertEquals(120.0, DeployPreflightChecker.parseFreeSpaceToMb("120M")!!, 0.01)
        assertEquals(1536.0, DeployPreflightChecker.parseFreeSpaceToMb("1.5G")!!, 0.01)
        assertEquals(0.5, DeployPreflightChecker.parseFreeSpaceToMb("512K")!!, 0.01)
        assertEquals(0.0, DeployPreflightChecker.parseFreeSpaceToMb("0")!!, 0.01)
        assertNull(DeployPreflightChecker.parseFreeSpaceToMb(""))
        assertNull(DeployPreflightChecker.parseFreeSpaceToMb("?"))
    }

    @Test
    fun evaluateDeployPreflight_blocksUnsafeConditions() {
        val result = DeployPreflightChecker.evaluateDeployPreflight(
            sshConnected = false,
            localPackage = validPackage.copy(integrityPassed = false, hasFrameworkFolder = false),
            deviceInfo = healthyDevice.copy(
                waveWarning = "Wave 2 detected!",
                firmwareCompatibility = FirmwareCompatibility.FORBIDDEN_WAVE2,
                installedVersionHint = "Nac_Unchained_v2.3",
                freeSpaceTemp = "2.5M",
            ),
            targetModuleIds = emptySet(),
            missingInstalledIds = emptyList(),
            knownModuleIds = setOf("01_AA_AutoStart", "06_AA_Proxy_Cluster_Map"),
            preInstallConfig = PreInstallConfig(),
            editableConfigFiles = emptyList(),
        )
        assertFalse(result.canProceed)
        val codes = result.blockers.map { it.code }.toSet()
        assertTrue(PreflightCode.NOT_CONNECTED in codes)
        assertTrue(PreflightCode.WAVE2_FORBIDDEN in codes)
        assertTrue(PreflightCode.PACKAGE_INTEGRITY_FAILED in codes)
        assertTrue(PreflightCode.PACKAGE_STRUCTURE_MISSING in codes)
        assertTrue(PreflightCode.NO_MODULES_SELECTED in codes)
        assertTrue(PreflightCode.DOWNGRADE_BLOCKED in codes)
        assertTrue(PreflightCode.LOW_TEMP_SPACE in codes)
    }

    @Test
    fun evaluateDeployPreflight_reportsWarningsAndAllowsProceeding() {
        val result = DeployPreflightChecker.evaluateDeployPreflight(
            sshConnected = true,
            localPackage = validPackage,
            deviceInfo = healthyDevice.copy(
                firmwareCompatibility = FirmwareCompatibility.UNVERIFIED_WAVE4,
                installedVersionHint = "v2.0",
                hasRemoteUninstallAll = false,
                installedComponents = listOf(
                    InstalledComponentInfo("01_AA_AutoStart", ModuleInstallStatus.INSTALLED, hasBackup = false),
                    InstalledComponentInfo("06_AA_Proxy_Cluster_Map", ModuleInstallStatus.INSTALLED, hasBackup = true),
                    InstalledComponentInfo("99_Legacy_Mod", ModuleInstallStatus.INSTALLED, hasBackup = true),
                ),
            ),
            targetModuleIds = setOf("06_AA_Proxy_Cluster_Map"),
            missingInstalledIds = listOf("01_AA_AutoStart"),
            knownModuleIds = setOf("01_AA_AutoStart", "06_AA_Proxy_Cluster_Map"),
            preInstallConfig = PreInstallConfig(clusterType = ClusterTypeChoice.ASK_DURING_INSTALL),
            editableConfigFiles = emptyList(),
        )
        assertTrue(result.canProceed)
        val warnCodes = result.warnings.map { it.code }.toSet()
        assertTrue(PreflightCode.UNVERIFIED_FIRMWARE in warnCodes)
        assertTrue(PreflightCode.MIXED_MODULES_RISK in warnCodes)
        assertTrue(PreflightCode.OLDER_VERSION_UPGRADE in warnCodes)
        assertTrue(PreflightCode.MISSING_BACKUPS in warnCodes)
        assertTrue(PreflightCode.LEGACY_MODULES_PRESENT in warnCodes)
        assertTrue(PreflightCode.MODULE06_OVERWRITE_RISK in warnCodes)
        assertTrue(PreflightCode.REMOTE_UNINSTALL_ALL_MISSING in warnCodes)
        assertTrue(PreflightCode.BACKUP_SAFETY_REMINDER in warnCodes)
    }

    @Test
    fun shouldWarnUninstallVersionMismatch_detectsLegacyAndNewerReleases() {
        assertFalse(DeployPreflightChecker.shouldWarnUninstallVersionMismatch(healthyDevice))
        assertTrue(
            DeployPreflightChecker.shouldWarnUninstallVersionMismatch(
                healthyDevice.copy(installedVersionHint = "v2.3", hasRemoteUninstallAll = true)
            )
        )
        assertTrue(
            DeployPreflightChecker.shouldWarnUninstallVersionMismatch(
                healthyDevice.copy(installedVersionHint = "v1.6", hasRemoteUninstallAll = false)
            )
        )
        assertTrue(
            DeployPreflightChecker.shouldWarnUninstallVersionMismatch(
                healthyDevice.copy(installedVersionHint = "", hasRemoteUninstallAll = false)
            )
        )
    }

    @Test
    fun evaluateDeployPreflight_blocksOutdatedLocalPackage() {
        val outdatedPackage = validPackage.copy(branch = "Nac_Unchained_v2.1")
        assertFalse(outdatedPackage.matchesVerifiedBaseline)
        assertFalse(outdatedPackage.isReadyForVerifiedDeploy)

        val result = DeployPreflightChecker.evaluateDeployPreflight(
            sshConnected = true,
            localPackage = outdatedPackage,
            deviceInfo = healthyDevice,
            targetModuleIds = setOf("01_AA_AutoStart"),
            missingInstalledIds = emptyList(),
            knownModuleIds = setOf("01_AA_AutoStart"),
            preInstallConfig = PreInstallConfig(),
            editableConfigFiles = emptyList(),
        )
        assertFalse(result.canProceed)
        assertTrue(PreflightCode.PACKAGE_OUTDATED in result.blockers.map { it.code })
    }
}
