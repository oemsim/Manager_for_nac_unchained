package com.example.domain

import java.util.Locale

enum class AppLanguage(val code: String, val nativeLabel: String) {
    SYSTEM("system", "Auto"),
    TR("tr", "Türkçe"),
    EN("en", "English"),
    FR("fr", "Français"),
    RU("ru", "Русский");

    fun resolve(): AppLanguage {
        if (this != SYSTEM) return this
        return when (Locale.getDefault().language.lowercase(Locale.ROOT)) {
            "tr" -> TR
            "fr" -> FR
            "ru" -> RU
            "en" -> EN
            else -> EN
        }
    }
}

enum class ThemeMode(val label: String) {
    DARK("Karanlık"),
    LIGHT("Aydınlık"),
    SYSTEM("Sistem"),
}

enum class ModuleInstallStatus {
    UNKNOWN,
    NOT_INSTALLED,
    INSTALLED,
    DISABLED,
}

enum class ModuleCategory(val label: String) {
    PROJECTION("Android Auto / CarPlay"),
    CLUSTER("Hayalet Ekran"),
    CAMERA("Kamera"),
    PERFORMANCE("Performans"),
    OTHER("Diğer"),
}

data class NacModule(
    val id: String,               // e.g. "01_AA_AutoStart"
    val numberPrefix: String,     // e.g. "01"
    val displayName: String,
    val description: String,
    val category: ModuleCategory,
    val isDeprecated: Boolean = false,
    val isFromLiveRepo: Boolean = false,
    val isNewInRepo: Boolean = false,
    val installStatus: ModuleInstallStatus = ModuleInstallStatus.UNKNOWN,
    val sha: String = "",
    val htmlUrl: String = "",
    val hasCheckCleanScript: Boolean = false,
    val selectedForAction: Boolean = false,
)

data class RepoCommit(
    val sha: String,
    val shortSha: String,
    val message: String,
    val author: String,
    val dateIso: String,
    val htmlUrl: String,
)

data class RepoRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkAssetUrl: String? = null,
    val apkAssetName: String? = null,
)

enum class FirmwareCompatibility {
    UNKNOWN,
    TESTED_WAVE4,
    UNVERIFIED_WAVE4,
    FORBIDDEN_WAVE2,
}

enum class UpdateAdvisory {
    NOT_CHECKED,
    MATCHES_BASELINE,
    UPSTREAM_HAS_CHANGES,
}

data class FileIntegrityEntry(
    val relativePath: String,
    val sizeBytes: Long,
    val md5: String,
)

data class PackageIntegrityReport(
    val passed: Boolean,
    val archiveSha256: String,
    val archiveMd5: String,
    val totalFiles: Int,
    val totalBytes: Long,
    val hasFrameworkDir: Boolean,
    val hasInstallAll: Boolean,
    val hasUninstallAll: Boolean,
    val hasReadme: Boolean,
    val hasLicense: Boolean,
    val foundModulePrefixes: List<String>,
    val zeroByteFiles: List<String>,
    val issues: List<String>,
    val fileManifest: List<FileIntegrityEntry> = emptyList(),
)

data class RemoteVerificationReport(
    val passed: Boolean,
    val totalChecked: Int,
    val matchedCount: Int,
    val missingFiles: List<String>,
    val sizeMismatches: List<String>,
    val md5Mismatches: List<String>,
    val usedFallbackWarning: String? = null,
    val checkedAtMillis: Long = System.currentTimeMillis(),
)

enum class NacNoticeLevel {
    INFO,
    WARNING,
    ERROR,
    INSTRUCTION,
}

data class NacNotice(
    val level: NacNoticeLevel,
    val text: String,
)

data class RepoSnapshot(
    val owner: String,
    val repo: String,
    val branch: String,
    val description: String,
    val stars: Int,
    val openIssues: Int,
    val licenseName: String,
    val latestCommitSha: String,
    val latestCommitMessage: String,
    val latestCommitDate: String,
    val htmlUrl: String,
    val lastCheckedMillis: Long,
    val baselineCommitSha: String = "",
    val upstreamNewModuleIds: List<String> = emptyList(),
    val upstreamRemovedModuleIds: List<String> = emptyList(),
    val latestRelease: RepoRelease? = null,
    val readmeExcerpt: String = "",
) {
    val advisory: UpdateAdvisory
        get() {
            if (lastCheckedMillis <= 0L) return UpdateAdvisory.NOT_CHECKED
            if (upstreamNewModuleIds.isNotEmpty() || upstreamRemovedModuleIds.isNotEmpty()) {
                return UpdateAdvisory.UPSTREAM_HAS_CHANGES
            }
            val relTag = latestRelease?.tagName?.trim().orEmpty()
            if (relTag.isNotBlank()) {
                return if (VerifiedBaseline.matchesVerifiedTag(relTag)) {
                    UpdateAdvisory.MATCHES_BASELINE
                } else {
                    UpdateAdvisory.UPSTREAM_HAS_CHANGES
                }
            }
            return if (baselineCommitSha.isNotBlank() && latestCommitSha.isNotBlank() && baselineCommitSha != latestCommitSha) {
                UpdateAdvisory.UPSTREAM_HAS_CHANGES
            } else {
                UpdateAdvisory.MATCHES_BASELINE
            }
        }
}

data class LocalPackageInfo(
    val commitSha: String,
    val branch: String,
    val filePath: String,
    val sizeBytes: Long,
    val sha256: String,
    val downloadedAtMillis: Long,
    val hasFrameworkFolder: Boolean = false,
    val archiveMd5: String = "",
    val fileCount: Int = 0,
    val totalExtractedBytes: Long = 0L,
    val integrityPassed: Boolean = false,
    val integrityIssues: List<String> = emptyList(),
    val hasUninstallAll: Boolean = false,
    val hasReadme: Boolean = false,
    val hasLicense: Boolean = false,
) {
    val matchesVerifiedBaseline: Boolean
        get() = branch.isNotBlank() && VerifiedBaseline.matchesVerifiedTag(branch)

    val isReadyForVerifiedDeploy: Boolean
        get() = hasFrameworkFolder && integrityPassed && matchesVerifiedBaseline
}

data class SshConfig(
    val host: String = "192.168.4.2",
    val port: Int = 22,
    val username: String = "root",
    val password: String = "",
    val remotePath: String = VerifiedBaseline.REMOTE_STAGE_PATH,
    val rememberPassword: Boolean = false,
)

enum class SshConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class InteractivePrompt(
    val promptText: String,
    val contextLines: List<String> = emptyList(),
    val suggestedReplies: List<String> = emptyList(),
    val isYesNo: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class InstalledComponentInfo(
    val id: String,
    val status: ModuleInstallStatus,
    val hasBackup: Boolean,
    val modifiedHint: String = "",
    val versionHint: String = "",
    val hasRemoteUninstallScript: Boolean = false,
    val hasCheckCleanScript: Boolean = false,
)

data class NacDeviceInfo(
    val isConnected: Boolean = false,
    val hostFingerprint: String = "",
    val architecture: String = "",
    val firmwareHint: String = "",
    val firmwareCompatibility: FirmwareCompatibility = FirmwareCompatibility.UNKNOWN,
    val waveWarning: String? = null,
    val freeSpaceTemp: String = "",
    val backupFolders: List<String> = emptyList(),
    val hasRemotePackage: Boolean = false,
    val hasRemoteUninstallAll: Boolean = false,
    val hasFrameworkService: Boolean = false,
    val serviceState: String = "",
    val hasBootApply: Boolean = false,
    val hasPreloadSync: Boolean = false,
    val bootApplyMeta: String = "",
    val installedVersionHint: String = "",
    val installedComponents: List<InstalledComponentInfo> = emptyList(),
    val lastScannedMillis: Long = 0L,
)

data class ActionLogItem(
    val id: Long = 0L,
    val timestampMillis: Long,
    val type: String, // SYNC, DOWNLOAD, EXPORT, SSH_CONNECT, INSTALL, UNINSTALL, TOGGLE, VERIFY, ERROR
    val title: String,
    val detail: String,
    val isSuccess: Boolean,
)

data class AppSettings(
    val repoOwner: String = "Omelnyk55",
    val repoName: String = "nac_unchained",
    val repoBranch: String = "main",
    val autoCheckOnLaunch: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val acknowledgedWave4Warning: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val disclaimerAcceptedAtMillis: Long = 0L,
    val appUpdateRepo: String = "",
    val autoCheckAppUpdates: Boolean = true,
)
