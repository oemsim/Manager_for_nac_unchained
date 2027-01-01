package com.example.domain

import androidx.compose.runtime.staticCompositionLocalOf

data class LocalizedGuideStep(
    val number: String,
    val title: String,
    val detail: String,
)

interface AppStrings {
    val langCode: String
    // Tabs
    val tabOverview: String
    val tabModules: String
    val tabDeploy: String
    val tabUpdates: String
    // Common
    val actionClose: String
    val actionCancel: String
    val actionSave: String
    val actionDismiss: String
    val autoLanguageLabel: String
    val labelLanguage: String
    val labelThemeMode: String
    val themeDark: String
    val themeLight: String
    val themeSystem: String
    // Content descriptions
    val cdRefreshRepo: String
    val cdSettings: String
    val cdLanguage: String
    val cdCopyLogs: String
    val cdClearLogs: String
    val cdClearNotices: String
    // Verified Baseline & Disclaimer
    val verifiedBadge: String
    val verifiedCompiledNote: String
    val verifiedReleaseNotes: String
    val disclaimerTitle: String
    val disclaimerBody: String
    val disclaimerAcceptButton: String
    val disclaimerConsentNote: String
    val licenseLabel: String
    val licenseSummary: String
    val licenseOpenButton: String
    val waveWarningTitle: String
    val waveWarningBody: String
    // Overview
    val metricModules: String
    val metricVehicle: String
    val statusConnected: String
    val statusConnecting: String
    val statusDisconnected: String
    val statusError: String
    val statusInstalledShort: String
    val newUpstreamTitle: String
    val newUpstreamBody: String
    val newFoldersLabel: String
    val openDetailsLicense: String
    val openGitHub: String
    val compatCardTitle: String
    val pillNewVersion: String
    val pillCompatible: String
    val pillCompatibleV16: String
    val verifiedVersionLine: String
    val latestGithubLabel: String
    val lastCheckedLabel: String
    val notCheckedYetNote: String
    val btnCheck: String
    val btnChecking: String
    val btnDownloadBase: String
    val pkgNotDownloaded: String
    val pkgVerified: String
    val pkgFailedLocked: String
    val supportedFirmwareLabel: String
    val btnVerify: String
    val btnUsb: String
    val quickActionsTitle: String
    val quickModulesTitle: String
    val quickModulesSub: String
    val quickDeployTitle: String
    val quickDeploySub: String
    val quickUpdatesTitle: String
    // Modules
    val searchPlaceholder: String
    val filterAll: String
    val selectedCountFmt: String
    val btnRecommended: String
    val btnClear: String
    val emptyModulesTitle: String
    val emptyModulesBody: String
    val btnDeploySelectedFmt: String
    val btnPrepareSelectedFmt: String
    val pillInstalled: String
    val pillDisabled: String
    val pillNotInstalled: String
    val pillDeprecated: String
    val pillNew: String
    val pillVerifiedBase: String
    val labelCategory: String
    val labelDeviceDir: String
    val btnAddToList: String
    val btnRemoveFromList: String
    val btnSource: String
    val btnPause: String
    val btnEnable: String
    val btnUninstall: String
    val btnCheckClean: String
    val catProjection: String
    val catCluster: String
    val catCamera: String
    val catPerformance: String
    val catOther: String
    // Deploy
    val sshBridgeTitle: String
    val sshProfileTitle: String
    val labelSshHost: String
    val labelSshPort: String
    val labelSshUser: String
    val labelSshPassword: String
    val labelRemotePath: String
    val labelRememberPassword: String
    val btnConnectScan: String
    val btnDisconnect: String
    val sshHostHint: String
    val btnFindNac: String
    val btnScanningNac: String
    val discoveredHostsLabel: String
    val localNetPermTitle: String
    val localNetPermBody: String
    val btnGrantPermission: String
    val btnOpenAppSettings: String
    val preflightTitle: String
    val pillTestedFw: String
    val pillUnverifiedFw: String
    val pillWave2Block: String
    val pillUnknownFw: String
    val labelArch: String
    val labelFreeTemp: String
    val labelBackups: String
    val labelRemotePkg: String
    val labelInstalledComponents: String
    val labelService: String
    val labelVersionHint: String
    val labelNoVersionFile: String
    val labelPresent: String
    val labelMissing: String
    val labelBackupOk: String
    val labelBackupMissing: String
    val labelScriptOk: String
    val labelScriptMissing: String
    val pillActive: String
    val pillOff: String
    val btnVerifyBackups: String
    val deployCardTitle: String
    val deployNeedDownload: String
    val deployIntegrityFailed: String
    val deployReadyDesc: String
    val v16NoMixTitle: String
    val v16NoMixBody: String
    val btnIncludeInstalledFmt: String
    val remoteVerifyPassedFmt: String
    val remoteVerifyFailed: String
    val btnInstallToCarFmt: String
    val btnReboot: String
    val btnExportUsbZip: String
    val btnUninstallAll: String
    val uninstallAllDialogTitle: String
    val uninstallAllDialogBodyFmt: String
    val uninstallAllDialogEmptyBody: String
    val uninstallAllUploadNote: String
    val msgUninstallingAll: String
    val msgUninstallAllSuccess: String
    val msgUninstallAllFailedFmt: String
    val actUninstallAllSuccess: String
    val labelBackupFolders: String
    val pillOldVersion: String
    val pillLegacyModule: String
    val labelInstalledVersionFmt: String
    // Two-step final confirmation & preflight checks
    val finalConfirmTitle: String
    val finalConfirmBodyFmt: String
    val finalConfirmMetaFmt: String
    val btnFinalConfirmInstall: String
    val btnConfigureModules: String
    val btnDoneConfiguring: String
    val btnContinueToFinalConfirm: String
    val preflightBlockersTitle: String
    val preflightWarningsTitle: String
    val preflightBlockedNote: String
    val preflightBlockerNotConnected: String
    val preflightBlockerWave2: String
    val preflightBlockerPkgMissing: String
    val preflightBlockerPkgIntegrity: String
    val preflightBlockerPkgStructure: String
    val preflightBlockerNoModules: String
    val preflightBlockerDowngrade: String
    val preflightBlockerLowSpace: String
    val preflightWarnUnverifiedFw: String
    val preflightWarnUnknownFw: String
    val preflightWarnMixedModules: String
    val preflightWarnOlderVersion: String
    val preflightWarnMissingBackups: String
    val preflightWarnLegacyModules: String
    val preflightWarnModule06Overwrite: String
    val preflightWarnRemoteUninstallMissing: String
    val preflightWarnBackupSafety: String
    val uninstallAllConfigLossWarning: String
    val uninstallAllVersionMismatchWarning: String
    val uninstallAllBackupStatusFmt: String
    val guideTitle: String
    val guideTabInstall: String
    val guideTabUpdate: String
    val guideTabUninstall: String
    val noticesTitleFmt: String
    val badgeError: String
    val badgeWarning: String
    val badgeInstruction: String
    val badgeInfo: String
    val terminalTitle: String
    val emptyLogsBody: String
    val interactivePromptTitle: String
    val interactiveInputPlaceholder: String
    val btnSendReply: String
    val btnSendEnter: String
    val btnYes: String
    val btnNo: String
    val btnAbortScript: String
    val scriptRunningHint: String
    val safetyDialogTitle: String
    val mixRiskTitle: String
    val mixRiskBody: String
    val safetyIntroFmt: String
    val safetyCheckWave4: String
    val safetyCheckParked: String
    val safetyCheckRisk: String
    val btnStartInstall: String
    val rebootDialogTitle: String
    val rebootDialogBody: String
    // Updates & Credits
    val compatPolicyTitle: String
    val compatPolicyChanges: String
    val compatPolicyMatch: String
    val pillNewVersionManager: String
    val btnCheckNow: String
    val btnGitHubManual: String
    val creditsTitle: String
    val commitsTitle: String
    val emptyCommitsTitle: String
    val emptyCommitsBody: String
    val historyTitle: String
    val emptyHistoryTitle: String
    val emptyHistoryBody: String
    val consentRecordedLabel: String
    // Settings
    val settingsTitle: String
    val settingsRepoSection: String
    val labelRepoOwner: String
    val labelRepoName: String
    val labelRepoBranch: String
    val labelAutoCheck: String
    // Reorganized Updates / About / Help / History tabs
    val updatesTabStatus: String
    val updatesTabAbout: String
    val updatesTabHelp: String
    val updatesTabHistory: String
    // Reorganized Settings sections
    val settingsSectionAppearance: String
    val settingsSectionRepo: String
    val settingsSectionSsh: String
    val settingsSectionHelpInfo: String
    val settingsAutoCheckSub: String
    val settingsSshHint: String
    val btnResetDefaults: String
    val btnOpenHelp: String
    val btnOpenLegal: String
    val labelAppVersion: String
    // Self-update (Manager APK)
    val appUpdateSectionTitle: String
    val labelAppUpdateRepo: String
    val appUpdateRepoHint: String
    val labelAutoCheckAppUpdates: String
    val appUpdateAutoCheckSub: String
    val btnCheckAppUpdate: String
    val btnCheckingAppUpdate: String
    val appUpdateDialogTitle: String
    val appUpdateCurrentVsNewFmt: String
    val appUpdateSizeFmt: String
    val appUpdatePrereleaseBadge: String
    val appUpdateBrowserNote: String
    val appUpdateAccept: String
    val appUpdateLater: String
    val msgAppUpToDateFmt: String
    val msgAppUpdateRepoMissing: String
    val msgAppUpdateCheckFailedFmt: String
    // Help & Troubleshooting
    val guideTabTroubleshoot: String
    val helpTitle: String
    val helpSubtitle: String
    val helpFaqTitle: String
    // Formatting & general labels
    val labelNotYet: String
    val verifyMismatchSummaryFmt: String
    // Pre-install configuration
    val preInstallTitle: String
    val preInstallSubtitle: String
    val preInstallClusterLabel: String
    val preInstallClusterAsk: String
    val preInstallClusterKeep: String
    val preInstallClusterCirocco: String
    val preInstallClusterVisteon: String
    val preInstallClusterHintInstalled: String
    val preInstallAutoAnswerLabel: String
    val preInstallAutoAnswerSub: String
    val preInstallPackageConfigsTitle: String
    val preInstallNoConfigsNote: String
    val preInstallResetConfigs: String
    val preInstallApplyingConfigs: String
    val preInstallSummaryFmt: String
    val preInstallOverridesCountFmt: String
    val preInstallLatestRepoNote: String
    val preInstallVehiclePresetsNote: String
    val preInstallDefaultValueFmt: String
    val preInstallEmptyValue: String
    val preInstallModifiedBadge: String
    val preInstallSelectedSummaryFmt: String
    val preInstallNoSelectedConfigsNote: String
    val preInstallHintPicture: String
    val preInstallHintCropRoute: String
    val preInstallHintCrop: String
    val preInstallHintSize: String
    val preInstallHintMenu: String
    val preInstallHintView: String
    val preInstallHintContrast: String
    val preInstallHintTwoCameras: String
    val preInstallHintCarKey: String
    val preInstallHintCoverNoLeak: String
    // ViewModel & action log messages
    val msgSettingsSaved: String
    val msgUpstreamChangesFmt: String
    val msgRepoCompatibleFmt: String
    val msgRepoSyncFailedFmt: String
    val msgGitHubRateLimit: String
    val msgDownloadStarting: String
    val msgDownloadVerifiedFmt: String
    val msgDownloadFailedFmt: String
    val msgVerifyChecking: String
    val msgVerifyPassedFmt: String
    val msgVerifyFailedFmt: String
    val msgVerifyError: String
    val msgExportSuccessFmt: String
    val msgExportFailed: String
    val msgAddedInstalledFmt: String
    val msgSshConnected: String
    val msgSshConnectFailedFmt: String
    val msgSshDisconnected: String
    val msgScanFoundFmt: String
    val msgScanNoneFmt: String
    val msgScanError: String
    val msgNeedSsh: String
    val msgReplyFailed: String
    val msgAbortFailed: String
    val msgWave2Blocked: String
    val msgLocalIntegrityBlocked: String
    val msgExtractingLocal: String
    val msgExtractFailed: String
    val msgUploadErrorFmt: String
    val msgRemoteVerifyProgress: String
    val msgRemoteVerifyErrorFmt: String
    val msgRemoteVerifyFailedFmt: String
    val msgRunningInstall: String
    val msgInstallSuccessFmt: String
    val msgInstallFailedFmt: String
    val msgUninstallingFmt: String
    val msgUninstallSuccessFmt: String
    val msgUninstallFailedFmt: String
    val msgToggleFailed: String
    val msgCheckCleanDoneFmt: String
    val msgCheckCleanFailed: String
    val msgRebootSent: String
    val msgRebootFailed: String
    val msgBackupsEmpty: String
    val msgBackupsVerifiedFmt: String
    val msgBackupsFailed: String
    // Action log titles
    val actSshConnect: String
    val actSshError: String
    val actSftpError: String
    val actRemoteVerifyError: String
    val actRemoteVerifyFailed: String
    val actRemoteVerifyPassed: String
    val actInstallSuccessFmt: String
    val actInstallError: String
    val actUninstallSuccessFmt: String
    val actUninstallError: String
    val actPausedFmt: String
    val actEnabledFmt: String
    val actReboot: String
    // Friendly SSH errors
    val sshPermError: String
    val sshEsp32HintError: String
    val sshAuthFailErrorFmt: String
    val sshAlgoFailErrorFmt: String
    val sshHandshakeTimeoutErrorFmt: String
    val sshScanTimeoutError: String
    val sshTimeoutErrorFmt: String
    val sshRefusedErrorFmt: String
    val sshNoRouteErrorFmt: String
    val sshUnknownHostErrorFmt: String
    // Dynamic maps & guides
    val moduleDescriptions: Map<String, String>
    val creditDisplayNames: Map<String, String>
    val creditRoles: Map<String, String>
    val installSteps: List<LocalizedGuideStep>
    val updateSteps: List<LocalizedGuideStep>
    val uninstallSteps: List<LocalizedGuideStep>
    val troubleshootSteps: List<LocalizedGuideStep>
    val helpFaqs: List<LocalizedGuideStep>

    // Dual version status & report (Overview)
    val versionCardTitle: String
    val managerVersionLabel: String
    val upstreamVersionLabel: String
    val appStatusIdle: String
    val appStatusChecking: String
    val appStatusUpToDateFmt: String
    val appStatusUpdateAvailableFmt: String
    val appStatusRepoMissing: String
    val appStatusErrorFmt: String
    val btnCheckShort: String
    val btnOpenUpdate: String
    val cdAppLogo: String

    // Durable backup vault & v2.1 diagnostics
    val backupVaultTitle: String
    val backupVaultSubtitle: String
    val backupVaultEmpty: String
    val btnPullAndSaveBackup: String
    val btnPullingBackup: String
    val btnSaveExternalCopy: String
    val btnVerifyBackupCopy: String
    val btnDeleteInAppCopy: String
    val backupSavedBothBadge: String
    val backupInAppOnlyBadge: String
    val backupVerifyOk: String
    val backupVerifyFailed: String
    val backupDeleteConfirmTitle: String
    val backupDeleteConfirmBody: String
    val backupExternalSavedFmt: String
    val backupPulledMsgFmt: String
    val backupPullFailedFmt: String
    val diagToolsTitle: String
    val btnFeatureStatus: String
    val btnCheckCleanAll: String
    val msgFeatureStatusDone: String
    val msgFeatureStatusFailedFmt: String
    val msgCheckCleanAllDoneFmt: String
    val msgCheckCleanAllFailedFmt: String

    // Read-only upstream compatibility report
    val compatReportTitle: String
    val compatReportSafe: String
    val compatReportReview: String
    val compatReportWait: String
    val compatReportAutoInstallOff: String

    // 5-tab reorganization & modernized UX
    val tabUnit: String
    val tabInstall: String
    val tabUninstall: String
    val tabInfo: String
    val offlineToolsTitle: String
    val offlineToolsBody: String
    val btnGoToUnitConnect: String
    val btnOpenBackupVault: String
    val backupSafeReminderTitle: String
    val backupSafeReminderBody: String
    val uninstallModulesTitle: String
    val uninstallModulesOfflineHint: String
    val uninstallBatchDiagTitle: String
    val uninstallBatchDiagBody: String
    val uninstallAllCardTitle: String
    val uninstallAllCardBody: String
    val activityLogEmptyShort: String
    val activityLogCountFmt: String
    val installPackageSectionTitle: String
    val installModulesSectionTitle: String
    val quickUnitTitle: String
    val quickUnitSub: String
    val quickInstallTitle: String
    val quickInstallSub: String
    val quickUninstallTitle: String
    val quickUninstallSub: String
    val btnSingleUninstallNotOnUnit: String
    val btnCheckCleanNotAvailable: String

    // Changelog
    val updatesTabChangelog: String
    val changelogTitle: String
    val changelogSubtitle: String
    val changelogCurrentBadge: String
    val changelogArchivedBadge: String
    val btnOpenChangelogGithub: String
    val btnOpenChangelog: String

    // Pinned baseline package enforcement & inline per-module config
    val pkgOutdatedLocked: String
    val pkgOutdatedPromptFmt: String
    val btnDownloadVerifiedFmt: String
    val preflightBlockerPkgOutdated: String
    val upstreamInfoOnlyNoteFmt: String
    val localPkgOutdatedShortFmt: String
    val preInstallGlobalConfigsTitle: String
    val preInstallModuleConfigsTitleFmt: String
    val preInstallModulePresetAndConfigsTitle: String

    fun categoryLabel(cat: ModuleCategory): String = when (cat) {
        ModuleCategory.PROJECTION -> catProjection
        ModuleCategory.CLUSTER -> catCluster
        ModuleCategory.CAMERA -> catCamera
        ModuleCategory.PERFORMANCE -> catPerformance
        ModuleCategory.OTHER -> catOther
    }

    fun themeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.DARK -> themeDark
        ThemeMode.LIGHT -> themeLight
        ThemeMode.SYSTEM -> themeSystem
    }

    fun moduleDescription(id: String, fallback: String): String =
        moduleDescriptions[id] ?: fallback

    fun creditName(rawName: String): String =
        creditDisplayNames[rawName] ?: rawName

    fun preflightMessage(code: PreflightCode): String = when (code) {
        PreflightCode.NOT_CONNECTED -> preflightBlockerNotConnected
        PreflightCode.WAVE2_FORBIDDEN -> preflightBlockerWave2
        PreflightCode.PACKAGE_MISSING -> preflightBlockerPkgMissing
        PreflightCode.PACKAGE_INTEGRITY_FAILED -> preflightBlockerPkgIntegrity
        PreflightCode.PACKAGE_STRUCTURE_MISSING -> preflightBlockerPkgStructure
        PreflightCode.PACKAGE_OUTDATED -> preflightBlockerPkgOutdated
        PreflightCode.NO_MODULES_SELECTED -> preflightBlockerNoModules
        PreflightCode.DOWNGRADE_BLOCKED -> preflightBlockerDowngrade
        PreflightCode.LOW_TEMP_SPACE -> preflightBlockerLowSpace
        PreflightCode.UNVERIFIED_FIRMWARE -> preflightWarnUnverifiedFw
        PreflightCode.UNKNOWN_FIRMWARE -> preflightWarnUnknownFw
        PreflightCode.MIXED_MODULES_RISK -> preflightWarnMixedModules
        PreflightCode.OLDER_VERSION_UPGRADE -> preflightWarnOlderVersion
        PreflightCode.MISSING_BACKUPS -> preflightWarnMissingBackups
        PreflightCode.LEGACY_MODULES_PRESENT -> preflightWarnLegacyModules
        PreflightCode.MODULE06_OVERWRITE_RISK -> preflightWarnModule06Overwrite
        PreflightCode.REMOTE_UNINSTALL_ALL_MISSING -> preflightWarnRemoteUninstallMissing
        PreflightCode.BACKUP_SAFETY_REMINDER -> preflightWarnBackupSafety
    }
}

fun stringsFor(language: AppLanguage): AppStrings = when (language.resolve()) {
    AppLanguage.TR -> AppStringsTr
    AppLanguage.EN -> AppStringsEn
    AppLanguage.FR -> AppStringsFr
    AppLanguage.RU -> AppStringsRu
    AppLanguage.SYSTEM -> AppStringsEn
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { AppStringsTr }
