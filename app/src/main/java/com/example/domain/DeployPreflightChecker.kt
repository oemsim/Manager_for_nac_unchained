package com.example.domain

enum class VersionComparison {
    SAME,
    OLDER_INSTALLED,
    NEWER_INSTALLED,
    UNKNOWN,
}

enum class PreflightSeverity {
    BLOCKER,
    WARNING,
}

enum class PreflightCode {
    // Blocking conditions — execution MUST stop when any of these are present
    NOT_CONNECTED,
    WAVE2_FORBIDDEN,
    PACKAGE_MISSING,
    PACKAGE_INTEGRITY_FAILED,
    PACKAGE_STRUCTURE_MISSING,
    PACKAGE_OUTDATED,
    NO_MODULES_SELECTED,
    DOWNGRADE_BLOCKED,
    LOW_TEMP_SPACE,

    // Non-blocking warnings shown prominently in final confirmation
    UNVERIFIED_FIRMWARE,
    UNKNOWN_FIRMWARE,
    MIXED_MODULES_RISK,
    OLDER_VERSION_UPGRADE,
    MISSING_BACKUPS,
    LEGACY_MODULES_PRESENT,
    MODULE06_OVERWRITE_RISK,
    REMOTE_UNINSTALL_ALL_MISSING,
    BACKUP_SAFETY_REMINDER,
}

data class PreflightItem(
    val code: PreflightCode,
    val severity: PreflightSeverity,
)

data class DeployPreflightResult(
    val items: List<PreflightItem>,
    val versionComparison: VersionComparison,
    val targetCount: Int,
    val overrideCount: Int,
    val backupCount: Int,
    val missingInstalledIds: List<String>,
) {
    val blockers: List<PreflightItem>
        get() = items.filter { it.severity == PreflightSeverity.BLOCKER }

    val warnings: List<PreflightItem>
        get() = items.filter { it.severity == PreflightSeverity.WARNING }

    val canProceed: Boolean
        get() = blockers.isEmpty()
}

object DeployPreflightChecker {
    private const val MIN_FREE_TEMP_MB = 5.0
    private val VERSION_REGEX = Regex("""(?i)v?(\d+)(?:\.(\d+))?(?:\.(\d+))?""")
    private val FREE_SPACE_REGEX = Regex("""^\s*([0-9]+(?:[.,][0-9]+)?)\s*([KMGTP]?)i?B?\s*$""", RegexOption.IGNORE_CASE)

    fun parseVersionTriple(raw: String): Triple<Int, Int, Int>? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val match = VERSION_REGEX.find(clean) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    fun compareVersionToBaseline(
        rawHint: String,
        baselineTag: String = VerifiedBaseline.VERIFIED_RELEASE_TAG,
    ): VersionComparison {
        val clean = rawHint.trim()
        if (clean.isBlank()) return VersionComparison.UNKNOWN
        if (baselineTag == VerifiedBaseline.VERIFIED_RELEASE_TAG && VerifiedBaseline.matchesVerifiedTag(clean)) {
            return VersionComparison.SAME
        }
        val installed = parseVersionTriple(clean) ?: return VersionComparison.UNKNOWN
        val baseline = parseVersionTriple(baselineTag) ?: return VersionComparison.UNKNOWN
        return when {
            installed.first != baseline.first ->
                if (installed.first < baseline.first) VersionComparison.OLDER_INSTALLED else VersionComparison.NEWER_INSTALLED
            installed.second != baseline.second ->
                if (installed.second < baseline.second) VersionComparison.OLDER_INSTALLED else VersionComparison.NEWER_INSTALLED
            installed.third != baseline.third ->
                if (installed.third < baseline.third) VersionComparison.OLDER_INSTALLED else VersionComparison.NEWER_INSTALLED
            else -> VersionComparison.SAME
        }
    }

    fun isOlderThanVerifiedBaseline(rawHint: String): Boolean =
        compareVersionToBaseline(rawHint) == VersionComparison.OLDER_INSTALLED

    fun parseFreeSpaceToMb(raw: String): Double? {
        val match = FREE_SPACE_REGEX.matchEntire(raw) ?: return null
        val number = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].uppercase()
        return when (unit) {
            "T" -> number * 1024.0 * 1024.0
            "G" -> number * 1024.0
            "M" -> number
            "K" -> number / 1024.0
            "" -> if (number == 0.0) 0.0 else null
            else -> null
        }
    }

    fun shouldWarnUninstallVersionMismatch(deviceInfo: NacDeviceInfo): Boolean {
        if (deviceInfo.installedComponents.isEmpty() && !deviceInfo.hasFrameworkService) return false
        if (deviceInfo.hasRemoteUninstallAll) {
            return compareVersionToBaseline(deviceInfo.installedVersionHint) == VersionComparison.NEWER_INSTALLED
        }
        val cmp = compareVersionToBaseline(deviceInfo.installedVersionHint)
        return cmp != VersionComparison.SAME
    }

    fun evaluateDeployPreflight(
        sshConnected: Boolean,
        localPackage: LocalPackageInfo?,
        deviceInfo: NacDeviceInfo,
        targetModuleIds: Set<String>,
        missingInstalledIds: List<String>,
        knownModuleIds: Set<String>,
        preInstallConfig: PreInstallConfig,
        editableConfigFiles: List<EditableConfigFile>,
    ): DeployPreflightResult {
        val items = mutableListOf<PreflightItem>()
        val versionCmp = compareVersionToBaseline(deviceInfo.installedVersionHint)

        // --- BLOCKERS ---
        if (!sshConnected) {
            items.add(PreflightItem(PreflightCode.NOT_CONNECTED, PreflightSeverity.BLOCKER))
        }
        if (deviceInfo.waveWarning != null || deviceInfo.firmwareCompatibility == FirmwareCompatibility.FORBIDDEN_WAVE2) {
            items.add(PreflightItem(PreflightCode.WAVE2_FORBIDDEN, PreflightSeverity.BLOCKER))
        }
        if (localPackage == null) {
            items.add(PreflightItem(PreflightCode.PACKAGE_MISSING, PreflightSeverity.BLOCKER))
        } else {
            if (!localPackage.integrityPassed) {
                items.add(PreflightItem(PreflightCode.PACKAGE_INTEGRITY_FAILED, PreflightSeverity.BLOCKER))
            }
            if (!localPackage.hasFrameworkFolder || !localPackage.hasUninstallAll) {
                items.add(PreflightItem(PreflightCode.PACKAGE_STRUCTURE_MISSING, PreflightSeverity.BLOCKER))
            }
            if (!localPackage.matchesVerifiedBaseline) {
                items.add(PreflightItem(PreflightCode.PACKAGE_OUTDATED, PreflightSeverity.BLOCKER))
            }
        }
        if (targetModuleIds.isEmpty()) {
            items.add(PreflightItem(PreflightCode.NO_MODULES_SELECTED, PreflightSeverity.BLOCKER))
        }
        if (versionCmp == VersionComparison.NEWER_INSTALLED) {
            items.add(PreflightItem(PreflightCode.DOWNGRADE_BLOCKED, PreflightSeverity.BLOCKER))
        }
        val freeMb = parseFreeSpaceToMb(deviceInfo.freeSpaceTemp)
        if (freeMb != null && freeMb < MIN_FREE_TEMP_MB) {
            items.add(PreflightItem(PreflightCode.LOW_TEMP_SPACE, PreflightSeverity.BLOCKER))
        }

        val targetPrefixes = targetModuleIds.mapNotNull { id ->
            modulePrefixOf(id).takeIf { it.isNotBlank() }
        }.toSet()
        val visibleFiles = editableConfigFiles.filter { it.matchesSelectedPrefixes(targetPrefixes) }
        val overrideCount = preInstallConfig.overrideCountForFiles(visibleFiles)

        // --- WARNINGS ---
        when (deviceInfo.firmwareCompatibility) {
            FirmwareCompatibility.UNVERIFIED_WAVE4 ->
                items.add(PreflightItem(PreflightCode.UNVERIFIED_FIRMWARE, PreflightSeverity.WARNING))
            FirmwareCompatibility.UNKNOWN ->
                if (sshConnected) {
                    items.add(PreflightItem(PreflightCode.UNKNOWN_FIRMWARE, PreflightSeverity.WARNING))
                }
            else -> Unit
        }
        if (missingInstalledIds.isNotEmpty()) {
            items.add(PreflightItem(PreflightCode.MIXED_MODULES_RISK, PreflightSeverity.WARNING))
        }
        if (versionCmp == VersionComparison.OLDER_INSTALLED) {
            items.add(PreflightItem(PreflightCode.OLDER_VERSION_UPGRADE, PreflightSeverity.WARNING))
        }
        if (deviceInfo.installedComponents.any { !it.hasBackup }) {
            items.add(PreflightItem(PreflightCode.MISSING_BACKUPS, PreflightSeverity.WARNING))
        }
        if (knownModuleIds.isNotEmpty() && deviceInfo.installedComponents.any { it.id !in knownModuleIds }) {
            items.add(PreflightItem(PreflightCode.LEGACY_MODULES_PRESENT, PreflightSeverity.WARNING))
        }
        val isModule06Installed = deviceInfo.installedComponents.any { it.id.startsWith("06_") || it.id == "06" }
        if (
            "06" in targetPrefixes &&
            isModule06Installed &&
            preInstallConfig.clusterType != ClusterTypeChoice.KEEP_EXISTING
        ) {
            items.add(PreflightItem(PreflightCode.MODULE06_OVERWRITE_RISK, PreflightSeverity.WARNING))
        }
        if (deviceInfo.installedComponents.isNotEmpty() && !deviceInfo.hasRemoteUninstallAll) {
            items.add(PreflightItem(PreflightCode.REMOTE_UNINSTALL_ALL_MISSING, PreflightSeverity.WARNING))
        }
        items.add(PreflightItem(PreflightCode.BACKUP_SAFETY_REMINDER, PreflightSeverity.WARNING))

        return DeployPreflightResult(
            items = items,
            versionComparison = versionCmp,
            targetCount = targetModuleIds.size,
            overrideCount = overrideCount,
            backupCount = deviceInfo.backupFolders.size,
            missingInstalledIds = missingInstalledIds,
        )
    }
}
