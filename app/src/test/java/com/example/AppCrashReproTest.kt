package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.stringsFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCrashReproTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun verifyAllFormatStringsInAllLanguages() {
        for (lang in listOf(AppLanguage.TR, AppLanguage.EN, AppLanguage.FR, AppLanguage.RU)) {
            val s: AppStrings = stringsFor(lang)
            s.quickModulesSub.format(10, 3)
            s.selectedCountFmt.format(3)
            s.btnDeploySelectedFmt.format(3)
            s.btnPrepareSelectedFmt.format(3)
            s.btnIncludeInstalledFmt.format(2, "01, 02")
            s.remoteVerifyPassedFmt.format(50, 50)
            s.btnInstallToCarFmt.format(3)
            s.noticesTitleFmt.format(2)
            s.safetyIntroFmt.format(3)
            s.verifyMismatchSummaryFmt.format(1, 2, 3)
            s.preInstallSummaryFmt.format("Keep Existing", 2)
            s.preInstallSelectedSummaryFmt.format(3, 1)
            s.preInstallDefaultValueFmt.format("0 0 0 0")
            s.preInstallOverridesCountFmt.format(2)
            s.msgUpstreamChangesFmt.format("v1.7")
            s.msgRepoCompatibleFmt.format("Nac_Unchained_v2.2")
            s.msgRepoSyncFailedFmt.format("err")
            s.msgDownloadVerifiedFmt.format(42, "abcd1234")
            s.msgDownloadFailedFmt.format("err")
            s.msgVerifyPassedFmt.format(42)
            s.msgVerifyFailedFmt.format("err")
            s.msgExportSuccessFmt.format(512)
            s.msgAddedInstalledFmt.format(2)
            s.msgSshConnectFailedFmt.format("err")
            s.msgScanFoundFmt.format(1, "192.168.4.2")
            s.msgScanNoneFmt.format(22)
            s.msgUploadErrorFmt.format("err")
            s.msgRemoteVerifyErrorFmt.format("err")
            s.msgRemoteVerifyFailedFmt.format("missing=1")
            s.msgInstallSuccessFmt.format(3)
            s.msgInstallFailedFmt.format("err")
            s.msgUninstallingFmt.format("01_AA_AutoStart")
            s.msgUninstallSuccessFmt.format("01_AA_AutoStart")
            s.msgUninstallFailedFmt.format("err")
            s.msgCheckCleanDoneFmt.format("01_AA_AutoStart")
            s.msgBackupsVerifiedFmt.format(3)
            s.actInstallSuccessFmt.format(3)
            s.actUninstallSuccessFmt.format("01_AA_AutoStart")
            s.actPausedFmt.format("01_AA_AutoStart")
            s.actEnabledFmt.format("01_AA_AutoStart")
            s.sshAuthFailErrorFmt.format("192.168.4.2", 22)
            s.sshAlgoFailErrorFmt.format("192.168.4.2", 22)
            s.sshHandshakeTimeoutErrorFmt.format("192.168.4.2", 22)
            s.sshTimeoutErrorFmt.format("192.168.4.2", 22)
            s.sshRefusedErrorFmt.format("192.168.4.2", 22)
            s.sshNoRouteErrorFmt.format("192.168.4.2")
            s.sshUnknownHostErrorFmt.format("192.168.4.2")
            s.appUpdateCurrentVsNewFmt.format("23.0", 23, "v24.0-b24")
            s.appUpdateSizeFmt.format("12.3 MB")
            s.msgAppUpToDateFmt.format("23.0", 23)
            s.msgAppUpdateCheckFailedFmt.format("HTTP 404")
            s.uninstallAllDialogBodyFmt.format(3, "01_AA_AutoStart, 02_Wireless_AA_CarPlay")
            s.msgUninstallAllFailedFmt.format("exit 1")
            s.labelInstalledVersionFmt.format("v2.0")
            s.finalConfirmBodyFmt.format(3)
            s.finalConfirmMetaFmt.format(3, 1, 2, "v2.2")
            s.uninstallAllBackupStatusFmt.format(2)
            s.activityLogCountFmt.format(12)
            s.quickInstallSub.format(10, 3)
            s.pkgOutdatedPromptFmt.format("Nac_Unchained_v2.1", "Nac_Unchained_v2.2")
            s.btnDownloadVerifiedFmt.format("Nac_Unchained_v2.2")
            s.upstreamInfoOnlyNoteFmt.format("Nac_Unchained_v2.2")
            s.localPkgOutdatedShortFmt.format("Nac_Unchained_v2.1", "Nac_Unchained_v2.2")
            s.preInstallModuleConfigsTitleFmt.format(4)
        }
    }

    @Test
    fun navigateAllScreensAndSettingsSheetWithoutCrash() {
        composeRule.waitForIdle()
        // Accept disclaimer if visible
        if (composeRule.onAllNodesWithTag("accept_disclaimer_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("accept_disclaimer_button").performClick()
            composeRule.waitForIdle()
        }

        // Visit Unit
        composeRule.onNodeWithTag("nav_unit").performClick()
        composeRule.waitForIdle()

        // Visit Install
        composeRule.onNodeWithTag("nav_install").performClick()
        composeRule.waitForIdle()

        // Visit Uninstall (always-visible tools even offline)
        composeRule.onNodeWithTag("nav_uninstall").performClick()
        composeRule.waitForIdle()

        // Visit Info and all 4 sub-tabs
        composeRule.onNodeWithTag("nav_info").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_tab_about").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_tab_help").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("help_tab_troubleshoot").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_tab_changelog").performClick()
        composeRule.waitForIdle()

        // Open SettingsSheet and tap shortcuts
        composeRule.onNodeWithTag("topbar_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_open_help_button").performClick()
        composeRule.waitForIdle()
    }
}
