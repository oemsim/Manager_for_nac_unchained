package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.ClusterTypeChoice
import com.example.domain.LocalPackageInfo
import com.example.domain.PreInstallConfig
import com.example.domain.RepoRelease
import com.example.domain.RepoSnapshot
import com.example.domain.SshConfig
import com.example.domain.ThemeMode
import org.json.JSONObject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nac_unchained_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val repoOwner = stringPreferencesKey("repo_owner")
        val repoName = stringPreferencesKey("repo_name")
        val repoBranch = stringPreferencesKey("repo_branch")
        val autoCheck = booleanPreferencesKey("auto_check")
        val appUpdateRepo = stringPreferencesKey("app_update_repo")
        val autoCheckAppUpdates = booleanPreferencesKey("auto_check_app_updates")
        val themeMode = stringPreferencesKey("theme_mode")
        val appLanguage = stringPreferencesKey("app_language")
        val ackWave4 = booleanPreferencesKey("ack_wave4")
        val disclaimerAccepted = booleanPreferencesKey("disclaimer_accepted")
        val disclaimerAcceptedAt = longPreferencesKey("disclaimer_accepted_at")
        val disclaimerAcceptedVersion = intPreferencesKey("disclaimer_accepted_version")

        val sshHost = stringPreferencesKey("ssh_host")
        val sshPort = intPreferencesKey("ssh_port")
        val sshUser = stringPreferencesKey("ssh_user")
        val sshPasswordEnc = stringPreferencesKey("ssh_password_enc")
        val sshRememberPassword = booleanPreferencesKey("ssh_remember_password")
        val sshRemotePath = stringPreferencesKey("ssh_remote_path")

        val snapDescription = stringPreferencesKey("snap_description")
        val snapStars = intPreferencesKey("snap_stars")
        val snapIssues = intPreferencesKey("snap_issues")
        val snapLicense = stringPreferencesKey("snap_license")
        val snapSha = stringPreferencesKey("snap_sha")
        val snapMsg = stringPreferencesKey("snap_msg")
        val snapDate = stringPreferencesKey("snap_date")
        val snapHtmlUrl = stringPreferencesKey("snap_html_url")
        val snapLastChecked = longPreferencesKey("snap_last_checked")
        val snapReadme = stringPreferencesKey("snap_readme")
        val baselineSha = stringPreferencesKey("baseline_sha")
        val upstreamNewMods = stringPreferencesKey("upstream_new_mods")
        val upstreamRemovedMods = stringPreferencesKey("upstream_removed_mods")

        val relTag = stringPreferencesKey("rel_tag")
        val relName = stringPreferencesKey("rel_name")
        val relBody = stringPreferencesKey("rel_body")
        val relDate = stringPreferencesKey("rel_date")
        val relUrl = stringPreferencesKey("rel_url")
        val relApkUrl = stringPreferencesKey("rel_apk_url")
        val relApkName = stringPreferencesKey("rel_apk_name")

        val pkgSha = stringPreferencesKey("pkg_sha")
        val pkgBranch = stringPreferencesKey("pkg_branch")
        val pkgPath = stringPreferencesKey("pkg_path")
        val pkgSize = longPreferencesKey("pkg_size")
        val pkgSha256 = stringPreferencesKey("pkg_sha256")
        val pkgDownloadedAt = longPreferencesKey("pkg_downloaded_at")
        val pkgHasFramework = booleanPreferencesKey("pkg_has_framework")
        val pkgArchiveMd5 = stringPreferencesKey("pkg_archive_md5")
        val pkgFileCount = intPreferencesKey("pkg_file_count")
        val pkgTotalExtractedBytes = longPreferencesKey("pkg_total_extracted_bytes")
        val pkgIntegrityPassed = booleanPreferencesKey("pkg_integrity_passed")
        val pkgIntegrityIssues = stringPreferencesKey("pkg_integrity_issues")
        val pkgHasUninstallAll = booleanPreferencesKey("pkg_has_uninstall_all")
        val pkgHasReadme = booleanPreferencesKey("pkg_has_readme")
        val pkgHasLicense = booleanPreferencesKey("pkg_has_license")

        val preClusterType = stringPreferencesKey("pre_cluster_type")
        val preAutoAnswerCluster = booleanPreferencesKey("pre_auto_answer_cluster")
        val preConfigOverridesJson = stringPreferencesKey("pre_config_overrides_json")
    }

    val appSettings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.themeMode] ?: ThemeMode.DARK.name
        val langRaw = prefs[Keys.appLanguage] ?: AppLanguage.SYSTEM.name
        val acceptedVer = prefs[Keys.disclaimerAcceptedVersion] ?: 0
        val accepted = (prefs[Keys.disclaimerAccepted] ?: false) &&
            acceptedVer >= com.example.domain.VerifiedBaseline.DISCLAIMER_VERSION
        AppSettings(
            repoOwner = prefs[Keys.repoOwner]?.ifBlank { "Omelnyk55" } ?: "Omelnyk55",
            repoName = prefs[Keys.repoName]?.ifBlank { "nac_unchained" } ?: "nac_unchained",
            repoBranch = prefs[Keys.repoBranch]?.ifBlank { "main" } ?: "main",
            autoCheckOnLaunch = prefs[Keys.autoCheck] ?: true,
            themeMode = runCatching { ThemeMode.valueOf(themeRaw) }.getOrDefault(ThemeMode.DARK),
            language = runCatching { AppLanguage.valueOf(langRaw) }.getOrDefault(AppLanguage.SYSTEM),
            acknowledgedWave4Warning = prefs[Keys.ackWave4] ?: false,
            disclaimerAccepted = accepted,
            disclaimerAcceptedAtMillis = prefs[Keys.disclaimerAcceptedAt] ?: 0L,
            appUpdateRepo = prefs[Keys.appUpdateRepo].orEmpty(),
            autoCheckAppUpdates = prefs[Keys.autoCheckAppUpdates] ?: true,
        )
    }

    val sshConfig: Flow<SshConfig> = context.dataStore.data.map { prefs ->
        val remember = prefs[Keys.sshRememberPassword] ?: false
        SshConfig(
            host = prefs[Keys.sshHost] ?: "192.168.4.2",
            port = prefs[Keys.sshPort] ?: 22,
            username = prefs[Keys.sshUser] ?: "root",
            password = if (remember) KeystoreCrypto.decrypt(prefs[Keys.sshPasswordEnc] ?: "") else "",
            remotePath = prefs[Keys.sshRemotePath] ?: "/var/temp/NAC_UNCHAINED",
            rememberPassword = remember,
        )
    }

    val localPackage: Flow<LocalPackageInfo?> = context.dataStore.data.map { prefs ->
        val path = prefs[Keys.pkgPath] ?: return@map null
        LocalPackageInfo(
            commitSha = prefs[Keys.pkgSha] ?: "",
            branch = prefs[Keys.pkgBranch] ?: "main",
            filePath = path,
            sizeBytes = prefs[Keys.pkgSize] ?: 0L,
            sha256 = prefs[Keys.pkgSha256] ?: "",
            downloadedAtMillis = prefs[Keys.pkgDownloadedAt] ?: 0L,
            hasFrameworkFolder = prefs[Keys.pkgHasFramework] ?: false,
            archiveMd5 = prefs[Keys.pkgArchiveMd5] ?: "",
            fileCount = prefs[Keys.pkgFileCount] ?: 0,
            totalExtractedBytes = prefs[Keys.pkgTotalExtractedBytes] ?: 0L,
            integrityPassed = prefs[Keys.pkgIntegrityPassed] ?: false,
            integrityIssues = prefs[Keys.pkgIntegrityIssues]
                ?.split('\n')
                ?.filter { it.isNotBlank() }
                .orEmpty(),
            hasUninstallAll = prefs[Keys.pkgHasUninstallAll] ?: false,
            hasReadme = prefs[Keys.pkgHasReadme] ?: false,
            hasLicense = prefs[Keys.pkgHasLicense] ?: false,
        )
    }

    val repoSnapshot: Flow<RepoSnapshot?> = context.dataStore.data.map { prefs ->
        val lastChecked = prefs[Keys.snapLastChecked] ?: 0L
        if (lastChecked == 0L) return@map null
        val owner = prefs[Keys.repoOwner] ?: "Omelnyk55"
        val repo = prefs[Keys.repoName] ?: "nac_unchained"
        val branch = prefs[Keys.repoBranch] ?: "main"
        val latestSha = prefs[Keys.snapSha] ?: ""
        val baselineSha = prefs[Keys.baselineSha] ?: ""
        val newMods = prefs[Keys.upstreamNewMods]?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        val removedMods = prefs[Keys.upstreamRemovedMods]?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        val relTag = prefs[Keys.relTag]
        val release = if (!relTag.isNullOrBlank()) {
            RepoRelease(
                tagName = relTag,
                name = prefs[Keys.relName] ?: relTag,
                body = prefs[Keys.relBody] ?: "",
                publishedAt = prefs[Keys.relDate] ?: "",
                htmlUrl = prefs[Keys.relUrl] ?: "https://github.com/$owner/$repo/releases",
                apkAssetUrl = prefs[Keys.relApkUrl]?.takeIf { it.isNotBlank() },
                apkAssetName = prefs[Keys.relApkName]?.takeIf { it.isNotBlank() },
            )
        } else null

        RepoSnapshot(
            owner = owner,
            repo = repo,
            branch = branch,
            description = prefs[Keys.snapDescription] ?: "",
            stars = prefs[Keys.snapStars] ?: 0,
            openIssues = prefs[Keys.snapIssues] ?: 0,
            licenseName = prefs[Keys.snapLicense] ?: "PolyForm Noncommercial 1.0.0",
            latestCommitSha = latestSha,
            latestCommitMessage = prefs[Keys.snapMsg] ?: "",
            latestCommitDate = prefs[Keys.snapDate] ?: "",
            htmlUrl = prefs[Keys.snapHtmlUrl] ?: "https://github.com/$owner/$repo",
            lastCheckedMillis = lastChecked,
            baselineCommitSha = baselineSha,
            upstreamNewModuleIds = newMods,
            upstreamRemovedModuleIds = removedMods,
            latestRelease = release,
            readmeExcerpt = prefs[Keys.snapReadme] ?: "",
        )
    }

    val preInstallConfig: Flow<PreInstallConfig> = context.dataStore.data.map { prefs ->
        val cluster = ClusterTypeChoice.fromCode(prefs[Keys.preClusterType])
        val autoAnswer = prefs[Keys.preAutoAnswerCluster] ?: false
        val overrides = decodeOverridesJson(prefs[Keys.preConfigOverridesJson].orEmpty())
        PreInstallConfig(
            clusterType = cluster,
            autoAnswerClusterPrompt = autoAnswer,
            configOverrides = overrides,
        )
    }

    suspend fun getBaselineSha(): String =
        context.dataStore.data.first()[Keys.baselineSha].orEmpty()

    suspend fun savePreInstallConfig(config: PreInstallConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.preClusterType] = config.clusterType.code
            prefs[Keys.preAutoAnswerCluster] = config.autoAnswerClusterPrompt
            if (config.configOverrides.isEmpty()) {
                prefs.remove(Keys.preConfigOverridesJson)
            } else {
                prefs[Keys.preConfigOverridesJson] = encodeOverridesJson(config.configOverrides)
            }
        }
    }

    private fun encodeOverridesJson(overrides: Map<String, Map<String, String>>): String {
        val root = JSONObject()
        overrides.forEach { (path, kv) ->
            if (kv.isNotEmpty()) {
                val obj = JSONObject()
                kv.forEach { (k, v) -> obj.put(k, v) }
                root.put(path, obj)
            }
        }
        return root.toString()
    }

    private fun decodeOverridesJson(raw: String): Map<String, Map<String, String>> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, Map<String, String>>()
            val paths = root.keys()
            while (paths.hasNext()) {
                val path = paths.next()
                val obj = root.optJSONObject(path) ?: continue
                val kv = mutableMapOf<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    kv[k] = obj.optString(k, "")
                }
                if (kv.isNotEmpty()) result[path] = kv
            }
            result
        }.getOrDefault(emptyMap())
    }

    suspend fun saveAppSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.repoOwner] = settings.repoOwner.trim().ifBlank { "Omelnyk55" }
            prefs[Keys.repoName] = settings.repoName.trim().ifBlank { "nac_unchained" }
            prefs[Keys.repoBranch] = settings.repoBranch.trim().ifBlank { "main" }
            prefs[Keys.autoCheck] = settings.autoCheckOnLaunch
            prefs[Keys.appUpdateRepo] = settings.appUpdateRepo.trim()
            prefs[Keys.autoCheckAppUpdates] = settings.autoCheckAppUpdates
            prefs[Keys.themeMode] = settings.themeMode.name
            prefs[Keys.appLanguage] = settings.language.name
            prefs[Keys.ackWave4] = settings.acknowledgedWave4Warning
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.appLanguage] = language.name }
    }

    suspend fun acceptDisclaimer(timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.disclaimerAccepted] = true
            prefs[Keys.disclaimerAcceptedAt] = timestampMillis
            prefs[Keys.disclaimerAcceptedVersion] = com.example.domain.VerifiedBaseline.DISCLAIMER_VERSION
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun saveSshConfig(config: SshConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.sshHost] = config.host.trim()
            prefs[Keys.sshPort] = config.port.coerceIn(1, 65535)
            prefs[Keys.sshUser] = config.username.trim().ifBlank { "root" }
            prefs[Keys.sshRemotePath] = config.remotePath.trim().ifBlank { "/var/temp/NAC_UNCHAINED" }
            prefs[Keys.sshRememberPassword] = config.rememberPassword
            if (config.rememberPassword && config.password.isNotEmpty()) {
                prefs[Keys.sshPasswordEnc] = KeystoreCrypto.encrypt(config.password)
            } else {
                prefs.remove(Keys.sshPasswordEnc)
            }
        }
    }

    suspend fun saveSnapshot(snapshot: RepoSnapshot) {
        context.dataStore.edit { prefs ->
            prefs[Keys.snapDescription] = snapshot.description
            prefs[Keys.snapStars] = snapshot.stars
            prefs[Keys.snapIssues] = snapshot.openIssues
            prefs[Keys.snapLicense] = snapshot.licenseName
            prefs[Keys.snapSha] = snapshot.latestCommitSha
            prefs[Keys.snapMsg] = snapshot.latestCommitMessage
            prefs[Keys.snapDate] = snapshot.latestCommitDate
            prefs[Keys.snapHtmlUrl] = snapshot.htmlUrl
            prefs[Keys.snapLastChecked] = snapshot.lastCheckedMillis
            prefs[Keys.snapReadme] = snapshot.readmeExcerpt.take(8000)
            if (snapshot.baselineCommitSha.isNotBlank()) {
                prefs[Keys.baselineSha] = snapshot.baselineCommitSha
            }
            prefs[Keys.upstreamNewMods] = snapshot.upstreamNewModuleIds.joinToString(",")
            prefs[Keys.upstreamRemovedMods] = snapshot.upstreamRemovedModuleIds.joinToString(",")
            val rel = snapshot.latestRelease
            if (rel != null) {
                prefs[Keys.relTag] = rel.tagName
                prefs[Keys.relName] = rel.name
                prefs[Keys.relBody] = rel.body
                prefs[Keys.relDate] = rel.publishedAt
                prefs[Keys.relUrl] = rel.htmlUrl
                prefs[Keys.relApkUrl] = rel.apkAssetUrl ?: ""
                prefs[Keys.relApkName] = rel.apkAssetName ?: ""
            } else {
                prefs.remove(Keys.relTag)
                prefs.remove(Keys.relName)
                prefs.remove(Keys.relBody)
                prefs.remove(Keys.relDate)
                prefs.remove(Keys.relUrl)
                prefs.remove(Keys.relApkUrl)
                prefs.remove(Keys.relApkName)
            }
        }
    }

    suspend fun saveLocalPackage(info: LocalPackageInfo) {
        context.dataStore.edit { prefs ->
            prefs[Keys.pkgSha] = info.commitSha
            prefs[Keys.pkgBranch] = info.branch
            prefs[Keys.pkgPath] = info.filePath
            prefs[Keys.pkgSize] = info.sizeBytes
            prefs[Keys.pkgSha256] = info.sha256
            prefs[Keys.pkgDownloadedAt] = info.downloadedAtMillis
            prefs[Keys.pkgHasFramework] = info.hasFrameworkFolder
            prefs[Keys.pkgArchiveMd5] = info.archiveMd5
            prefs[Keys.pkgFileCount] = info.fileCount
            prefs[Keys.pkgTotalExtractedBytes] = info.totalExtractedBytes
            prefs[Keys.pkgIntegrityPassed] = info.integrityPassed
            prefs[Keys.pkgIntegrityIssues] = info.integrityIssues.joinToString("\n")
            prefs[Keys.pkgHasUninstallAll] = info.hasUninstallAll
            prefs[Keys.pkgHasReadme] = info.hasReadme
            prefs[Keys.pkgHasLicense] = info.hasLicense
            if (info.commitSha.isNotBlank() && prefs[Keys.baselineSha].isNullOrBlank()) {
                prefs[Keys.baselineSha] = info.commitSha
            }
        }
    }
}
