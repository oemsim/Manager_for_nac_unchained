package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.LocalAppStrings
import com.example.domain.UpdateAdvisory
import com.example.domain.UpstreamCompatReporter
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState
import com.example.ui.components.ChangelogSection
import com.example.ui.components.CockpitCard
import com.example.ui.components.HelpGuideContent
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UpstreamCompatCard
import com.example.ui.components.Wave4WarningBanner
import com.example.ui.components.formatIsoShort
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun UpdatesScreen(
    state: NacUiState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onSyncRepo: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val snap = state.snapshot
    val releasesUrl = snap?.latestRelease?.htmlUrl ?: VerifiedBaseline.RELEASES_URL
    val hasChanges = snap?.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES

    val tabs = listOf(
        Triple(s.updatesTabStatus, Icons.Rounded.Update, "updates_tab_status"),
        Triple(s.updatesTabAbout, Icons.Rounded.Info, "updates_tab_about"),
        Triple(s.updatesTabHelp, Icons.AutoMirrored.Rounded.HelpOutline, "updates_tab_help"),
        Triple(s.updatesTabHistory, Icons.Rounded.History, "updates_tab_history"),
        Triple(s.updatesTabChangelog, Icons.Rounded.AutoAwesome, "updates_tab_changelog"),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Segmented section selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.size) { index ->
                    val (label, icon, tag) = tabs[index]
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { onTabSelected(index) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag(tag),
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Version Compatibility & Notify-Only Policy Card
                item {
                    CockpitCard(
                        borderColor = if (hasChanges) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasChanges) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (hasChanges) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.compatPolicyTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Manager v${BuildConfig.VERSION_NAME} • ${s.verifiedCompiledNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            StatusPill(
                                text = if (hasChanges) s.pillNewVersionManager else s.verifiedBadge,
                                containerColor = if (hasChanges) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = if (hasChanges) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                leadingDot = true,
                            )

                            Text(
                                text = if (hasChanges) s.compatPolicyChanges else s.compatPolicyMatch,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (!hasChanges) {
                                Text(
                                    text = s.verifiedReleaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.preInstallLatestRepoNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = "${VerifiedBaseline.SUPPORTED_HARDWARE}\nFW: ${VerifiedBaseline.TESTED_FIRMWARES.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onSyncRepo,
                                    enabled = !state.isSyncingRepo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_sync_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.btnCheckNow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onOpenUrl(releasesUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("updates_open_releases_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.btnGitHubManual, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Read-only Upstream Compatibility Report
                item {
                    UpstreamCompatCard(
                        report = UpstreamCompatReporter.evaluate(snap),
                        releaseUrl = releasesUrl,
                        onOpenUrl = onOpenUrl,
                    )
                }

                // Latest Release (informational)
                snap?.latestRelease?.let { release ->
                    item {
                        CockpitCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.NewReleases, null, tint = MaterialTheme.colorScheme.secondary)
                                        Text(
                                            text = release.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    val matchesVerified = VerifiedBaseline.matchesVerifiedTag(release.tagName)
                                    StatusPill(
                                        text = if (matchesVerified) "✓ ${release.tagName}" else release.tagName,
                                        containerColor = if (matchesVerified) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        contentColor = if (matchesVerified) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        leadingDot = matchesVerified,
                                    )
                                }
                                if (release.body.isNotBlank()) {
                                    Text(
                                        text = release.body.take(280),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Commit Feed (Read-only informational)
                item {
                    SectionHeader(title = s.commitsTitle)
                }

                if (state.commits.isEmpty()) {
                    item {
                        CockpitCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Commit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp),
                                )
                                Text(
                                    text = s.emptyCommitsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.emptyCommitsBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.commits, key = { it.sha }) { commit ->
                        CockpitCard(onClick = { onOpenUrl(commit.htmlUrl) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Commit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = commit.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${commit.shortSha}  •  ${commit.author}  •  ${formatIsoShort(commit.dateIso)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Permanent Disclaimer & Recorded Consent
                item {
                    val consentNote = if (state.settings.disclaimerAccepted && state.settings.disclaimerAcceptedAtMillis > 0L) {
                        "\n\n✓ ${s.consentRecordedLabel}: ${formatTimestamp(state.settings.disclaimerAcceptedAtMillis, s.langCode, s.labelNotYet)} (v${VerifiedBaseline.DISCLAIMER_VERSION})"
                    } else ""
                    Wave4WarningBanner(
                        title = s.disclaimerTitle,
                        body = s.disclaimerBody + consentNote,
                        isCritical = true,
                    )
                }

                // License Card (PolyForm Noncommercial 1.0.0)
                item {
                    CockpitCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Gavel, null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = s.licenseLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = VerifiedBaseline.LICENSE_TITLE,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = s.licenseSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { onOpenUrl(VerifiedBaseline.LICENSE_URL) },
                                modifier = Modifier.testTag("open_license_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.licenseOpenButton)
                            }
                        }
                    }
                }

                // Credits Card (fully localized display names & roles)
                item {
                    CockpitCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Group, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = s.creditsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            VerifiedBaseline.CREDITS.forEachIndexed { idx, entry ->
                                val localizedName = s.creditName(entry.name)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = localizedName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = s.creditRoles[entry.name] ?: entry.role,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (entry.url != null) {
                                        IconButton(onClick = { onOpenUrl(entry.url) }) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = "$localizedName GitHub",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                if (idx < VerifiedBaseline.CREDITS.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Full Help, Troubleshooting & FAQ Guide
                item {
                    HelpGuideContent(compact = false)
                }
            }

            4 -> {
                // In-app Changelog aligned with CHANGELOG.md
                item {
                    ChangelogSection(onOpenUrl = onOpenUrl)
                }
            }

            else -> {
                // Local Action History
                item {
                    SectionHeader(
                        title = s.historyTitle,
                        trailing = {
                            if (state.actionLogs.isNotEmpty()) {
                                IconButton(onClick = onClearHistory) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = s.btnClear)
                                }
                            }
                        },
                    )
                }

                if (state.actionLogs.isEmpty()) {
                    item {
                        CockpitCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp),
                                )
                                Text(
                                    text = s.emptyHistoryTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.emptyHistoryBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.actionLogs, key = { it.id }) { item ->
                        CockpitCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (item.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (item.isSuccess) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${item.detail} • ${formatTimestamp(item.timestampMillis, s.langCode, s.labelNotYet)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
