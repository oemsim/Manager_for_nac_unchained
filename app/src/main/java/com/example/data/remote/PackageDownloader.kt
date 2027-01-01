package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.example.domain.FileIntegrityEntry
import com.example.domain.LocalPackageInfo
import com.example.domain.PackageIntegrityReport
import com.example.domain.VerifiedBaseline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

class PackageDownloader(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private val packageDir: File
        get() = File(context.filesDir, "packages").apply { mkdirs() }

    suspend fun fetchReadme(owner: String, repo: String, branch: String): String =
        withContext(Dispatchers.IO) {
            val url = "https://raw.githubusercontent.com/$owner/$repo/$branch/README.md"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "NAC-Unchained-Manager/2.2")
                .build()
            runCatching {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) "" else response.body?.string().orEmpty()
                }
            }.getOrDefault("")
        }

    suspend fun downloadZipball(
        owner: String,
        repo: String,
        branch: String,
        commitSha: String,
        fallbackTag: String? = null,
        onProgress: (Float, String) -> Unit,
    ): Result<Pair<LocalPackageInfo, PackageIntegrityReport>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeOwner = owner.trim().replace(Regex("[^A-Za-z0-9._-]"), "")
            val safeRepo = repo.trim().replace(Regex("[^A-Za-z0-9._-]"), "")
            val safeBranch = branch.trim().replace(Regex("[^A-Za-z0-9._/-]"), "")
            require(safeOwner.isNotBlank() && safeRepo.isNotBlank()) { "Geçersiz GitHub depo bilgisi" }
            require(VerifiedBaseline.matchesVerifiedTag(safeBranch)) {
                "Yalnızca uyumlu doğrulanmış sürüm indirilebilir: ${VerifiedBaseline.VERIFIED_RELEASE_TAG} (istenen: $safeBranch)"
            }

            val candidateRefs = buildList {
                add(safeBranch)
                if (!fallbackTag.isNullOrBlank()) {
                    val cleanFb = fallbackTag.trim().replace(Regex("[^A-Za-z0-9._/-]"), "")
                    if (cleanFb.isNotBlank() &&
                        cleanFb != safeBranch &&
                        VerifiedBaseline.matchesVerifiedTag(cleanFb)
                    ) {
                        add(cleanFb)
                    }
                }
                if ("v2.2" !in this) {
                    add("v2.2")
                }
            }

            onProgress(0.05f, "GitHub arşivi isteniyor…")

            var chosenRef = safeBranch
            var targetFile: File? = null
            var bytesReadTotal = 0L
            var sha256Hex = ""
            var md5Hex = ""
            var lastHttpCode = 0

            for (ref in candidateRefs) {
                val url = archiveUrlForRef(safeOwner, safeRepo, ref)
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "NAC-Unchained-Manager/2.2")
                    .build()

                val candidateFile = File(packageDir, "${safeRepo}-${ref.replace('/', '_')}.zip")
                val tempFile = File(packageDir, "${candidateFile.name}.part")

                val response = okHttpClient.newCall(request).execute()
                response.use { res ->
                    if (res.code == 404 && ref != candidateRefs.last()) {
                        lastHttpCode = res.code
                        return@use
                    }
                    if (!res.isSuccessful) {
                        error("GitHub indirme hatası: HTTP ${res.code} ($ref)")
                    }
                    val body = res.body ?: error("Boş yanıt alındı")
                    val totalLength = body.contentLength()
                    val sha256Digest = MessageDigest.getInstance("SHA-256")
                    val md5Digest = MessageDigest.getInstance("MD5")
                    bytesReadTotal = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                sha256Digest.update(buffer, 0, read)
                                md5Digest.update(buffer, 0, read)
                                bytesReadTotal += read
                                val progress = if (totalLength > 0) {
                                    (bytesReadTotal.toFloat() / totalLength.toFloat()).coerceIn(0.05f, 0.85f)
                                } else {
                                    0.45f
                                }
                                onProgress(progress, "İndiriliyor ($ref): ${formatBytes(bytesReadTotal)}")
                            }
                        }
                    }

                    if (totalLength > 0 && bytesReadTotal != totalLength) {
                        tempFile.delete()
                        error("İndirme boyutu uyuşmadı (beklenen: $totalLength B, alınan: $bytesReadTotal B).")
                    }
                    if (bytesReadTotal <= 0L) {
                        tempFile.delete()
                        error("İndirilen arşiv boş (0 bayt).")
                    }

                    if (candidateFile.exists()) candidateFile.delete()
                    check(tempFile.renameTo(candidateFile)) { "İndirilen paket kaydedilemedi" }

                    sha256Hex = sha256Digest.digest().toHexString()
                    md5Hex = md5Digest.digest().toHexString()
                    chosenRef = ref
                    targetFile = candidateFile
                }
                if (targetFile != null) break
            }

            val finalFile = targetFile
                ?: error("GitHub arşivi indirilemedi (son HTTP kodu: $lastHttpCode)")

            onProgress(0.9f, "Dosya isim, boyut ve MD5 kontrolleri yapılıyor…")
            val report = verifyArchiveIntegrity(
                zipFile = finalFile,
                archiveSha256 = sha256Hex,
                archiveMd5 = md5Hex,
            )

            onProgress(
                1f,
                if (report.passed) {
                    "Bütünlük doğrulandı (${report.totalFiles} dosya, MD5 ✓)"
                } else {
                    "Bütünlük hatası: ${report.issues.firstOrNull() ?: "Eksik/bozuk dosya"}"
                }
            )

            val info = LocalPackageInfo(
                commitSha = commitSha,
                branch = chosenRef,
                filePath = finalFile.absolutePath,
                sizeBytes = bytesReadTotal,
                sha256 = sha256Hex,
                downloadedAtMillis = System.currentTimeMillis(),
                hasFrameworkFolder = report.hasFrameworkDir,
                archiveMd5 = md5Hex,
                fileCount = report.totalFiles,
                totalExtractedBytes = report.totalBytes,
                integrityPassed = report.passed,
                integrityIssues = report.issues,
                hasUninstallAll = report.hasUninstallAll,
                hasReadme = report.hasReadme,
                hasLicense = report.hasLicense,
            )
            info to report
        }
    }

    /**
     * Strictly verifies archive structure, required file names, byte sizes,
     * zero-byte anomalies, and computes MD5 for every file inside the ZIP.
     */
    fun verifyArchiveIntegrity(
        zipFile: File,
        archiveSha256: String,
        archiveMd5: String,
    ): PackageIntegrityReport {
        val issues = mutableListOf<String>()
        if (!zipFile.exists() || zipFile.length() <= 0L) {
            return PackageIntegrityReport(
                passed = false,
                archiveSha256 = archiveSha256,
                archiveMd5 = archiveMd5,
                totalFiles = 0,
                totalBytes = 0L,
                hasFrameworkDir = false,
                hasInstallAll = false,
                hasUninstallAll = false,
                hasReadme = false,
                hasLicense = false,
                foundModulePrefixes = emptyList(),
                zeroByteFiles = emptyList(),
                issues = listOf("Arşiv dosyası bulunamadı veya 0 bayt."),
            )
        }

        var hasFramework = false
        var hasInstallAll = false
        var hasUninstallAll = false
        var hasReadme = false
        var hasLicense = false
        val modulePrefixes = mutableSetOf<String>()
        val zeroByteFiles = mutableListOf<String>()
        val manifest = mutableListOf<FileIntegrityEntry>()
        var totalBytes = 0L

        runCatching {
            ZipInputStream(FileInputStream(zipFile).buffered()).use { zis ->
                val buffer = ByteArray(16 * 1024)
                var entry = zis.nextEntry
                while (entry != null) {
                    val rawName = entry.name
                    val slash = rawName.indexOf('/')
                    val rel = if (slash >= 0) rawName.substring(slash + 1) else rawName

                    if (rel.isNotBlank()) {
                        if (rel.contains("..")) {
                            issues.add("Güvensiz dosya yolu tespit edildi: $rel")
                        }
                        val topSegment = rel.substringBefore('/')
                        if (Regex("""^\d{2}_[A-Za-z0-9_]+$""").matches(topSegment)) {
                            modulePrefixes.add(topSegment.take(2))
                        }
                        if (rel.startsWith("_framework/")) hasFramework = true

                        if (!entry.isDirectory) {
                            when (rel) {
                                "install-all.sh" -> hasInstallAll = true
                                "uninstall-all.sh" -> hasUninstallAll = true
                                "README.md" -> hasReadme = true
                                "LICENSE" -> hasLicense = true
                            }
                            val fileMd5 = MessageDigest.getInstance("MD5")
                            var entryBytes = 0L
                            while (true) {
                                val read = zis.read(buffer)
                                if (read == -1) break
                                fileMd5.update(buffer, 0, read)
                                entryBytes += read
                            }
                            if (entry.size >= 0L && entry.size != entryBytes) {
                                issues.add("Boyut uyuşmazlığı: $rel (ZIP: ${entry.size} B, okunan: $entryBytes B)")
                            }
                            if (entryBytes == 0L && !rel.endsWith(".gitkeep") && !rel.endsWith("DISABLED")) {
                                zeroByteFiles.add(rel)
                            }
                            totalBytes += entryBytes
                            manifest.add(
                                FileIntegrityEntry(
                                    relativePath = rel,
                                    sizeBytes = entryBytes,
                                    md5 = fileMd5.digest().toHexString(),
                                )
                            )
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }.onFailure { err ->
            issues.add("Arşiv okunurken hata oluştu: ${err.localizedMessage ?: err.javaClass.simpleName}")
        }

        if (!hasFramework) issues.add("Eksik zorunlu klasör: _framework/")
        if (!hasInstallAll) issues.add("Eksik zorunlu script: install-all.sh")
        if (!hasUninstallAll) issues.add("Eksik zorunlu script: uninstall-all.sh")
        if (!hasReadme) issues.add("Eksik dosya: README.md")
        if (!hasLicense) issues.add("Eksik dosya: LICENSE")
        val missingPrefixes = VerifiedBaseline.EXPECTED_MODULE_PREFIXES - modulePrefixes
        if (missingPrefixes.isNotEmpty()) {
            issues.add("Eksik modül klasörleri: ${missingPrefixes.joinToString(", ")}")
        }
        if (manifest.isEmpty()) issues.add("Arşiv içinde hiç dosya bulunamadı.")
        if (zeroByteFiles.isNotEmpty()) {
            issues.add("0 bayt şüpheli dosya tespit edildi: ${zeroByteFiles.take(3).joinToString(", ")}")
        }

        return PackageIntegrityReport(
            passed = issues.isEmpty(),
            archiveSha256 = archiveSha256,
            archiveMd5 = archiveMd5,
            totalFiles = manifest.size,
            totalBytes = totalBytes,
            hasFrameworkDir = hasFramework,
            hasInstallAll = hasInstallAll,
            hasUninstallAll = hasUninstallAll,
            hasReadme = hasReadme,
            hasLicense = hasLicense,
            foundModulePrefixes = modulePrefixes.sorted(),
            zeroByteFiles = zeroByteFiles,
            issues = issues,
            fileManifest = manifest.sortedBy { it.relativePath },
        )
    }

    suspend fun verifyLocalZipOnly(zipPath: String): Result<PackageIntegrityReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val zipFile = File(zipPath)
                require(zipFile.exists()) { "Yerel arşiv dosyası bulunamadı." }
                val sha256 = computeFileHash(zipFile, "SHA-256")
                val md5 = computeFileHash(zipFile, "MD5")
                verifyArchiveIntegrity(zipFile, sha256, md5)
            }
        }

    suspend fun exportZipToUri(localPath: String, destinationUri: Uri): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = File(localPath)
                require(source.exists()) { "Önce paketi indirmeniz gerekiyor." }
                var copied = 0L
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    FileInputStream(source).use { input ->
                        copied = input.copyTo(out)
                    }
                } ?: error("Hedef konum açılamadı.")
                copied
            }
        }

    /**
     * Extracts the downloaded GitHub zipball safely (with strict zip-slip checks)
     * stripping the single top-level `<owner>-<repo>-<sha>/` folder, and builds
     * a verified per-file MD5 + size manifest directly from extracted disk files.
     */
    suspend fun extractForDeployment(localZipPath: String): Result<Pair<File, PackageIntegrityReport>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val zipFile = File(localZipPath)
                require(zipFile.exists()) { "Yerel paket dosyası bulunamadı. Önce indirin." }
                val archiveSha256 = computeFileHash(zipFile, "SHA-256")
                val archiveMd5 = computeFileHash(zipFile, "MD5")

                val extractRoot = File(context.cacheDir, "nac_deploy_stage")
                if (extractRoot.exists()) extractRoot.deleteRecursively()
                extractRoot.mkdirs()
                val canonicalRoot = extractRoot.canonicalPath + File.separator

                ZipInputStream(FileInputStream(zipFile).buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val rawName = entry.name
                        val slashIndex = rawName.indexOf('/')
                        val relative = if (slashIndex >= 0) rawName.substring(slashIndex + 1) else rawName
                        if (relative.isNotBlank()) {
                            val outFile = File(extractRoot, relative)
                            if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                                error("Güvenlik hatası: geçersiz arşiv yolu ($relative)")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    zis.copyTo(fos)
                                }
                                if (relative.endsWith(".sh")) {
                                    outFile.setExecutable(true)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                val report = verifyExtractedDirectory(extractRoot, archiveSha256, archiveMd5)
                if (!report.passed) {
                    error("Yerel bütünlük doğrulaması başarısız: ${report.issues.joinToString(" | ")}")
                }
                extractRoot to report
            }
        }

    private fun verifyExtractedDirectory(
        root: File,
        archiveSha256: String,
        archiveMd5: String,
    ): PackageIntegrityReport {
        val issues = mutableListOf<String>()
        val manifest = mutableListOf<FileIntegrityEntry>()
        val zeroByteFiles = mutableListOf<String>()
        val modulePrefixes = mutableSetOf<String>()
        var totalBytes = 0L

        fun walk(dir: File) {
            dir.listFiles().orEmpty().sortedBy { it.name }.forEach { f ->
                val rel = f.relativeTo(root).path.replace(File.separatorChar, '/')
                val top = rel.substringBefore('/')
                if (Regex("""^\d{2}_[A-Za-z0-9_]+$""").matches(top)) {
                    modulePrefixes.add(top.take(2))
                }
                if (f.isDirectory) {
                    walk(f)
                } else {
                    val size = f.length()
                    val md5 = computeFileHash(f, "MD5")
                    if (size == 0L && !rel.endsWith(".gitkeep") && !rel.endsWith("DISABLED")) {
                        zeroByteFiles.add(rel)
                    }
                    totalBytes += size
                    manifest.add(FileIntegrityEntry(rel, size, md5))
                }
            }
        }
        walk(root)

        val hasFramework = File(root, "_framework").isDirectory
        val hasInstallAll = File(root, "install-all.sh").isFile
        val hasUninstallAll = File(root, "uninstall-all.sh").isFile
        val hasReadme = File(root, "README.md").isFile
        val hasLicense = File(root, "LICENSE").isFile

        if (!hasFramework) issues.add("Eksik zorunlu klasör: _framework/")
        if (!hasInstallAll) issues.add("Eksik zorunlu script: install-all.sh")
        if (!hasUninstallAll) issues.add("Eksik zorunlu script: uninstall-all.sh")
        if (!hasReadme) issues.add("Eksik dosya: README.md")
        if (!hasLicense) issues.add("Eksik dosya: LICENSE")
        val missingPrefixes = VerifiedBaseline.EXPECTED_MODULE_PREFIXES - modulePrefixes
        if (missingPrefixes.isNotEmpty()) {
            issues.add("Eksik modül klasörleri: ${missingPrefixes.joinToString(", ")}")
        }
        if (manifest.isEmpty()) issues.add("Çıkarılan klasörde hiç dosya yok.")
        if (zeroByteFiles.isNotEmpty()) {
            issues.add("0 bayt şüpheli dosya tespit edildi: ${zeroByteFiles.take(3).joinToString(", ")}")
        }

        return PackageIntegrityReport(
            passed = issues.isEmpty(),
            archiveSha256 = archiveSha256,
            archiveMd5 = archiveMd5,
            totalFiles = manifest.size,
            totalBytes = totalBytes,
            hasFrameworkDir = hasFramework,
            hasInstallAll = hasInstallAll,
            hasUninstallAll = hasUninstallAll,
            hasReadme = hasReadme,
            hasLicense = hasLicense,
            foundModulePrefixes = modulePrefixes.sorted(),
            zeroByteFiles = zeroByteFiles,
            issues = issues,
            fileManifest = manifest,
        )
    }

    private fun archiveUrlForRef(owner: String, repo: String, ref: String): String = when {
        Regex("^[0-9a-fA-F]{7,40}$").matches(ref) ->
            "https://github.com/$owner/$repo/archive/$ref.zip"
        ref.startsWith("Nac_Unchained_", ignoreCase = true) ||
            Regex("^v\\d").containsMatchIn(ref) ->
            "https://github.com/$owner/$repo/archive/refs/tags/$ref.zip"
        else ->
            "https://github.com/$owner/$repo/archive/refs/heads/$ref.zip"
    }

    private fun computeFileHash(file: File, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm)
        FileInputStream(file).buffered().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "%.2f MB".format(bytes / (1024f * 1024f))
    }
}
