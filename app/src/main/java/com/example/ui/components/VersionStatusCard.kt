package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.LocalAppStrings
import com.example.domain.LocalPackageInfo
import com.example.domain.RepoSnapshot
import com.example.domain.UpdateAdvisory
import com.example.domain.VerifiedBaseline
import com.example.ui.AppUpdateCheckStatus
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun VersionStatusCard(
    appUpdateStatus: AppUpdateCheckStatus,
    appUpdateReport: String,
    appUpdateLastCheckedMillis: Long,
    isCheckingAppUpdate: Boolean,
    availableUpdateTag: String?,
    snapshot: RepoSnapshot?,
    isSyncingRepo: Boolean,
    onCheckAppUpdate: () -> Unit,
    onOpenAppUpdate: () -> Unit,
    onCheckUpstream: () -> Unit,
    localPackage: LocalPackageInfo? = null,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val hasUpstreamChanges = snapshot?.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES
    val isLocalOutdated = localPackage != null && !localPackage.matchesVerifiedBaseline

    CockpitCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = s.versionCardTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Row 1: Manager App self-version & check status
            val managerAccent = when (appUpdateStatus) {
                AppUpdateCheckStatus.UP_TO_DATE -> MaterialTheme.colorScheme.tertiary
                AppUpdateCheckStatus.UPDATE_AVAILABLE -> MaterialTheme.colorScheme.secondary
                AppUpdateCheckStatus.ERROR, AppUpdateCheckStatus.REPO_MISSING -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
            val managerIcon = when (appUpdateStatus) {
                AppUpdateCheckStatus.UP_TO_DATE -> Icons.Rounded.CheckCircle
                AppUpdateCheckStatus.UPDATE_AVAILABLE -> Icons.Rounded.SystemUpdate
                AppUpdateCheckStatus.ERROR, AppUpdateCheckStatus.REPO_MISSING -> Icons.Rounded.ErrorOutline
                else -> Icons.Rounded.SystemUpdate
            }
            val managerStatusText = when (appUpdateStatus) {
                AppUpdateCheckStatus.IDLE -> s.appStatusIdle
                AppUpdateCheckStatus.CHECKING -> s.appStatusChecking
                AppUpdateCheckStatus.UP_TO_DATE -> s.appStatusUpToDateFmt.format(BuildConfig.VERSION_NAME)
                AppUpdateCheckStatus.UPDATE_AVAILABLE -> s.appStatusUpdateAvailableFmt.format(availableUpdateTag.orEmpty())
                AppUpdateCheckStatus.REPO_MISSING -> s.appStatusRepoMissing
                AppUpdateCheckStatus.ERROR -> s.appStatusErrorFmt.format(appUpdateReport.ifBlank { "HTTP" })
            }
            val managerMeta = buildString {
                append("v${BuildConfig.VERSION_NAME}")
                if (appUpdateLastCheckedMillis > 0L) {
                    append(" • ${formatTimestamp(appUpdateLastCheckedMillis, s.langCode, s.labelNotYet)}")
                }
            }

            VersionCheckRow(
                icon = managerIcon,
                accent = managerAccent,
                title = s.managerVersionLabel,
                versionMeta = managerMeta,
                statusText = managerStatusText,
                isBusy = isCheckingAppUpdate,
                actionLabel = if (appUpdateStatus == AppUpdateCheckStatus.UPDATE_AVAILABLE && !availableUpdateTag.isNullOrBlank()) {
                    s.btnOpenUpdate
                } else {
                    s.btnCheckShort
                },
                onAction = if (appUpdateStatus == AppUpdateCheckStatus.UPDATE_AVAILABLE && !availableUpdateTag.isNullOrBlank()) {
                    onOpenAppUpdate
                } else {
                    onCheckAppUpdate
                },
                testTag = "overview_check_app_update_button",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Row 2: Upstream nac_unchained baseline & check status
            val upstreamAccent = when {
                isLocalOutdated -> MaterialTheme.colorScheme.error
                hasUpstreamChanges -> MaterialTheme.colorScheme.secondary
                localPackage?.isReadyForVerifiedDeploy == true -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            }
            val upstreamStatusText = when {
                isSyncingRepo -> s.btnChecking
                hasUpstreamChanges -> {
                    val tag = snapshot?.latestRelease?.tagName ?: snapshot?.latestCommitSha?.take(7).orEmpty()
                    s.appStatusUpdateAvailableFmt.format(tag) + " • " +
                        s.upstreamInfoOnlyNoteFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG)
                }
                isLocalOutdated -> s.localPkgOutdatedShortFmt.format(
                    localPackage?.branch.orEmpty().ifBlank { "?" },
                    VerifiedBaseline.VERIFIED_RELEASE_TAG,
                )
                snapshot == null || snapshot.lastCheckedMillis <= 0L -> s.appStatusIdle
                localPackage?.isReadyForVerifiedDeploy == true -> s.msgRepoCompatibleFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG)
                else -> "${VerifiedBaseline.VERIFIED_RELEASE_TAG} • ${s.pkgNotDownloaded}"
            }
            val upstreamMeta = buildString {
                append(VerifiedBaseline.VERIFIED_RELEASE_TAG)
                if (snapshot != null && snapshot.lastCheckedMillis > 0L) {
                    append(" • ${formatTimestamp(snapshot.lastCheckedMillis, s.langCode, s.labelNotYet)}")
                }
            }

            VersionCheckRow(
                icon = Icons.Rounded.Verified,
                accent = upstreamAccent,
                title = s.upstreamVersionLabel,
                versionMeta = upstreamMeta,
                statusText = upstreamStatusText,
                isBusy = isSyncingRepo,
                actionLabel = s.btnCheckShort,
                onAction = onCheckUpstream,
                testTag = "overview_check_upstream_button",
            )
        }
    }
}

@Composable
private fun VersionCheckRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    versionMeta: String,
    statusText: String,
    isBusy: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = versionMeta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledTonalButton(
            onClick = onAction,
            enabled = !isBusy,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag),
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text(actionLabel, maxLines = 1)
        }
    }
}
