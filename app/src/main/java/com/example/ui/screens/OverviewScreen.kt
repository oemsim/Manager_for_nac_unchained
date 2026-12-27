package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.LocalAppStrings
import com.example.domain.SshConnectionState
import com.example.domain.UpdateAdvisory
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.Wave4WarningBanner
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun OverviewScreen(
    state: NacUiState,
    onSyncRepo: () -> Unit,
    onDownloadPackage: () -> Unit,
    onVerifyPackage: () -> Unit,
    onExportUsb: () -> Unit,
    onOpenGitHub: (String) -> Unit,
    onNavigateModules: () -> Unit,
    onNavigateDeploy: () -> Unit,
    onNavigateUpdates: () -> Unit,
    onDismissWaveWarning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_nac_hero_1798263374297)
    } else null

    val s = LocalAppStrings.current
    val snap = state.snapshot
    val pkg = state.localPackage
    val repoUrl = snap?.htmlUrl ?: VerifiedBaseline.REPO_URL
    val hasUpstreamNotice = snap?.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES
    val isVerified = pkg != null && pkg.hasFrameworkFolder && pkg.integrityPassed

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Clean Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AsyncImage(
                    model = R.drawable.img_nac_hero_1798263374297,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.5f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.55f),
                                    Color(0xFF0B0E14).copy(alpha = 0.94f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = VerifiedBaseline.APP_TITLE,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            text = if (hasUpstreamNotice) s.pillNewVersion else s.pillCompatibleV16,
                            containerColor = if (hasUpstreamNotice) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
                            },
                            contentColor = if (hasUpstreamNotice) {
                                Color(0xFFFFD8A8)
                            } else {
                                Color(0xFFA5F3C7)
                            },
                            leadingDot = true,
                        )
                        Text(
                            text = "Wave 4 • HW19/HW21",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }

        // Upstream Advisory Banner (only when GitHub actually has changes)
        if (hasUpstreamNotice && snap != null) {
            item {
                CockpitCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${s.newUpstreamTitle} • ${snap.latestRelease?.tagName ?: snap.latestCommitSha.take(7)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = s.newUpstreamBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onNavigateUpdates,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(s.openDetailsLicense, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onOpenGitHub(snap.latestRelease?.htmlUrl ?: repoUrl) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.openGitHub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Dismissible Wave 4 Warning (only until acknowledged)
        if (!state.settings.acknowledgedWave4Warning) {
            item {
                Wave4WarningBanner(
                    title = s.waveWarningTitle,
                    body = s.waveWarningBody,
                    onDismiss = onDismissWaveWarning,
                )
            }
        }

        // 2. Compact 2-Tile Status Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    label = s.metricModules,
                    value = "${state.modules.size}",
                    icon = Icons.Rounded.Extension,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = s.metricVehicle,
                    value = when (state.sshState) {
                        SshConnectionState.CONNECTED -> "${state.installedCount} ${s.statusInstalledShort}"
                        SshConnectionState.CONNECTING -> s.statusConnecting
                        else -> s.statusDisconnected
                    },
                    icon = Icons.Rounded.DirectionsCar,
                    accent = if (state.sshState == SshConnectionState.CONNECTED) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. Unified Package & Update Card
        item {
            CockpitCard(
                borderColor = when {
                    pkg != null && !isVerified -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                    isVerified -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = when {
                                    isVerified -> MaterialTheme.colorScheme.tertiary
                                    pkg != null -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = when {
                                    pkg == null -> s.compatCardTitle
                                    isVerified -> s.pkgVerified
                                    else -> s.pkgFailedLocked
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pkg != null && !isVerified) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(VerifiedBaseline.VERIFIED_RELEASE_TAG)
                            if (pkg != null) {
                                append(" • ${pkg.fileCount} • ${formatFileSize(pkg.sizeBytes)}")
                            } else {
                                append(" • ${s.pkgNotDownloaded}")
                            }
                            if (snap != null) {
                                append("\n${s.lastCheckedLabel}: ${formatTimestamp(snap.lastCheckedMillis, s.langCode, s.labelNotYet)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (pkg != null && pkg.integrityIssues.isNotEmpty()) {
                        Text(
                            text = pkg.integrityIssues.joinToString("\n• ", prefix = "• "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (state.downloadProgress.isActive) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Text(
                                text = state.downloadProgress.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onDownloadPackage,
                            enabled = !state.downloadProgress.isActive,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_package_button"),
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.btnDownloadBase, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onSyncRepo,
                            enabled = !state.isSyncingRepo,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sync_repo_button"),
                        ) {
                            if (state.isSyncingRepo) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.isSyncingRepo) s.btnChecking else s.btnCheck,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Subtle secondary actions row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = onVerifyPackage,
                            enabled = pkg != null && !state.downloadProgress.isActive,
                            modifier = Modifier.testTag("verify_local_package_button"),
                        ) {
                            Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnVerify, maxLines = 1)
                        }
                        TextButton(
                            onClick = onExportUsb,
                            enabled = isVerified,
                            modifier = Modifier.testTag("export_usb_button"),
                        ) {
                            Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnUsb, maxLines = 1)
                        }
                        TextButton(
                            onClick = { onOpenGitHub(repoUrl) },
                            modifier = Modifier.testTag("open_github_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GitHub", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4. Single Grouped Quick Navigation Card
        item {
            CockpitCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    QuickNavRow(
                        title = s.quickModulesTitle,
                        subtitle = s.quickModulesSub.format(state.modules.size, state.selectedModuleIds.size),
                        icon = Icons.Rounded.Extension,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateModules,
                        testTag = "quick_nav_modules",
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    QuickNavRow(
                        title = s.quickDeployTitle,
                        subtitle = s.quickDeploySub,
                        icon = Icons.Rounded.Lan,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = onNavigateDeploy,
                        testTag = "quick_nav_deploy",
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    QuickNavRow(
                        title = s.quickUpdatesTitle,
                        subtitle = "${VerifiedBaseline.LICENSE_TITLE} • Omelnyk55 & ludwig-v",
                        icon = Icons.Rounded.Gavel,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onNavigateUpdates,
                        testTag = "quick_nav_updates",
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(MaterialTheme.shapes.small)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
