package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.AppUpdateChecker
import com.example.domain.LocalAppStrings
import com.example.domain.SshConnectionState
import com.example.domain.UpdateAdvisory
import com.example.domain.VerifiedBaseline
import com.example.domain.stringsFor
import com.example.ui.NacViewModel
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.InteractivePromptCard
import com.example.ui.screens.InstallScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.UninstallScreen
import com.example.ui.screens.UnitScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.NacUnchainedTheme

private enum class NacTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    UNIT("unit", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar),
    INSTALL("install", Icons.Rounded.Download, Icons.Outlined.Download),
    UNINSTALL("uninstall", Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices),
    INFO("info", Icons.Rounded.Info, Icons.Outlined.Info);

    fun label(s: AppStrings): String = when (this) {
        HOME -> s.tabOverview
        UNIT -> s.tabUnit
        INSTALL -> s.tabInstall
        UNINSTALL -> s.tabUninstall
        INFO -> s.tabInfo
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NacUnchainedApp).container
        setContent {
            val viewModel: NacViewModel = viewModel(
                factory = NacViewModel.factory(
                    container.nacRepository,
                    container.sshClient,
                    container.backupVaultManager,
                )
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val appStrings = remember(state.settings.language) { stringsFor(state.settings.language) }

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                NacUnchainedTheme(themeMode = state.settings.themeMode) {
                    NacRootApp(state = state, viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NacRootApp(
    state: com.example.ui.NacUiState,
    viewModel: NacViewModel,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(NacTab.HOME) }
    var updatesTab by rememberSaveable { mutableIntStateOf(0) }
    var showLangMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = currentTab != NacTab.HOME) {
        currentTab = NacTab.HOME
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportPackageToUri(uri)
        }
    }

    var activeBackupToExport by remember { mutableStateOf<com.example.data.local.LocalBackupRecord?>(null) }
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri: Uri? ->
        val record = activeBackupToExport
        activeBackupToExport = null
        if (uri != null && record != null) {
            viewModel.exportBackupToUri(context, record, uri)
        }
    }
    androidx.compose.runtime.LaunchedEffect(state.pendingExternalExportBackup?.id) {
        val pending = state.pendingExternalExportBackup ?: return@LaunchedEffect
        viewModel.consumePendingExternalExportBackup()
        activeBackupToExport = pending
        backupExportLauncher.launch(pending.fileName)
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val safeUri = Uri.parse(url)
            if (safeUri.scheme == "https" || safeUri.scheme == "http") {
                context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
            }
        }
    }

    val triggerExport: () -> Unit = {
        val suggested = "nac_unchained-${VerifiedBaseline.VERIFIED_RELEASE_TAG}.zip"
        exportLauncher.launch(suggested)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentTab.label(s),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${VerifiedBaseline.REPO_NAME} • ${VerifiedBaseline.VERIFIED_RELEASE_TAG}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showLangMenu = true },
                                modifier = Modifier.testTag("topbar_language_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = s.cdLanguage,
                                )
                            }
                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false },
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    val label = if (lang == AppLanguage.SYSTEM) {
                                        "${s.autoLanguageLabel} (${lang.resolve().nativeLabel})"
                                    } else {
                                        lang.nativeLabel
                                    }
                                    val selected = state.settings.language == lang
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        leadingIcon = {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        },
                                        onClick = {
                                            showLangMenu = false
                                            viewModel.setLanguage(lang)
                                        },
                                        modifier = Modifier.testTag("lang_menu_${lang.code}"),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { viewModel.syncRepository() },
                            modifier = Modifier.testTag("topbar_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = s.cdRefreshRepo,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openSettings(true) },
                            modifier = Modifier.testTag("topbar_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = s.cdSettings,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        NacTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val badgeCount = when (tab) {
                                NacTab.INFO -> if (state.snapshot?.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES) 1 else 0
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) Badge { Text("$badgeCount") }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label(s),
                                        )
                                    }
                                },
                                label = { Text(tab.label(s), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        NacTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label(s),
                                    )
                                },
                                label = { Text(tab.label(s), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        AnimatedVisibility(visible = state.bannerMessage != null) {
                            state.bannerMessage?.let { msg ->
                                InlineStatusBanner(
                                    message = msg,
                                    isError = state.bannerIsError,
                                    onDismiss = viewModel::dismissBanner,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }

                        AnimatedVisibility(visible = state.pendingPrompt != null) {
                            state.pendingPrompt?.let { prompt ->
                                InteractivePromptCard(
                                    prompt = prompt,
                                    onSendReply = viewModel::sendInteractiveReply,
                                    onAbort = viewModel::interruptRunningScript,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }

                        when (currentTab) {
                            NacTab.HOME -> OverviewScreen(
                                state = state,
                                onSyncRepo = { viewModel.syncRepository() },
                                onCheckAppUpdate = { viewModel.checkForAppUpdate(silent = false) },
                                onOpenAppUpdate = viewModel::reopenAvailableAppUpdate,
                                onDownloadPackage = viewModel::downloadLatestPackage,
                                onVerifyPackage = viewModel::verifyLocalPackage,
                                onExportUsb = triggerExport,
                                onOpenGitHub = openExternalUrl,
                                onNavigateUnit = { currentTab = NacTab.UNIT },
                                onNavigateInstall = { currentTab = NacTab.INSTALL },
                                onNavigateUninstall = { currentTab = NacTab.UNINSTALL },
                                onNavigateInfo = { currentTab = NacTab.INFO },
                                onDismissWaveWarning = viewModel::acknowledgeWave4Warning,
                            )

                            NacTab.UNIT -> UnitScreen(
                                state = state,
                                onConnectSsh = { viewModel.connectAndScan(it) },
                                onDisconnectSsh = viewModel::disconnectSsh,
                                onScanNetwork = viewModel::scanNetworkForNac,
                                onVerifyBackups = viewModel::verifyBackups,
                                onRebootNac = viewModel::rebootNacUnit,
                                onClearLogs = viewModel::clearTerminalLogs,
                                onClearNotices = viewModel::clearNacNotices,
                                onSendInteractiveReply = viewModel::sendInteractiveReply,
                                onAbortScript = viewModel::interruptRunningScript,
                                onPullAndSaveBackup = viewModel::pullAndArchiveBackups,
                                onExportBackupExternal = { rec ->
                                    activeBackupToExport = rec
                                    backupExportLauncher.launch(rec.fileName)
                                },
                                onVerifyLocalBackup = viewModel::verifyLocalBackup,
                                onDeleteLocalBackup = viewModel::deleteLocalBackup,
                                onRunFeatureStatus = viewModel::runFeatureApplyStatus,
                                onRunAllCheckClean = viewModel::runAllCheckClean,
                            )

                            NacTab.INSTALL -> InstallScreen(
                                state = state,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleSelect = viewModel::toggleModuleSelection,
                                onSelectRecommended = viewModel::selectRecommendedModules,
                                onClearSelection = viewModel::clearModuleSelection,
                                onInspectModule = viewModel::inspectModule,
                                onDownloadPackage = viewModel::downloadLatestPackage,
                                onVerifyPackage = viewModel::verifyLocalPackage,
                                onExportUsb = triggerExport,
                                onDeploySelected = viewModel::deploySelectedModules,
                                onIncludeInstalledModules = viewModel::addInstalledModulesToSelection,
                                onSelectClusterType = viewModel::updateClusterTypeChoice,
                                onToggleAutoAnswerCluster = viewModel::updateAutoAnswerClusterPrompt,
                                onUpdateConfigOverride = viewModel::updateConfigOverride,
                                onResetConfigOverrides = viewModel::resetConfigOverrides,
                                onResetConfigOverridesForFiles = viewModel::resetConfigOverridesForFiles,
                                onConsumeDeployConfirmRequest = viewModel::consumeDeployConfirmationRequest,
                                onClearLogs = viewModel::clearTerminalLogs,
                                onClearNotices = viewModel::clearNacNotices,
                                onSendInteractiveReply = viewModel::sendInteractiveReply,
                                onAbortScript = viewModel::interruptRunningScript,
                                onNavigateUnit = { currentTab = NacTab.UNIT },
                                onOpenUrl = openExternalUrl,
                            )

                            NacTab.UNINSTALL -> UninstallScreen(
                                state = state,
                                onToggleDisabled = viewModel::toggleModuleDisabled,
                                onUninstallModule = viewModel::uninstallModule,
                                onRunCheckClean = viewModel::runCheckClean,
                                onRunAllCheckClean = viewModel::runAllCheckClean,
                                onRunFeatureStatus = viewModel::runFeatureApplyStatus,
                                onUninstallAll = viewModel::uninstallAllModules,
                                onNavigateUnit = { currentTab = NacTab.UNIT },
                                onClearLogs = viewModel::clearTerminalLogs,
                                onClearNotices = viewModel::clearNacNotices,
                                onSendInteractiveReply = viewModel::sendInteractiveReply,
                                onAbortScript = viewModel::interruptRunningScript,
                            )

                            NacTab.INFO -> UpdatesScreen(
                                state = state,
                                selectedTab = updatesTab,
                                onTabSelected = { updatesTab = it },
                                onSyncRepo = { viewModel.syncRepository() },
                                onOpenUrl = openExternalUrl,
                                onClearHistory = viewModel::clearActionHistory,
                            )
                        }
                    }
                }
            }
        }

        if (state.showSettingsSheet) {
            SettingsSheet(
                settings = state.settings,
                sshConfig = state.sshConfig,
                isCheckingAppUpdate = state.isCheckingAppUpdate,
                onCheckAppUpdate = { repoInput ->
                    viewModel.checkForAppUpdate(silent = false, overrideRepo = repoInput)
                },
                onSave = viewModel::saveSettings,
                onOpenHelp = {
                    viewModel.openSettings(false)
                    updatesTab = 2
                    currentTab = NacTab.INFO
                },
                onOpenLegal = {
                    viewModel.openSettings(false)
                    updatesTab = 1
                    currentTab = NacTab.INFO
                },
                onOpenChangelog = {
                    viewModel.openSettings(false)
                    updatesTab = 4
                    currentTab = NacTab.INFO
                },
                onDismiss = { viewModel.openSettings(false) },
            )
        }

        val pendingUpdate = state.availableAppUpdate
        if (pendingUpdate != null && state.settings.disclaimerAccepted) {
            val sizeText = AppUpdateChecker.formatFileSizeMb(pendingUpdate.apkSizeBytes)
            AlertDialog(
                onDismissRequest = viewModel::dismissAppUpdate,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = {
                    Text(
                        text = s.appUpdateDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = s.appUpdateCurrentVsNewFmt.format(
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE,
                                pendingUpdate.tagName,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (pendingUpdate.isPrerelease) {
                            Text(
                                text = s.appUpdatePrereleaseBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (!pendingUpdate.apkFileName.isNullOrBlank()) {
                            val fileLabel = if (sizeText.isNotBlank()) {
                                "${pendingUpdate.apkFileName} • ${s.appUpdateSizeFmt.format(sizeText)}"
                            } else {
                                pendingUpdate.apkFileName
                            }
                            Text(
                                text = fileLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (sizeText.isNotBlank()) {
                            Text(
                                text = s.appUpdateSizeFmt.format(sizeText),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (pendingUpdate.notes.isNotBlank()) {
                            Text(
                                text = pendingUpdate.notes.take(800),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = s.appUpdateBrowserNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::dismissAppUpdate,
                        modifier = Modifier.testTag("app_update_dialog_later"),
                    ) {
                        Text(s.appUpdateLater)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (AppUpdateChecker.isSafeGitHubUrl(pendingUpdate.downloadUrl)) {
                                openExternalUrl(pendingUpdate.downloadUrl)
                            }
                            viewModel.dismissAppUpdate()
                        },
                        modifier = Modifier.testTag("app_update_dialog_accept"),
                    ) {
                        Text(s.appUpdateAccept)
                    }
                },
            )
        }

        if (state.isSettingsLoaded && !state.settings.disclaimerAccepted) {
            AlertDialog(
                onDismissRequest = {},
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                ),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                },
                title = {
                    Text(
                        text = s.disclaimerTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = s.disclaimerBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = s.verifiedCompiledNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${s.licenseLabel}: ${VerifiedBaseline.LICENSE_TITLE}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = s.disclaimerConsentNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::acceptDisclaimer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("accept_disclaimer_button"),
                    ) {
                        Text(s.disclaimerAcceptButton)
                    }
                },
            )
        }
    }
}
