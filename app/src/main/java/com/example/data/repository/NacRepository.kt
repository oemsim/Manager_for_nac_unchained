package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.ActionLogDao
import com.example.data.local.ActionLogEntity
import com.example.data.local.CommitDao
import com.example.data.local.CommitEntity
import com.example.data.local.ModuleDao
import com.example.data.local.ModuleEntity
import com.example.data.local.PackageConfigScanner
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GitHubApi
import com.example.data.remote.GitHubFeedClient
import com.example.data.remote.PackageDownloader
import com.example.domain.ActionLogItem
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.AppUpdateChecker
import com.example.domain.AppUpdateInfo
import com.example.domain.EditableConfigFile
import com.example.domain.LocalPackageInfo
import com.example.domain.ModuleCategory
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacModule
import com.example.domain.PackageIntegrityReport
import com.example.domain.PreInstallConfig
import com.example.domain.RepoCommit
import com.example.domain.RepoRelease
import com.example.domain.RepoSnapshot
import com.example.domain.SshConfig
import com.example.domain.ThemeMode
import com.example.domain.VerifiedBaseline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

class NacRepository(
    private val moduleDao: ModuleDao,
    private val commitDao: CommitDao,
    private val actionLogDao: ActionLogDao,
    private val prefs: PreferencesRepository,
    private val gitHubApi: GitHubApi,
    private val feedClient: GitHubFeedClient,
    private val downloader: PackageDownloader,
) {
    val settingsFlow: Flow<AppSettings> = prefs.appSettings
    val sshConfigFlow: Flow<SshConfig> = prefs.sshConfig
    val preInstallConfigFlow: Flow<PreInstallConfig> = prefs.preInstallConfig
    val snapshotFlow: Flow<RepoSnapshot?> = prefs.repoSnapshot
    val localPackageFlow: Flow<LocalPackageInfo?> = prefs.localPackage

    val modulesFlow: Flow<List<NacModule>> = moduleDao.observeModules().map { entities ->
        entities.map { entity ->
            NacModule(
                id = entity.id,
                numberPrefix = entity.numberPrefix,
                displayName = entity.displayName,
                description = entity.description,
                category = runCatching { ModuleCategory.valueOf(entity.categoryName) }
                    .getOrDefault(ModuleCategory.OTHER),
                isDeprecated = entity.isDeprecated,
                isFromLiveRepo = entity.isFromLiveRepo,
                isNewInRepo = entity.isNewInRepo,
                installStatus = ModuleInstallStatus.UNKNOWN,
                sha = entity.sha,
                htmlUrl = entity.htmlUrl,
                hasCheckCleanScript = entity.hasCheckCleanScript,
            )
        }
    }

    val commitsFlow: Flow<List<RepoCommit>> = commitDao.observeCommits().map { list ->
        list.map {
            RepoCommit(
                sha = it.sha,
                shortSha = it.shortSha,
                message = it.message,
                author = it.author,
                dateIso = it.dateIso,
                htmlUrl = it.htmlUrl,
            )
        }
    }

    val actionLogsFlow: Flow<List<ActionLogItem>> = actionLogDao.observeRecent().map { list ->
        list.map {
            ActionLogItem(
                id = it.id,
                timestampMillis = it.timestampMillis,
                type = it.type,
                title = it.title,
                detail = it.detail,
                isSuccess = it.isSuccess,
            )
        }
    }

    suspend fun ensureSeedModules() {
        val now = System.currentTimeMillis()
        // Always ensure all compiled baseline modules (01–10) are present in Room.
        moduleDao.upsertAll(defaultKnownModules(now))
    }

    suspend fun acceptDisclaimer(): Long {
        val now = System.currentTimeMillis()
        prefs.acceptDisclaimer(now)
        recordAction(
            type = "CONSENT",
            title = "Sorumluluk reddi ve lisans onaylandı",
            detail = "v${VerifiedBaseline.DISCLAIMER_VERSION} • Deneysel araç / Wave 4 uyarısı kabul edildi",
            isSuccess = true,
        )
        return now
    }

    /**
     * Checks GitHub for newer commits/releases using rate-limit-free Atom feeds
     * and raw README parsing (eliminating HTTP 403 errors from unauthenticated
     * `api.github.com` 60 req/hr IP limits). Repo stars/metadata API is strictly
     * optional and silently skipped on 403/429.
     */
    suspend fun syncRepository(): Result<RepoSnapshot> {
        val settings = prefs.appSettings.first()
        val owner = settings.repoOwner
        val repo = settings.repoName
        val branch = settings.repoBranch.ifBlank { "main" }

        return runCatching {
            val commits = feedClient.fetchCommitsAtom(owner, repo, branch)
                .getOrThrow()
            val latestRelease = feedClient.fetchReleasesAtom(owner, repo)
                .getOrNull()
            val readmeText = feedClient.fetchRawReadme(owner, repo, branch)

            // Optional lightweight REST call solely for star/issue counts — never fail on HTTP 403!
            val repoDto = runCatching { gitHubApi.getRepository(owner, repo) }.getOrNull()
            val now = System.currentTimeMillis()

            // Detect any newly documented feature folders beyond the compiled 01–10 baseline (no API quota cost!)
            val baselineIds = defaultKnownModules(now).map { it.id }.toSet()
            val readmeModuleIds = Regex("""\b(\d{2}_[A-Za-z0-9_]+)\b""")
                .findAll(readmeText)
                .map { it.groupValues[1] }
                .filter { it.length > 4 }
                .toSet()
            val upstreamNew = (readmeModuleIds - baselineIds).sorted()

            val commitEntities = commits.mapIndexed { idx, c ->
                CommitEntity(
                    sha = c.sha,
                    shortSha = c.shortSha,
                    message = c.message,
                    author = c.author,
                    dateIso = c.dateIso,
                    htmlUrl = c.htmlUrl,
                    orderIndex = idx,
                )
            }
            if (commitEntities.isNotEmpty()) {
                commitDao.clearAll()
                commitDao.insertAll(commitEntities)
            }

            val latestCommit = commitEntities.firstOrNull()
            val storedBaselineSha = prefs.getBaselineSha().ifBlank { latestCommit?.sha.orEmpty() }
            val previousSnap = prefs.repoSnapshot.first()
            val snapshot = RepoSnapshot(
                owner = owner,
                repo = repo,
                branch = branch,
                description = repoDto?.description ?: previousSnap?.description
                    ?: "A set of add-ons (features) for the NAC head unit",
                stars = repoDto?.stargazersCount ?: previousSnap?.stars ?: 0,
                openIssues = repoDto?.openIssuesCount ?: previousSnap?.openIssues ?: 0,
                licenseName = repoDto?.license?.name ?: VerifiedBaseline.LICENSE_TITLE,
                latestCommitSha = latestCommit?.sha.orEmpty(),
                latestCommitMessage = latestCommit?.message.orEmpty(),
                latestCommitDate = latestCommit?.dateIso.orEmpty(),
                htmlUrl = repoDto?.htmlUrl?.ifBlank { VerifiedBaseline.REPO_URL }
                    ?: "https://github.com/$owner/$repo",
                lastCheckedMillis = now,
                baselineCommitSha = storedBaselineSha,
                upstreamNewModuleIds = upstreamNew,
                upstreamRemovedModuleIds = emptyList(),
                latestRelease = latestRelease,
                readmeExcerpt = readmeText.take(4000),
            )
            prefs.saveSnapshot(snapshot)

            val localPkg = prefs.localPackage.first()
            val statusNote = when {
                snapshot.advisory == com.example.domain.UpdateAdvisory.UPSTREAM_HAS_CHANGES ->
                    "Yeni değişiklik var (salt bilgi) — uyumlu sürüm: ${VerifiedBaseline.VERIFIED_RELEASE_TAG}"
                localPkg != null && !localPkg.matchesVerifiedBaseline ->
                    "Eski yerel paket (${localPkg.branch}) — ${VerifiedBaseline.VERIFIED_RELEASE_TAG} indirilmeli"
                else ->
                    "✓ UYGUN • ${VerifiedBaseline.VERIFIED_RELEASE_TAG} (01–10)"
            }
            recordAction(
                type = "SYNC",
                title = "GitHub kontrol edildi (Atom beslemesi)",
                detail = "${latestCommit?.shortSha ?: "commit yok"} • $statusNote",
                isSuccess = true,
            )
            snapshot
        }.onFailure { err ->
            val friendly = err.localizedMessage?.let { msg ->
                if (msg.contains("403")) "GitHub erişim sınırı (HTTP 403). Birkaç dakika sonra tekrar deneyin."
                else msg
            } ?: "Bilinmeyen ağ hatası"
            recordAction(
                type = "ERROR",
                title = "Repo kontrolü başarısız",
                detail = friendly,
                isSuccess = false,
            )
        }
    }

    /**
     * Checks the Manager APK's own GitHub Releases (never the upstream nac_unchained repo)
     * using rate-limit-free Atom feed first, optionally enriched via the REST API to obtain
     * direct `.apk` asset URL, size, prerelease status, and release notes.
     */
    suspend fun checkSelfUpdate(overrideRepo: String? = null): Result<AppUpdateInfo?> {
        val settings = prefs.appSettings.first()
        val rawRepo = overrideRepo?.trim()?.ifBlank { null }
            ?: settings.appUpdateRepo.trim().ifBlank { BuildConfig.APP_GITHUB_REPO.trim() }
        val (owner, repo) = AppUpdateChecker.parseOwnerRepo(rawRepo)
            ?: return Result.failure(IllegalArgumentException(ERR_APP_UPDATE_REPO_MISSING))

        val atomResult = feedClient.fetchReleasesAtom(owner, repo)
        val restResult = runCatching { gitHubApi.getReleases(owner, repo, perPage = 10) }

        val atomRelease = atomResult.getOrNull()
        val restReleases = restResult.getOrNull().orEmpty()

        if (atomResult.isFailure && restResult.isFailure) {
            return Result.failure(
                atomResult.exceptionOrNull()
                    ?: restResult.exceptionOrNull()
                    ?: IllegalStateException("GitHub unreachable")
            )
        }

        val currentVersion = BuildConfig.VERSION_NAME
        val currentBuild = BuildConfig.VERSION_CODE

        val matchedRest = restReleases
            .filter { AppUpdateChecker.isNewerVersion(it.tagName, currentVersion, currentBuild) }
            .let { newer -> newer.firstOrNull { !it.prerelease } ?: newer.firstOrNull() }

        if (matchedRest != null) {
            val pageUrl = matchedRest.htmlUrl.ifBlank {
                "https://github.com/$owner/$repo/releases/tag/${matchedRest.tagName}"
            }
            val apkAsset = matchedRest.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    AppUpdateChecker.isSafeGitHubUrl(it.browserDownloadUrl)
            }
            val safePageUrl = pageUrl.takeIf { AppUpdateChecker.isSafeGitHubUrl(it) }
            val downloadUrl = apkAsset?.browserDownloadUrl ?: safePageUrl
                ?: return Result.success(null)
            return Result.success(
                AppUpdateInfo(
                    tagName = matchedRest.tagName,
                    releaseTitle = matchedRest.name?.takeIf { it.isNotBlank() } ?: matchedRest.tagName,
                    notes = matchedRest.body.orEmpty().trim(),
                    releasePageUrl = safePageUrl ?: downloadUrl,
                    downloadUrl = downloadUrl,
                    apkFileName = apkAsset?.name,
                    apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
                    isPrerelease = matchedRest.prerelease,
                    publishedAt = matchedRest.publishedAt.orEmpty(),
                )
            )
        }

        if (atomRelease != null &&
            AppUpdateChecker.isNewerVersion(atomRelease.tagName, currentVersion, currentBuild)
        ) {
            val matchingMeta = restReleases.firstOrNull { it.tagName.equals(atomRelease.tagName, ignoreCase = true) }
            val pageUrl = atomRelease.htmlUrl.ifBlank {
                "https://github.com/$owner/$repo/releases/tag/${atomRelease.tagName}"
            }
            val safePageUrl = pageUrl.takeIf { AppUpdateChecker.isSafeGitHubUrl(it) }
                ?: return Result.success(null)
            val apkAsset = matchingMeta?.assets?.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    AppUpdateChecker.isSafeGitHubUrl(it.browserDownloadUrl)
            }
            return Result.success(
                AppUpdateInfo(
                    tagName = atomRelease.tagName,
                    releaseTitle = atomRelease.name.ifBlank { atomRelease.tagName },
                    notes = (matchingMeta?.body ?: atomRelease.body).trim(),
                    releasePageUrl = safePageUrl,
                    downloadUrl = apkAsset?.browserDownloadUrl ?: safePageUrl,
                    apkFileName = apkAsset?.name,
                    apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
                    isPrerelease = matchingMeta?.prerelease ?: false,
                    publishedAt = atomRelease.publishedAt,
                )
            )
        }

        return Result.success(null)
    }

    suspend fun downloadLatestPackage(
        onProgress: (Float, String) -> Unit,
    ): Result<Pair<LocalPackageInfo, PackageIntegrityReport>> {
        val settings = prefs.appSettings.first()
        val snap = prefs.repoSnapshot.first()
        // Always download the verified release tag archive; fall back to matching Atom tag if casing differs.
        val refToDownload = VerifiedBaseline.VERIFIED_RELEASE_TAG
        val matchingFallback = snap?.latestRelease?.tagName
            ?.takeIf { VerifiedBaseline.matchesVerifiedTag(it) && it != refToDownload }
        val result = downloader.downloadZipball(
            owner = settings.repoOwner,
            repo = settings.repoName,
            branch = refToDownload,
            commitSha = "",
            fallbackTag = matchingFallback,
            onProgress = onProgress,
        )
        return result.fold(
            onSuccess = { (info, report) ->
                prefs.saveLocalPackage(info)
                if (!report.passed) {
                    val issueSummary = report.issues.joinToString("; ")
                    recordAction(
                        type = "VERIFY",
                        title = "Bütünlük doğrulaması BAŞARISIZ",
                        detail = issueSummary.take(180),
                        isSuccess = false,
                    )
                    Result.failure(
                        IllegalStateException("Paket bütünlük kontrolü başarısız oldu. Güvenlik için ilerleme engellendi:\n• ${report.issues.joinToString("\n• ")}")
                    )
                } else {
                    recordAction(
                        type = "DOWNLOAD",
                        title = "Paket indirildi ve doğrulandı",
                        detail = "${info.branch} • ${report.totalFiles} dosya • MD5: ${info.archiveMd5.take(10)}… • SHA-256: ${info.sha256.take(10)}…",
                        isSuccess = true,
                    )
                    Result.success(info to report)
                }
            },
            onFailure = { err ->
                recordAction(
                    type = "ERROR",
                    title = "Paket indirme hatası",
                    detail = err.localizedMessage ?: "İndirme tamamlanamadı",
                    isSuccess = false,
                )
                Result.failure(err)
            },
        )
    }

    suspend fun verifyLocalPackageIntegrity(): Result<PackageIntegrityReport> {
        val pkg = prefs.localPackage.first()
            ?: return Result.failure(IllegalStateException("Doğrulanacak yerel paket bulunamadı. Önce indirin."))
        return downloader.verifyLocalZipOnly(pkg.filePath).onSuccess { report ->
            prefs.saveLocalPackage(
                pkg.copy(
                    sha256 = report.archiveSha256,
                    archiveMd5 = report.archiveMd5,
                    fileCount = report.totalFiles,
                    totalExtractedBytes = report.totalBytes,
                    hasFrameworkFolder = report.hasFrameworkDir,
                    hasUninstallAll = report.hasUninstallAll,
                    hasReadme = report.hasReadme,
                    hasLicense = report.hasLicense,
                    integrityPassed = report.passed,
                    integrityIssues = report.issues,
                )
            )
            recordAction(
                type = "VERIFY",
                title = if (report.passed) "Yerel paket doğrulandı" else "Yerel doğrulama BAŞARISIZ",
                detail = if (report.passed) {
                    "${report.totalFiles} dosya • MD5: ${report.archiveMd5.take(10)}…"
                } else {
                    report.issues.joinToString("; ").take(180)
                },
                isSuccess = report.passed,
            )
        }
    }

    suspend fun extractLocalPackage(): Result<Pair<File, PackageIntegrityReport>> {
        val pkg = prefs.localPackage.first()
            ?: return Result.failure(IllegalStateException("Önce '${VerifiedBaseline.VERIFIED_RELEASE_TAG}' paketini indirin."))
        if (!pkg.matchesVerifiedBaseline) {
            return Result.failure(
                IllegalStateException(
                    "Eski yerel paket algılandı (${pkg.branch.ifBlank { "bilinmiyor" }}). Güvenlik için lütfen ${VerifiedBaseline.VERIFIED_RELEASE_TAG} paketini indirin."
                )
            )
        }
        if (!pkg.integrityPassed) {
            return Result.failure(
                IllegalStateException("Yerel paket bütünlük doğrulamasından geçmemiş. Güvenlik için işlem engellendi; paketi yeniden indirin veya doğrulayın.")
            )
        }
        return downloader.extractForDeployment(pkg.filePath)
    }

    suspend fun exportPackageToUri(uri: android.net.Uri): Result<Long> {
        val pkg = prefs.localPackage.first()
            ?: return Result.failure(IllegalStateException("Önce paketi indirmeniz gerekiyor."))
        val res = downloader.exportZipToUri(pkg.filePath, uri)
        res.onSuccess { bytes ->
            recordAction(
                type = "EXPORT",
                title = "USB / klasöre dışa aktarıldı",
                detail = "${bytes / 1024} KB kopyalandı",
                isSuccess = true,
            )
        }.onFailure { err ->
            recordAction(
                type = "ERROR",
                title = "Dışa aktarma başarısız",
                detail = err.localizedMessage ?: "Dosya yazılamadı",
                isSuccess = false,
            )
        }
        return res
    }

    suspend fun saveSettings(settings: AppSettings) = prefs.saveAppSettings(settings)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    suspend fun saveSshConfig(config: SshConfig) = prefs.saveSshConfig(config)
    suspend fun savePreInstallConfig(config: PreInstallConfig) = prefs.savePreInstallConfig(config)
    suspend fun scanPackageConfigFiles(zipPath: String): List<EditableConfigFile> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            PackageConfigScanner.scanZip(File(zipPath))
        }
    suspend fun clearActionLogs() = actionLogDao.clearAll()

    suspend fun recordAction(type: String, title: String, detail: String, isSuccess: Boolean) {
        actionLogDao.insert(
            ActionLogEntity(
                timestampMillis = System.currentTimeMillis(),
                type = type,
                title = title,
                detail = detail,
                isSuccess = isSuccess,
            )
        )
    }

    private fun parseReadmeFeatureDescriptions(readme: String): Map<String, String> {
        if (readme.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        val regex = Regex("""`?(\d{2}_[A-Za-z0-9_]+)`?\s*[:\-–|]\s*([^\n|]+)""")
        regex.findAll(readme).forEach { match ->
            val key = match.groupValues[1]
            val value = match.groupValues[2].trim().trim('`', '*', '|', ' ')
            if (value.length > 10 && key !in result) {
                result[key] = value
            }
        }
        return result
    }

    private fun cleanReadmeDescription(raw: String?): String? {
        return raw?.replace(Regex("""\[(.*?)]\(.*?\)"""), "$1")
            ?.replace("**", "")
            ?.replace("`", "")
            ?.trim()
    }

    private fun formatDisplayName(dirName: String): String {
        val withoutPrefix = dirName.substringAfter('_')
        return withoutPrefix.replace('_', ' ')
    }

    private fun inferCategory(dirName: String): ModuleCategory {
        val lower = dirName.lowercase()
        return when {
            lower.contains("cluster") || lower.contains("map") -> ModuleCategory.CLUSTER
            lower.contains("camera") || lower.contains("rear") -> ModuleCategory.CAMERA
            lower.contains("debloat") || lower.contains("speed") || lower.contains("touch") -> ModuleCategory.PERFORMANCE
            lower.contains("aa") || lower.contains("carplay") || lower.contains("fullscreen") || lower.contains("wireless") -> ModuleCategory.PROJECTION
            else -> ModuleCategory.OTHER
        }
    }

    private fun defaultKnownModules(now: Long): List<ModuleEntity> = listOf(
        ModuleEntity(
            id = "01_AA_AutoStart",
            numberPrefix = "01",
            displayName = "AA AutoStart",
            description = "Telefon USB ile bağlandığında Android Auto'yu CarPlay gibi otomatik başlatır.",
            categoryName = ModuleCategory.PROJECTION.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/01_AA_AutoStart",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "02_Wireless_AA_CarPlay",
            numberPrefix = "02",
            displayName = "Wireless AA / CarPlay",
            description = "Ünitenin dahili Wi-Fi erişim noktası üzerinden kablosuz Android Auto ve Apple CarPlay etkinleştirir. (Kablosuz CarPlay parça/kapak, 06 ile manevra okları ve Wi-Fi çökme düzeltmesi.)",
            categoryName = ModuleCategory.PROJECTION.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/02_Wireless_AA_CarPlay",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "03_True_Fullscreen",
            numberPrefix = "03",
            displayName = "True Fullscreen",
            description = "Android Auto ve CarPlay görüntüsünü yan panelleri kaldırarak 1920×720 tam ekrana yayar. (Düşük çözünürlük/hizalama anahtarları ve güvenli stok geri dönüş; check-clean.sh destekli.)",
            categoryName = ModuleCategory.PROJECTION.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/03_True_Fullscreen",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "04_Cluster_Nav_From_Phone",
            numberPrefix = "04",
            displayName = "Cluster Nav From Phone",
            description = "Android Auto haritasını gösterge paneline yansıtır (06_AA_Proxy_Cluster_Map lehine eski sürümdür).",
            categoryName = ModuleCategory.CLUSTER.name,
            isDeprecated = true,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/04_Cluster_Nav_From_Phone",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "05_Speed_And_Touch",
            numberPrefix = "05",
            displayName = "Speed And Touch",
            description = "Kare hızını ikiye katlar (Android Auto 60 FPS), dokunmatik tepkisini hızlandırır ve CarPlay haritasını parmakla kaydırmayı etkinleştirir.",
            categoryName = ModuleCategory.PERFORMANCE.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/05_Speed_And_Touch",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "06_AA_Proxy_Cluster_Map",
            numberPrefix = "06",
            displayName = "AA Proxy Cluster Map",
            description = "Google Maps, Waze ve Apple Maps navigasyonunu dijital gösterge paneline aktarır. (Kablosuz CarPlay manevra okları, --status kontrolü, ~3× hızlı çizim, 6 araç ön ayarı ve payload/config yerleşim ayarları.)",
            categoryName = ModuleCategory.CLUSTER.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/06_AA_Proxy_Cluster_Map",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "07_Debloating",
            numberPrefix = "07",
            displayName = "Debloating",
            description = "Gereksiz 5 mühendislik ve tanılama servisini devre dışı bırakarak CPU yükünü azaltır.",
            categoryName = ModuleCategory.PERFORMANCE.name,
            isDeprecated = false,
            isFromLiveRepo = false,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/07_Debloating",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "08_Rear_Camera_Tweaks",
            numberPrefix = "08",
            displayName = "Rear Camera Tweaks",
            description = "v2.2: Yeni IVI tarzı kamera ekranı (sol tek dokunuş görünüm tuşları, alt çubuk kaldırıldı, büyütülmüş araç/sensör paneli), çift kamera (VP2) desteği ve MENU/VIEW/CONTRAST/TWO_CAMERAS ayarları.",
            categoryName = ModuleCategory.CAMERA.name,
            isDeprecated = false,
            isFromLiveRepo = true,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/08_Rear_Camera_Tweaks",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "09_Themes_Menus",
            numberPrefix = "09",
            displayName = "Themes & Menus",
            description = "Yalnızca Peugeot (VP1): Tema 3 ve 5'i değiştirir, DS modellerinden 7 SAPPHIRE ve 8 CASHMERE temalarını ekler (8 ambiyans telekodlanmış olmalıdır). Klima/ses/CarPlay renk senkronizasyonunu düzeltir.",
            categoryName = ModuleCategory.OTHER.name,
            isDeprecated = false,
            isFromLiveRepo = true,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/09_Themes_Menus",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
        ModuleEntity(
            id = "10_Misc_Stuff",
            numberPrefix = "10",
            displayName = "Misc Stuff",
            description = "Ayrı anahtarlı eklentiler: 'Navi' tuşu (NAVI_KEY=2), çift kameralı araçlarda 'Car' tuşu (CAR_KEY=1, 2 sn basılı tut = kamera), albüm kapağı bellek koruması (COVER_NO_LEAK) ve CarPlay/AA parça metni.",
            categoryName = ModuleCategory.OTHER.name,
            isDeprecated = false,
            isFromLiveRepo = true,
            isNewInRepo = false,
            sha = "",
            htmlUrl = "https://github.com/Omelnyk55/nac_unchained/tree/main/10_Misc_Stuff",
            hasCheckCleanScript = true,
            updatedAtMillis = now,
        ),
    )

    companion object {
        const val ERR_APP_UPDATE_REPO_MISSING = "APP_UPDATE_REPO_MISSING"
    }
}
