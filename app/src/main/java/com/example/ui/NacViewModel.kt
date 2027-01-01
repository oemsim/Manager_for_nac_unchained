package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.BackupVaultManager
import com.example.data.local.LocalBackupRecord
import com.example.data.repository.NacRepository
import com.example.data.ssh.DiscoveredSshHost
import com.example.data.ssh.NacSshClient
import com.example.domain.ActionLogItem
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.AppStrings
import com.example.domain.AppUpdateInfo
import com.example.domain.ClusterTypeChoice
import com.example.domain.DeployPreflightChecker
import com.example.domain.EditableConfigFile
import com.example.domain.InteractivePrompt
import com.example.domain.LocalPackageInfo
import com.example.domain.ModuleCategory
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacDeviceInfo
import com.example.domain.NacModule
import com.example.domain.NacNotice
import com.example.domain.NacNoticeLevel
import com.example.domain.PackageIntegrityReport
import com.example.domain.PreInstallConfig
import com.example.domain.RemoteVerificationReport
import com.example.domain.RepoCommit
import com.example.domain.RepoSnapshot
import com.example.domain.SshConfig
import com.example.domain.SshConnectionState
import com.example.domain.ThemeMode
import com.example.domain.UpdateAdvisory
import com.example.domain.VerifiedBaseline
import com.example.domain.matchesSelectedPrefixes
import com.example.domain.modulePrefixOf
import com.example.domain.stringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppUpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    REPO_MISSING,
    ERROR,
}

data class TransferProgress(
    val isActive: Boolean = false,
    val progress: Float = 0f,
    val label: String = "",
)

data class NacUiState(
    val isSettingsLoaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val sshConfig: SshConfig = SshConfig(),
    val preInstallConfig: PreInstallConfig = PreInstallConfig(),
    val editableConfigFiles: List<EditableConfigFile> = emptyList(),
    val snapshot: RepoSnapshot? = null,
    val localPackage: LocalPackageInfo? = null,
    val modules: List<NacModule> = emptyList(),
    val commits: List<RepoCommit> = emptyList(),
    val actionLogs: List<ActionLogItem> = emptyList(),
    val selectedCategory: ModuleCategory? = null,
    val searchQuery: String = "",
    val selectedModuleIds: Set<String> = emptySet(),
    val inspectedModule: NacModule? = null,
    val isSyncingRepo: Boolean = false,
    val downloadProgress: TransferProgress = TransferProgress(),
    val deployProgress: TransferProgress = TransferProgress(),
    val sshState: SshConnectionState = SshConnectionState.DISCONNECTED,
    val isScanningNetwork: Boolean = false,
    val discoveredSshHosts: List<DiscoveredSshHost> = emptyList(),
    val deviceInfo: NacDeviceInfo = NacDeviceInfo(),
    val localIntegrityReport: PackageIntegrityReport? = null,
    val remoteVerificationReport: RemoteVerificationReport? = null,
    val nacNotices: List<NacNotice> = emptyList(),
    val terminalLogs: List<String> = emptyList(),
    val isScriptRunning: Boolean = false,
    val pendingPrompt: InteractivePrompt? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val isCheckingAppUpdate: Boolean = false,
    val availableAppUpdate: AppUpdateInfo? = null,
    val lastCheckedAppUpdate: AppUpdateInfo? = null,
    val appUpdateStatus: AppUpdateCheckStatus = AppUpdateCheckStatus.IDLE,
    val appUpdateReportDetail: String = "",
    val appUpdateLastCheckedMillis: Long = 0L,
    val localBackups: List<LocalBackupRecord> = emptyList(),
    val isPullingBackup: Boolean = false,
    val pendingExternalExportBackup: LocalBackupRecord? = null,
    val requestOpenDeployConfirm: Boolean = false,
) {
    val filteredModules: List<NacModule>
        get() = modules.filter { mod ->
            val catOk = selectedCategory == null || mod.category == selectedCategory
            val q = searchQuery.trim()
            val queryOk = q.isEmpty() ||
                mod.id.contains(q, ignoreCase = true) ||
                mod.displayName.contains(q, ignoreCase = true) ||
                mod.description.contains(q, ignoreCase = true)
            catOk && queryOk
        }

    val installedCount: Int
        get() = modules.count { it.installStatus == ModuleInstallStatus.INSTALLED }

    val disabledCount: Int
        get() = modules.count { it.installStatus == ModuleInstallStatus.DISABLED }

    val newModulesCount: Int
        get() = modules.count { it.isNewInRepo }

    val missingInstalledFromSelection: List<String>
        get() {
            val installedIds = deviceInfo.installedComponents.map { it.id }.toSet()
            if (installedIds.isEmpty()) return emptyList()
            val effectiveTargets = selectedModuleIds.ifEmpty {
                modules.filter { !it.isDeprecated }.map { it.id }.toSet()
            }
            return (installedIds - effectiveTargets).sorted()
        }
}

private data class EphemeralUiState(
    val selectedCategory: ModuleCategory? = null,
    val searchQuery: String = "",
    val selectedModuleIds: Set<String> = emptySet(),
    val inspectedModuleId: String? = null,
    val isSyncingRepo: Boolean = false,
    val downloadProgress: TransferProgress = TransferProgress(),
    val deployProgress: TransferProgress = TransferProgress(),
    val sshState: SshConnectionState = SshConnectionState.DISCONNECTED,
    val isScanningNetwork: Boolean = false,
    val discoveredSshHosts: List<DiscoveredSshHost> = emptyList(),
    val deviceInfo: NacDeviceInfo = NacDeviceInfo(),
    val remoteStatuses: Map<String, ModuleInstallStatus> = emptyMap(),
    val localIntegrityReport: PackageIntegrityReport? = null,
    val remoteVerificationReport: RemoteVerificationReport? = null,
    val nacNotices: List<NacNotice> = emptyList(),
    val terminalLogs: List<String> = emptyList(),
    val isScriptRunning: Boolean = false,
    val pendingPrompt: InteractivePrompt? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val editableConfigFiles: List<EditableConfigFile> = emptyList(),
    val isCheckingAppUpdate: Boolean = false,
    val availableAppUpdate: AppUpdateInfo? = null,
    val lastCheckedAppUpdate: AppUpdateInfo? = null,
    val appUpdateStatus: AppUpdateCheckStatus = AppUpdateCheckStatus.IDLE,
    val appUpdateReportDetail: String = "",
    val appUpdateLastCheckedMillis: Long = 0L,
    val localBackups: List<LocalBackupRecord> = emptyList(),
    val isPullingBackup: Boolean = false,
    val pendingExternalExportBackup: LocalBackupRecord? = null,
    val requestOpenDeployConfirm: Boolean = false,
)

class NacViewModel(
    private val repository: NacRepository,
    private val sshClient: NacSshClient,
    private val backupVaultManager: BackupVaultManager? = null,
) : ViewModel() {

    private val ephemeral = MutableStateFlow(EphemeralUiState())

    @Volatile
    private var activeLang: AppLanguage = AppLanguage.SYSTEM

    private fun s(): AppStrings = stringsFor(activeLang)

    private fun applyLanguage(lang: AppLanguage) {
        activeLang = lang
        sshClient.setStrings(stringsFor(lang))
    }

    private val persistedBundle = combine(
        repository.settingsFlow,
        repository.sshConfigFlow,
        repository.snapshotFlow,
        repository.localPackageFlow,
        repository.modulesFlow,
    ) { settings, sshConfig, snapshot, localPkg, modules ->
        PersistedBundle(settings, sshConfig, snapshot, localPkg, modules)
    }

    val uiState: StateFlow<NacUiState> = combine(
        persistedBundle,
        repository.preInstallConfigFlow,
        repository.commitsFlow,
        repository.actionLogsFlow,
        ephemeral,
    ) { persisted, preCfg, commits, logs, eph ->
        val checkCleanById = eph.deviceInfo.installedComponents
            .filter { it.hasCheckCleanScript }
            .map { it.id }
            .toSet()
        val mergedModules = persisted.modules.map { mod ->
            val remoteStatus = eph.remoteStatuses[mod.id] ?: ModuleInstallStatus.UNKNOWN
            mod.copy(
                installStatus = remoteStatus,
                hasCheckCleanScript = mod.hasCheckCleanScript || mod.id in checkCleanById,
                selectedForAction = mod.id in eph.selectedModuleIds,
            )
        }
        NacUiState(
            isSettingsLoaded = true,
            settings = persisted.settings,
            sshConfig = persisted.sshConfig,
            preInstallConfig = preCfg,
            editableConfigFiles = eph.editableConfigFiles,
            snapshot = persisted.snapshot,
            localPackage = persisted.localPkg,
            modules = mergedModules,
            commits = commits,
            actionLogs = logs,
            selectedCategory = eph.selectedCategory,
            searchQuery = eph.searchQuery,
            selectedModuleIds = eph.selectedModuleIds,
            inspectedModule = mergedModules.firstOrNull { it.id == eph.inspectedModuleId },
            isSyncingRepo = eph.isSyncingRepo,
            downloadProgress = eph.downloadProgress,
            deployProgress = eph.deployProgress,
            sshState = eph.sshState,
            isScanningNetwork = eph.isScanningNetwork,
            discoveredSshHosts = eph.discoveredSshHosts,
            deviceInfo = eph.deviceInfo,
            localIntegrityReport = eph.localIntegrityReport,
            remoteVerificationReport = eph.remoteVerificationReport,
            nacNotices = eph.nacNotices,
            terminalLogs = eph.terminalLogs,
            isScriptRunning = eph.isScriptRunning,
            pendingPrompt = eph.pendingPrompt,
            bannerMessage = eph.bannerMessage,
            bannerIsError = eph.bannerIsError,
            showSettingsSheet = eph.showSettingsSheet,
            isCheckingAppUpdate = eph.isCheckingAppUpdate,
            availableAppUpdate = eph.availableAppUpdate,
            lastCheckedAppUpdate = eph.lastCheckedAppUpdate,
            appUpdateStatus = eph.appUpdateStatus,
            appUpdateReportDetail = eph.appUpdateReportDetail,
            appUpdateLastCheckedMillis = eph.appUpdateLastCheckedMillis,
            localBackups = eph.localBackups,
            isPullingBackup = eph.isPullingBackup,
            pendingExternalExportBackup = eph.pendingExternalExportBackup,
            requestOpenDeployConfirm = eph.requestOpenDeployConfirm,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NacUiState(),
    )

    init {
        if (backupVaultManager != null) {
            viewModelScope.launch {
                backupVaultManager.backups.collect { records ->
                    ephemeral.update { it.copy(localBackups = records) }
                }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                applyLanguage(settings.language)
            }
        }
        viewModelScope.launch {
            repository.localPackageFlow.collect { pkg ->
                if (pkg != null && pkg.isReadyForVerifiedDeploy && pkg.filePath.isNotBlank()) {
                    val configs = repository.scanPackageConfigFiles(pkg.filePath)
                    ephemeral.update { it.copy(editableConfigFiles = configs) }
                } else {
                    ephemeral.update { it.copy(editableConfigFiles = emptyList()) }
                }
            }
        }
        viewModelScope.launch {
            repository.ensureSeedModules()
            val settings = repository.settingsFlow.first()
            applyLanguage(settings.language)
            if (settings.autoCheckOnLaunch) {
                syncRepository(silentOnError = true)
            }
            val configuredAppRepo = settings.appUpdateRepo.ifBlank { BuildConfig.APP_GITHUB_REPO }
            if (settings.autoCheckAppUpdates && configuredAppRepo.isNotBlank()) {
                checkForAppUpdate(silent = true)
            }
        }
    }

    fun updateClusterTypeChoice(choice: ClusterTypeChoice) {
        viewModelScope.launch {
            val current = repository.preInstallConfigFlow.first()
            repository.savePreInstallConfig(
                current.copy(
                    clusterType = choice,
                    autoAnswerClusterPrompt = if (choice == ClusterTypeChoice.ASK_DURING_INSTALL) {
                        false
                    } else {
                        current.autoAnswerClusterPrompt
                    },
                )
            )
        }
    }

    fun updateAutoAnswerClusterPrompt(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.preInstallConfigFlow.first()
            repository.savePreInstallConfig(current.copy(autoAnswerClusterPrompt = enabled))
        }
    }

    fun updateConfigOverride(relativePath: String, key: String, value: String, defaultValue: String) {
        viewModelScope.launch {
            val current = repository.preInstallConfigFlow.first()
            val nextMap = current.configOverrides.toMutableMap()
            val fileMap = nextMap[relativePath]?.toMutableMap() ?: mutableMapOf()
            if (value == defaultValue) {
                fileMap.remove(key)
            } else {
                fileMap[key] = value
            }
            if (fileMap.isEmpty()) {
                nextMap.remove(relativePath)
            } else {
                nextMap[relativePath] = fileMap
            }
            repository.savePreInstallConfig(current.copy(configOverrides = nextMap))
        }
    }

    fun resetConfigOverrides() {
        viewModelScope.launch {
            val current = repository.preInstallConfigFlow.first()
            repository.savePreInstallConfig(current.copy(configOverrides = emptyMap()))
        }
    }

    fun resetConfigOverridesForFiles(relativePaths: Set<String>) {
        if (relativePaths.isEmpty()) return
        viewModelScope.launch {
            val current = repository.preInstallConfigFlow.first()
            val filtered = current.configOverrides.filterKeys { it !in relativePaths }
            repository.savePreInstallConfig(current.copy(configOverrides = filtered))
        }
    }

    fun syncRepository(silentOnError: Boolean = false) {
        if (ephemeral.value.isSyncingRepo) return
        viewModelScope.launch {
            ephemeral.update { it.copy(isSyncingRepo = true, bannerMessage = null) }
            repository.syncRepository()
                .onSuccess { snap ->
                    val localPkg = repository.localPackageFlow.first()
                    val (newMsg, isWarningErr) = when {
                        snap.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES -> {
                            val remoteTag = snap.latestRelease?.tagName ?: snap.latestCommitSha.take(7)
                            (s().msgUpstreamChangesFmt.format(remoteTag) + " " +
                                s().upstreamInfoOnlyNoteFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG)) to false
                        }
                        localPkg != null && !localPkg.matchesVerifiedBaseline ->
                            s().pkgOutdatedPromptFmt.format(
                                localPkg.branch.ifBlank { "?" },
                                VerifiedBaseline.VERIFIED_RELEASE_TAG,
                            ) to true
                        else ->
                            s().msgRepoCompatibleFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG) to false
                    }
                    ephemeral.update {
                        it.copy(
                            isSyncingRepo = false,
                            bannerMessage = newMsg,
                            bannerIsError = isWarningErr,
                        )
                    }
                }
                .onFailure { err ->
                    val rawMsg = err.localizedMessage.orEmpty()
                    val friendly = if (rawMsg.contains("403")) {
                        s().msgGitHubRateLimit
                    } else {
                        rawMsg.ifBlank { s().msgRepoSyncFailedFmt.format("HTTP") }
                    }
                    ephemeral.update {
                        it.copy(
                            isSyncingRepo = false,
                            bannerMessage = if (silentOnError) null else s().msgRepoSyncFailedFmt.format(friendly),
                            bannerIsError = !silentOnError,
                        )
                    }
                }
        }
    }

    fun checkForAppUpdate(silent: Boolean = false, overrideRepo: String? = null) {
        if (ephemeral.value.isCheckingAppUpdate) return
        viewModelScope.launch {
            ephemeral.update {
                it.copy(
                    isCheckingAppUpdate = true,
                    appUpdateStatus = AppUpdateCheckStatus.CHECKING,
                    appUpdateReportDetail = "",
                    bannerMessage = if (silent) it.bannerMessage else null,
                )
            }
            val now = System.currentTimeMillis()
            repository.checkSelfUpdate(overrideRepo)
                .onSuccess { update ->
                    ephemeral.update { state ->
                        when {
                            update != null -> state.copy(
                                isCheckingAppUpdate = false,
                                availableAppUpdate = update,
                                lastCheckedAppUpdate = update,
                                appUpdateStatus = AppUpdateCheckStatus.UPDATE_AVAILABLE,
                                appUpdateReportDetail = update.tagName,
                                appUpdateLastCheckedMillis = now,
                            )
                            !silent -> state.copy(
                                isCheckingAppUpdate = false,
                                lastCheckedAppUpdate = null,
                                appUpdateStatus = AppUpdateCheckStatus.UP_TO_DATE,
                                appUpdateReportDetail = "v${BuildConfig.VERSION_NAME}",
                                appUpdateLastCheckedMillis = now,
                                bannerMessage = s().msgAppUpToDateFmt.format(
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE,
                                ),
                                bannerIsError = false,
                            )
                            else -> state.copy(
                                isCheckingAppUpdate = false,
                                lastCheckedAppUpdate = null,
                                appUpdateStatus = AppUpdateCheckStatus.UP_TO_DATE,
                                appUpdateReportDetail = "v${BuildConfig.VERSION_NAME}",
                                appUpdateLastCheckedMillis = now,
                            )
                        }
                    }
                }
                .onFailure { err ->
                    val rawMsg = err.message.orEmpty()
                    val isMissing = rawMsg == NacRepository.ERR_APP_UPDATE_REPO_MISSING
                    val msg = when {
                        isMissing -> s().msgAppUpdateRepoMissing
                        rawMsg.contains("403") -> s().msgGitHubRateLimit
                        else -> s().msgAppUpdateCheckFailedFmt.format(rawMsg.ifBlank { "HTTP" })
                    }
                    ephemeral.update { state ->
                        state.copy(
                            isCheckingAppUpdate = false,
                            appUpdateStatus = if (isMissing) AppUpdateCheckStatus.REPO_MISSING else AppUpdateCheckStatus.ERROR,
                            appUpdateReportDetail = if (isMissing) "" else rawMsg.ifBlank { "HTTP" },
                            appUpdateLastCheckedMillis = now,
                            bannerMessage = if (silent) state.bannerMessage else msg,
                            bannerIsError = if (silent) state.bannerIsError else true,
                        )
                    }
                }
        }
    }

    fun reopenAvailableAppUpdate() {
        val pending = ephemeral.value.lastCheckedAppUpdate ?: return
        ephemeral.update { it.copy(availableAppUpdate = pending) }
    }

    fun dismissAppUpdate() {
        ephemeral.update { it.copy(availableAppUpdate = null) }
    }

    fun pullAndArchiveBackups() {
        val vault = backupVaultManager ?: return
        if (ephemeral.value.isPullingBackup) return
        if (ephemeral.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            ephemeral.update { it.copy(isPullingBackup = true, bannerMessage = null) }
            val tempFile = vault.tempTargetFile()
            val dev = ephemeral.value.deviceInfo
            val cfg = repository.sshConfigFlow.first()
            sshClient.pullFactoryBackupsToFile(tempFile) { appendLog(it) }
                .onSuccess { folders ->
                    vault.commitPulledBackup(
                        tempFile = tempFile,
                        host = cfg.host,
                        firmwareHint = dev.firmwareHint,
                        architecture = dev.architecture,
                        moduleFolders = folders,
                    ).onSuccess { record ->
                        repository.recordAction(
                            type = "BACKUP",
                            title = s().backupVaultTitle,
                            detail = "${record.fileName} (${folders.size})",
                            isSuccess = true,
                        )
                        ephemeral.update {
                            it.copy(
                                isPullingBackup = false,
                                pendingExternalExportBackup = record,
                                bannerMessage = s().backupPulledMsgFmt.format(folders.size),
                                bannerIsError = false,
                            )
                        }
                    }.onFailure { err ->
                        tempFile.delete()
                        ephemeral.update { it.copy(isPullingBackup = false) }
                        showBanner(s().backupPullFailedFmt.format(err.localizedMessage ?: "IO"), isError = true)
                    }
                }
                .onFailure { err ->
                    tempFile.delete()
                    ephemeral.update { it.copy(isPullingBackup = false) }
                    showBanner(s().backupPullFailedFmt.format(err.localizedMessage ?: "SSH"), isError = true)
                }
        }
    }

    fun consumePendingExternalExportBackup() {
        ephemeral.update { it.copy(pendingExternalExportBackup = null) }
    }

    fun exportBackupToUri(context: Context, record: LocalBackupRecord, uri: Uri) {
        val vault = backupVaultManager ?: return
        viewModelScope.launch {
            vault.exportToUri(context, record, uri, record.fileName)
                .onSuccess { updated ->
                    showBanner(s().backupExternalSavedFmt.format(updated.externalDisplayName), isError = false)
                }
                .onFailure { err ->
                    showBanner(s().backupPullFailedFmt.format(err.localizedMessage ?: "SAF"), isError = true)
                }
        }
    }

    fun verifyLocalBackup(record: LocalBackupRecord) {
        val vault = backupVaultManager ?: return
        viewModelScope.launch {
            vault.verifyBackup(record.id)
                .onSuccess { ok ->
                    showBanner(
                        if (ok) "${record.fileName}: ${s().backupVerifyOk}" else "${record.fileName}: ${s().backupVerifyFailed}",
                        isError = !ok,
                    )
                }
                .onFailure { err ->
                    showBanner(s().backupPullFailedFmt.format(err.localizedMessage ?: "SHA-256"), isError = true)
                }
        }
    }

    fun deleteLocalBackup(record: LocalBackupRecord) {
        val vault = backupVaultManager ?: return
        viewModelScope.launch {
            vault.deleteBackup(record.id)
            ephemeral.update { it.copy() }
        }
    }

    fun runFeatureApplyStatus() {
        if (ephemeral.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            val cfg = repository.sshConfigFlow.first()
            sshClient.runFeatureApplyStatus(cfg.remotePath) { appendLog(it) }
                .onSuccess { showBanner(s().msgFeatureStatusDone, isError = false) }
                .onFailure { err ->
                    showBanner(s().msgFeatureStatusFailedFmt.format(err.localizedMessage ?: "Error"), isError = true)
                }
        }
    }

    fun runAllCheckClean() {
        if (ephemeral.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            val cfg = repository.sshConfigFlow.first()
            sshClient.runAllCheckClean(cfg.remotePath) { appendLog(it) }
                .onSuccess { results ->
                    val passed = results.values.count { it }
                    showBanner(
                        s().msgCheckCleanAllDoneFmt.format(passed, results.size),
                        isError = passed < results.size,
                    )
                }
                .onFailure { err ->
                    showBanner(s().msgCheckCleanAllFailedFmt.format(err.localizedMessage ?: "Error"), isError = true)
                }
        }
    }

    fun downloadLatestPackage() {
        if (ephemeral.value.downloadProgress.isActive) return
        viewModelScope.launch {
            ephemeral.update {
                it.copy(
                    downloadProgress = TransferProgress(true, 0.05f, s().msgDownloadStarting),
                    bannerMessage = null,
                )
            }
            repository.downloadLatestPackage { progress, label ->
                ephemeral.update {
                    it.copy(downloadProgress = TransferProgress(true, progress, label))
                }
            }.onSuccess { (info, report) ->
                ephemeral.update {
                    it.copy(
                        downloadProgress = TransferProgress(false, 1f, s().pkgVerified),
                        localIntegrityReport = report,
                        remoteVerificationReport = null,
                        bannerMessage = s().msgDownloadVerifiedFmt.format(report.totalFiles, info.archiveMd5.take(8)),
                        bannerIsError = false,
                    )
                }
            }.onFailure { err ->
                ephemeral.update {
                    it.copy(
                        downloadProgress = TransferProgress(),
                        remoteVerificationReport = null,
                        bannerMessage = s().msgDownloadFailedFmt.format(err.localizedMessage ?: "—"),
                        bannerIsError = true,
                    )
                }
            }
        }
    }

    fun verifyLocalPackage() {
        viewModelScope.launch {
            ephemeral.update {
                it.copy(
                    downloadProgress = TransferProgress(true, 0.5f, s().msgVerifyChecking),
                    bannerMessage = null,
                )
            }
            repository.verifyLocalPackageIntegrity()
                .onSuccess { report ->
                    val latestPkg = repository.localPackageFlow.first()
                    val isOutdated = latestPkg != null && !latestPkg.matchesVerifiedBaseline
                    val banner = when {
                        !report.passed -> s().msgVerifyFailedFmt.format(report.issues.firstOrNull() ?: "—")
                        isOutdated -> s().pkgOutdatedPromptFmt.format(
                            latestPkg?.branch.orEmpty().ifBlank { "?" },
                            VerifiedBaseline.VERIFIED_RELEASE_TAG,
                        )
                        else -> s().msgVerifyPassedFmt.format(report.totalFiles)
                    }
                    ephemeral.update {
                        it.copy(
                            downloadProgress = TransferProgress(),
                            localIntegrityReport = report,
                            bannerMessage = banner,
                            bannerIsError = !report.passed || isOutdated,
                        )
                    }
                }
                .onFailure { err ->
                    ephemeral.update {
                        it.copy(
                            downloadProgress = TransferProgress(),
                            bannerMessage = err.localizedMessage ?: s().msgVerifyError,
                            bannerIsError = true,
                        )
                    }
                }
        }
    }

    fun exportPackageToUri(uri: Uri) {
        viewModelScope.launch {
            repository.exportPackageToUri(uri)
                .onSuccess { bytes ->
                    showBanner(s().msgExportSuccessFmt.format(bytes / 1024), isError = false)
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgExportFailed, isError = true)
                }
        }
    }

    fun selectCategory(category: ModuleCategory?) {
        ephemeral.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        ephemeral.update { it.copy(searchQuery = query) }
    }

    fun toggleModuleSelection(moduleId: String) {
        ephemeral.update { state ->
            val next = if (moduleId in state.selectedModuleIds) {
                state.selectedModuleIds - moduleId
            } else {
                state.selectedModuleIds + moduleId
            }
            state.copy(selectedModuleIds = next)
        }
    }

    fun selectRecommendedModules() {
        val currentModules = uiState.value.modules
        val recommended = currentModules.filter { !it.isDeprecated }.map { it.id }.toSet()
        ephemeral.update { it.copy(selectedModuleIds = recommended) }
    }

    fun clearModuleSelection() {
        ephemeral.update { it.copy(selectedModuleIds = emptySet()) }
    }

    fun addInstalledModulesToSelection() {
        val state = uiState.value
        val installedIds = state.deviceInfo.installedComponents.map { it.id }.toSet()
        if (installedIds.isEmpty()) return
        ephemeral.update { eph ->
            val base = eph.selectedModuleIds.ifEmpty {
                state.modules.filter { !it.isDeprecated }.map { it.id }.toSet()
            }
            eph.copy(selectedModuleIds = base + installedIds)
        }
        showBanner(s().msgAddedInstalledFmt.format(installedIds.size), isError = false)
    }

    fun inspectModule(moduleId: String?) {
        ephemeral.update { it.copy(inspectedModuleId = moduleId) }
    }

    fun connectAndScan(overrideConfig: SshConfig? = null) {
        if (ephemeral.value.sshState == SshConnectionState.CONNECTING) return
        viewModelScope.launch {
            val config = overrideConfig ?: uiState.value.sshConfig
            if (overrideConfig != null) {
                repository.saveSshConfig(overrideConfig)
            }
            ephemeral.update {
                it.copy(
                    sshState = SshConnectionState.CONNECTING,
                    bannerMessage = null,
                )
            }
            val ids = uiState.value.modules.map { it.id }
            sshClient.connectAndScan(config, ids) { line -> appendLog(line) }
                .onSuccess { res ->
                    ephemeral.update {
                        it.copy(
                            sshState = SshConnectionState.CONNECTED,
                            deviceInfo = res.deviceInfo,
                            remoteStatuses = res.featureStatuses,
                            bannerMessage = res.deviceInfo.waveWarning
                                ?: s().msgSshConnected,
                            bannerIsError = res.deviceInfo.waveWarning != null,
                        )
                    }
                    repository.recordAction(
                        type = "SSH_CONNECT",
                        title = s().actSshConnect,
                        detail = "${config.host}:${config.port}",
                        isSuccess = true,
                    )
                }
                .onFailure { err ->
                    ephemeral.update {
                        it.copy(
                            sshState = SshConnectionState.ERROR,
                            deviceInfo = NacDeviceInfo(),
                            bannerMessage = s().msgSshConnectFailedFmt.format(err.localizedMessage ?: "—"),
                            bannerIsError = true,
                        )
                    }
                    repository.recordAction(
                        type = "ERROR",
                        title = s().actSshError,
                        detail = err.localizedMessage ?: config.host,
                        isSuccess = false,
                    )
                }
        }
    }

    fun scanNetworkForNac(port: Int = 22) {
        if (ephemeral.value.isScanningNetwork) return
        viewModelScope.launch {
            ephemeral.update {
                it.copy(
                    isScanningNetwork = true,
                    discoveredSshHosts = emptyList(),
                    bannerMessage = null,
                )
            }
            sshClient.discoverSshHosts(port) { line -> appendLog(line) }
                .onSuccess { hosts ->
                    ephemeral.update {
                        it.copy(
                            isScanningNetwork = false,
                            discoveredSshHosts = hosts,
                            bannerMessage = if (hosts.isNotEmpty()) {
                                s().msgScanFoundFmt.format(hosts.size, hosts.joinToString(", ") { h -> h.ip })
                            } else {
                                s().msgScanNoneFmt.format(port)
                            },
                            bannerIsError = hosts.isEmpty(),
                        )
                    }
                }
                .onFailure { err ->
                    ephemeral.update {
                        it.copy(
                            isScanningNetwork = false,
                            bannerMessage = err.localizedMessage ?: s().msgScanError,
                            bannerIsError = true,
                        )
                    }
                }
        }
    }

    fun disconnectSsh() {
        sshClient.disconnect()
        appendLog("• ${s().msgSshDisconnected}")
        ephemeral.update {
            it.copy(
                sshState = SshConnectionState.DISCONNECTED,
                isScriptRunning = false,
                pendingPrompt = null,
                deviceInfo = NacDeviceInfo(),
                remoteStatuses = emptyMap(),
            )
        }
    }

    fun sendInteractiveReply(reply: String) {
        viewModelScope.launch {
            val display = if (reply.isEmpty()) "[Enter]" else reply
            appendLog("> $display")
            ephemeral.update { it.copy(pendingPrompt = null) }
            sshClient.sendInteractiveInput(reply, appendNewline = true)
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgReplyFailed, isError = true)
                }
        }
    }

    fun interruptRunningScript() {
        viewModelScope.launch {
            appendLog("^C")
            ephemeral.update { it.copy(pendingPrompt = null) }
            sshClient.interruptActiveCommand()
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgAbortFailed, isError = true)
                }
        }
    }

    fun requestDeployConfirmation() {
        ephemeral.update { it.copy(requestOpenDeployConfirm = true) }
    }

    fun consumeDeployConfirmationRequest() {
        ephemeral.update { it.copy(requestOpenDeployConfirm = false) }
    }

    fun deploySelectedModules() {
        val state = uiState.value
        val targets = state.selectedModuleIds.ifEmpty {
            state.modules.filter { !it.isDeprecated }.map { it.id }.toSet()
        }
        val preflight = DeployPreflightChecker.evaluateDeployPreflight(
            sshConnected = state.sshState == SshConnectionState.CONNECTED,
            localPackage = state.localPackage,
            deviceInfo = state.deviceInfo,
            targetModuleIds = targets,
            missingInstalledIds = state.missingInstalledFromSelection,
            knownModuleIds = state.modules.map { it.id }.toSet(),
            preInstallConfig = state.preInstallConfig,
            editableConfigFiles = state.editableConfigFiles,
        )
        if (!preflight.canProceed) {
            val firstBlocker = preflight.blockers.first()
            val msg = s().preflightMessage(firstBlocker.code)
            appendLog("✗ [PREFLIGHT] $msg")
            showBanner(msg, isError = true)
            return
        }
        viewModelScope.launch {
            ephemeral.update {
                it.copy(
                    deployProgress = TransferProgress(true, 0.05f, s().msgExtractingLocal),
                    remoteVerificationReport = null,
                )
            }
            val (extracted, localReport) = repository.extractLocalPackage().getOrElse { err ->
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = err.localizedMessage ?: s().msgExtractFailed,
                        bannerIsError = true,
                    )
                }
                return@launch
            }
            ephemeral.update { it.copy(localIntegrityReport = localReport) }

            val remotePath = state.sshConfig.remotePath
            val uploadRes = sshClient.uploadPackage(
                extractedRoot = extracted,
                remotePath = remotePath,
                onProgress = { progress, label ->
                    ephemeral.update {
                        it.copy(deployProgress = TransferProgress(true, 0.08f + progress * 0.48f, label))
                    }
                },
                onLog = { appendLog(it) },
            )
            if (uploadRes.isFailure) {
                val msg = uploadRes.exceptionOrNull()?.localizedMessage ?: "SFTP"
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = s().msgUploadErrorFmt.format(msg),
                        bannerIsError = true,
                    )
                }
                repository.recordAction("ERROR", s().actSftpError, msg, false)
                return@launch
            }

            // Mandatory post-upload verification on the NAC before running install-all.sh
            ephemeral.update {
                it.copy(deployProgress = TransferProgress(true, 0.58f, s().msgRemoteVerifyProgress))
            }
            val verifyRes = sshClient.verifyRemotePackage(
                remotePath = remotePath,
                manifest = localReport.fileManifest,
                onProgress = { progress, label ->
                    ephemeral.update {
                        it.copy(deployProgress = TransferProgress(true, 0.58f + progress * 0.22f, label))
                    }
                },
                onLog = { appendLog(it) },
            )
            val remoteReport = verifyRes.getOrElse { err ->
                val msg = err.localizedMessage ?: "verify"
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = s().msgRemoteVerifyErrorFmt.format(msg),
                        bannerIsError = true,
                    )
                }
                repository.recordAction("ERROR", s().actRemoteVerifyError, msg, false)
                return@launch
            }
            ephemeral.update { it.copy(remoteVerificationReport = remoteReport) }

            if (!remoteReport.passed) {
                val detail = s().verifyMismatchSummaryFmt.format(
                    remoteReport.missingFiles.size,
                    remoteReport.sizeMismatches.size,
                    remoteReport.md5Mismatches.size,
                )
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = s().msgRemoteVerifyFailedFmt.format(detail),
                        bannerIsError = true,
                    )
                }
                repository.recordAction("VERIFY", s().actRemoteVerifyFailed, detail, false)
                return@launch
            }
            repository.recordAction(
                type = "VERIFY",
                title = s().actRemoteVerifyPassed,
                detail = "${remoteReport.matchedCount}/${remoteReport.totalChecked} • MD5${if (remoteReport.usedFallbackWarning == null) " ✓" else " (fallback)"}",
                isSuccess = true,
            )

            val preCfg = state.preInstallConfig
            val orderedTargets = targets.sorted()
            val targetPrefixes = orderedTargets.mapNotNull { id ->
                modulePrefixOf(id).takeIf { it.isNotBlank() }
            }.toSet()
            val visibleTargetPaths = state.editableConfigFiles
                .filter { it.matchesSelectedPrefixes(targetPrefixes) }
                .mapTo(mutableSetOf()) { it.relativePath }
            val scopedOverrides = preCfg.configOverrides.filterKeys { path ->
                if (state.editableConfigFiles.isNotEmpty()) {
                    path in visibleTargetPaths
                } else {
                    val topSegment = path.substringBefore('/')
                    val prefix = modulePrefixOf(topSegment)
                    prefix.isBlank() || prefix in targetPrefixes
                }
            }
            if (scopedOverrides.isNotEmpty()) {
                ephemeral.update {
                    it.copy(deployProgress = TransferProgress(true, 0.82f, s().preInstallApplyingConfigs))
                }
                val overrideRes = sshClient.applyRemoteConfigOverrides(
                    remotePath = remotePath,
                    extractedRoot = extracted,
                    overrides = scopedOverrides,
                    onLog = { appendLog(it) },
                )
                if (overrideRes.isFailure) {
                    val msg = overrideRes.exceptionOrNull()?.localizedMessage ?: "config"
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUploadErrorFmt.format(msg),
                            bannerIsError = true,
                        )
                    }
                    repository.recordAction("ERROR", s().actRemoteVerifyError, msg, false)
                    return@launch
                }
            }

            ephemeral.update {
                it.copy(deployProgress = TransferProgress(true, 0.86f, s().msgRunningInstall))
            }
            val autoClusterReply = if (
                "06" in targetPrefixes &&
                preCfg.autoAnswerClusterPrompt &&
                preCfg.clusterType != ClusterTypeChoice.ASK_DURING_INSTALL
            ) {
                preCfg.clusterType.replyValue
            } else {
                null
            }
            val installRes = sshClient.installModules(
                remotePath = remotePath,
                moduleIds = orderedTargets,
                autoClusterAnswer = autoClusterReply,
                onLog = { appendLog(it) },
                onPrompt = { prompt -> ephemeral.update { it.copy(pendingPrompt = prompt) } },
                onRunningChanged = { running -> ephemeral.update { it.copy(isScriptRunning = running) } },
            )
            if (installRes.isSuccess) {
                rescanInternal()
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = s().msgInstallSuccessFmt.format(orderedTargets.size),
                        bannerIsError = false,
                    )
                }
                repository.recordAction(
                    type = "INSTALL",
                    title = s().actInstallSuccessFmt.format(orderedTargets.size),
                    detail = orderedTargets.joinToString(", "),
                    isSuccess = true,
                )
            } else {
                val msg = installRes.exceptionOrNull()?.localizedMessage ?: "install-all.sh"
                ephemeral.update {
                    it.copy(
                        deployProgress = TransferProgress(),
                        bannerMessage = s().msgInstallFailedFmt.format(msg),
                        bannerIsError = true,
                    )
                }
                repository.recordAction("ERROR", s().actInstallError, msg, false)
            }
        }
    }

    fun uninstallModule(moduleId: String) {
        if (uiState.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            ephemeral.update {
                it.copy(deployProgress = TransferProgress(true, 0.5f, s().msgUninstallingFmt.format(moduleId)))
            }
            val remotePath = uiState.value.sshConfig.remotePath
            sshClient.uninstallModules(
                remotePath = remotePath,
                moduleIds = listOf(moduleId),
                onLog = { appendLog(it) },
                onPrompt = { prompt -> ephemeral.update { it.copy(pendingPrompt = prompt) } },
                onRunningChanged = { running -> ephemeral.update { it.copy(isScriptRunning = running) } },
            )
                .onSuccess {
                    rescanInternal()
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUninstallSuccessFmt.format(moduleId),
                            bannerIsError = false,
                        )
                    }
                    repository.recordAction("UNINSTALL", s().actUninstallSuccessFmt.format(moduleId), remotePath, true)
                }
                .onFailure { err ->
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUninstallFailedFmt.format(err.localizedMessage ?: "—"),
                            bannerIsError = true,
                        )
                    }
                    repository.recordAction("ERROR", s().actUninstallError, "$moduleId: ${err.localizedMessage}", false)
                }
        }
    }

    fun uninstallAllModules() {
        val state = uiState.value
        if (state.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        if (state.deviceInfo.waveWarning != null) {
            showBanner(s().msgWave2Blocked, isError = true)
            return
        }
        viewModelScope.launch {
            val remotePath = state.sshConfig.remotePath
            if (DeployPreflightChecker.shouldWarnUninstallVersionMismatch(state.deviceInfo)) {
                appendLog("⚠ ${s().uninstallAllVersionMismatchWarning}")
            }
            if (!state.deviceInfo.hasRemoteUninstallAll && state.localPackage?.isReadyForVerifiedDeploy == true) {
                ephemeral.update {
                    it.copy(deployProgress = TransferProgress(true, 0.1f, s().msgExtractingLocal))
                }
                val (extracted, _) = repository.extractLocalPackage().getOrElse { err ->
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = err.localizedMessage ?: s().msgExtractFailed,
                            bannerIsError = true,
                        )
                    }
                    return@launch
                }
                val uploadRes = sshClient.uploadPackage(
                    extractedRoot = extracted,
                    remotePath = remotePath,
                    onProgress = { progress, label ->
                        ephemeral.update {
                            it.copy(deployProgress = TransferProgress(true, 0.1f + progress * 0.5f, label))
                        }
                    },
                    onLog = { appendLog(it) },
                )
                if (uploadRes.isFailure) {
                    val msg = uploadRes.exceptionOrNull()?.localizedMessage ?: "SFTP"
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUploadErrorFmt.format(msg),
                            bannerIsError = true,
                        )
                    }
                    repository.recordAction("ERROR", s().actSftpError, msg, false)
                    return@launch
                }
            }

            ephemeral.update {
                it.copy(deployProgress = TransferProgress(true, 0.7f, s().msgUninstallingAll))
            }
            sshClient.uninstallAllModules(
                remotePath = remotePath,
                onLog = { appendLog(it) },
                onPrompt = { prompt -> ephemeral.update { it.copy(pendingPrompt = prompt) } },
                onRunningChanged = { running -> ephemeral.update { it.copy(isScriptRunning = running) } },
            )
                .onSuccess {
                    rescanInternal()
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUninstallAllSuccess,
                            bannerIsError = false,
                        )
                    }
                    repository.recordAction("UNINSTALL", s().actUninstallAllSuccess, remotePath, true)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "uninstall-all.sh"
                    ephemeral.update {
                        it.copy(
                            deployProgress = TransferProgress(),
                            bannerMessage = s().msgUninstallAllFailedFmt.format(msg),
                            bannerIsError = true,
                        )
                    }
                    repository.recordAction("ERROR", s().actUninstallError, "uninstall-all: $msg", false)
                }
        }
    }

    fun toggleModuleDisabled(moduleId: String, currentlyDisabled: Boolean) {
        if (uiState.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            sshClient.toggleModuleDisabled(moduleId, disable = !currentlyDisabled) { appendLog(it) }
                .onSuccess {
                    rescanInternal()
                    repository.recordAction(
                        type = "TOGGLE",
                        title = if (!currentlyDisabled) s().actPausedFmt.format(moduleId) else s().actEnabledFmt.format(moduleId),
                        detail = "/opt/nac-unchained/features/$moduleId/DISABLED",
                        isSuccess = true,
                    )
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgToggleFailed, isError = true)
                }
        }
    }

    fun runCheckClean(moduleId: String) {
        if (uiState.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            sshClient.runCheckClean(
                remotePath = uiState.value.sshConfig.remotePath,
                moduleId = moduleId,
                onLog = { appendLog(it) },
                onPrompt = { prompt -> ephemeral.update { it.copy(pendingPrompt = prompt) } },
                onRunningChanged = { running -> ephemeral.update { it.copy(isScriptRunning = running) } },
            )
                .onSuccess { showBanner(s().msgCheckCleanDoneFmt.format(moduleId), isError = false) }
                .onFailure { err -> showBanner(err.localizedMessage ?: s().msgCheckCleanFailed, isError = true) }
        }
    }

    fun rebootNacUnit() {
        if (uiState.value.sshState != SshConnectionState.CONNECTED) return
        viewModelScope.launch {
            sshClient.rebootUnit { appendLog(it) }
                .onSuccess {
                    ephemeral.update {
                        it.copy(
                            sshState = SshConnectionState.DISCONNECTED,
                            deviceInfo = NacDeviceInfo(),
                            remoteStatuses = emptyMap(),
                            bannerMessage = s().msgRebootSent,
                            bannerIsError = false,
                        )
                    }
                    repository.recordAction("REBOOT", s().actReboot, "sync && reboot", true)
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgRebootFailed, isError = true)
                }
        }
    }

    fun verifyBackups() {
        if (uiState.value.sshState != SshConnectionState.CONNECTED) {
            showBanner(s().msgNeedSsh, isError = true)
            return
        }
        viewModelScope.launch {
            sshClient.verifyBackups { appendLog(it) }
                .onSuccess { folders ->
                    ephemeral.update { state ->
                        state.copy(
                            deviceInfo = state.deviceInfo.copy(backupFolders = folders),
                            bannerMessage = if (folders.isEmpty()) {
                                s().msgBackupsEmpty
                            } else {
                                s().msgBackupsVerifiedFmt.format(folders.size)
                            },
                            bannerIsError = false,
                        )
                    }
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: s().msgBackupsFailed, isError = true)
                }
        }
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            repository.acceptDisclaimer()
        }
    }

    fun acknowledgeWave4Warning() {
        viewModelScope.launch {
            repository.saveSettings(uiState.value.settings.copy(acknowledgedWave4Warning = true))
        }
    }

    fun openSettings(show: Boolean) {
        ephemeral.update { it.copy(showSettingsSheet = show) }
    }

    fun saveSettings(settings: AppSettings, sshConfig: SshConfig) {
        viewModelScope.launch {
            applyLanguage(settings.language)
            repository.saveSettings(settings)
            repository.saveSshConfig(sshConfig)
            ephemeral.update {
                it.copy(
                    showSettingsSheet = false,
                    bannerMessage = s().msgSettingsSaved,
                    bannerIsError = false,
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        applyLanguage(language)
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun clearTerminalLogs() {
        ephemeral.update { it.copy(terminalLogs = emptyList()) }
    }

    fun clearNacNotices() {
        ephemeral.update { it.copy(nacNotices = emptyList()) }
    }

    fun clearActionHistory() {
        viewModelScope.launch { repository.clearActionLogs() }
    }

    fun dismissBanner() {
        ephemeral.update { it.copy(bannerMessage = null) }
    }

    private suspend fun rescanInternal() {
        val ids = uiState.value.modules.map { it.id }
        sshClient.rescan(uiState.value.sshConfig.remotePath, ids) { appendLog(it) }
            .onSuccess { res ->
                ephemeral.update {
                    it.copy(
                        deviceInfo = res.deviceInfo,
                        remoteStatuses = res.featureStatuses,
                    )
                }
            }
    }

    private fun appendLog(line: String) {
        val clean = line.trimEnd()
        if (clean.isBlank()) return
        val notice = classifyNacNotice(clean)
        ephemeral.update { state ->
            val updatedLogs = (state.terminalLogs + clean).takeLast(400)
            val updatedNotices = if (notice != null && state.nacNotices.none { it.text == notice.text }) {
                (state.nacNotices + notice).takeLast(30)
            } else {
                state.nacNotices
            }
            state.copy(
                terminalLogs = updatedLogs,
                nacNotices = updatedNotices,
            )
        }
    }

    private fun classifyNacNotice(line: String): NacNotice? {
        val upper = line.uppercase()
        return when {
            line.startsWith("✗") || upper.contains("CRITICAL") || upper.contains("ERROR") ||
                upper.contains("FAIL") || upper.contains("KRİTİK") || upper.contains("BAŞARISIZ") ||
                upper.contains("NO SPACE") || upper.contains("READ-ONLY") ->
                NacNotice(NacNoticeLevel.ERROR, line.removePrefix("! ").trim())

            line.startsWith("⚠") || line.startsWith("! ") || upper.contains("WARN") ||
                upper.contains("UYARI") || upper.contains("UNSUPPORTED") ||
                upper.contains("NOT TESTED") || upper.contains("BACKUP") ||
                upper.contains("DO NOT MIX") ->
                NacNotice(NacNoticeLevel.WARNING, line.removePrefix("! ").trim())

            upper.startsWith("TALİMAT") || upper.contains("REBOOT") ||
                upper.contains("YENİDEN BAŞLAT") || upper.contains("DISABLED") ||
                upper.contains("PLEASE ") || upper.contains("NOTE:") ->
                NacNotice(NacNoticeLevel.INSTRUCTION, line.trim())

            else -> null
        }
    }

    private fun showBanner(message: String, isError: Boolean) {
        ephemeral.update { it.copy(bannerMessage = message, bannerIsError = isError) }
    }

    override fun onCleared() {
        sshClient.disconnect()
        super.onCleared()
    }

    private data class PersistedBundle(
        val settings: AppSettings,
        val sshConfig: SshConfig,
        val snapshot: RepoSnapshot?,
        val localPkg: LocalPackageInfo?,
        val modules: List<NacModule>,
    )

    companion object {
        fun factory(
            repository: NacRepository,
            sshClient: NacSshClient,
            backupVaultManager: BackupVaultManager? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NacViewModel(repository, sshClient, backupVaultManager) as T
                }
            }
    }
}
