package com.example.data.local

import android.content.Context
import android.net.Uri
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocalBackupRecord(
    val id: String,
    val fileName: String,
    val filePath: String,
    val createdAtMillis: Long,
    val sizeBytes: Long,
    val sha256: String,
    val host: String,
    val firmwareHint: String,
    val architecture: String,
    val moduleFolders: List<String>,
    val exportedToExternal: Boolean = false,
    val externalDisplayName: String = "",
    val lastVerifiedMillis: Long = 0L,
    val lastVerifyOk: Boolean = true,
)

/**
 * Manages durable in-app copies of NAC factory backups (`/opt/nac-unchained/backup/`) inside
 * `filesDir/nac_backups/` plus zero-permission Storage Access Framework (SAF) export to a
 * user-selected device/cloud folder that survives app uninstall or updates.
 */
class BackupVaultManager(
    private val vaultDir: File,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build(),
) {
    constructor(
        context: Context,
        moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build(),
    ) : this(File(context.filesDir, "nac_backups"), moshi)

    private val indexFile = File(vaultDir, "backups_index.json")
    private val listType = Types.newParameterizedType(List::class.java, LocalBackupRecord::class.java)
    private val adapter = moshi.adapter<List<LocalBackupRecord>>(listType).indent("  ")

    private val _backups = MutableStateFlow<List<LocalBackupRecord>>(emptyList())
    val backups: StateFlow<List<LocalBackupRecord>> = _backups.asStateFlow()

    init {
        if (!vaultDir.exists()) {
            vaultDir.mkdirs()
        }
        _backups.value = readIndexInternal()
    }

    fun tempTargetFile(prefix: String = "nac-backup"): File {
        if (!vaultDir.exists()) vaultDir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        return File(vaultDir, "${prefix}-${stamp}.tar.gz.tmp")
    }

    suspend fun commitPulledBackup(
        tempFile: File,
        host: String,
        firmwareHint: String,
        architecture: String,
        moduleFolders: List<String>,
    ): Result<LocalBackupRecord> = withContext(Dispatchers.IO) {
        runCatching {
            require(tempFile.isFile && tempFile.length() > 0L) {
                "İndirilen yedek arşivi boş veya bulunamadı."
            }
            if (!vaultDir.exists()) vaultDir.mkdirs()

            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
            val safeFw = firmwareHint.trim()
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(20)
                .ifBlank { "nac" }
            val fileName = "nac_unchained_backup_${safeFw}_${stamp}.tar.gz"
            val destFile = File(vaultDir, fileName)

            if (tempFile.absolutePath != destFile.absolutePath) {
                if (destFile.exists()) destFile.delete()
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }
            }

            val sha256 = computeSha256(destFile)
            val record = LocalBackupRecord(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                filePath = destFile.absolutePath,
                createdAtMillis = now,
                sizeBytes = destFile.length(),
                sha256 = sha256,
                host = host.trim(),
                firmwareHint = firmwareHint.trim(),
                architecture = architecture.trim(),
                moduleFolders = moduleFolders.sorted(),
                lastVerifiedMillis = now,
                lastVerifyOk = true,
            )

            val updated = listOf(record) + readIndexInternal().filterNot { it.id == record.id }
            writeIndexInternal(updated)
            _backups.value = updated
            record
        }
    }

    suspend fun exportToUri(
        context: Context,
        record: LocalBackupRecord,
        targetUri: Uri,
        displayName: String = record.fileName,
    ): Result<LocalBackupRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(record.filePath)
            require(src.isFile && src.length() > 0L) {
                "Yedek dosyası uygulama kasasında bulunamadı."
            }
            val resolver = context.contentResolver
            val out = resolver.openOutputStream(targetUri, "wt")
                ?: error("Seçilen cihaz klasörüne yazılamadı.")
            out.use { output ->
                FileInputStream(src).use { input ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            val updatedRecord = record.copy(
                exportedToExternal = true,
                externalDisplayName = displayName.ifBlank { record.fileName },
            )
            val updated = readIndexInternal().map { if (it.id == record.id) updatedRecord else it }
            writeIndexInternal(updated)
            _backups.value = updated
            updatedRecord
        }
    }

    suspend fun verifyBackup(recordId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val current = readIndexInternal()
            val target = current.firstOrNull { it.id == recordId }
                ?: error("Yedek kaydı bulunamadı.")
            val file = File(target.filePath)
            val ok = file.isFile &&
                file.length() == target.sizeBytes &&
                computeSha256(file).equals(target.sha256, ignoreCase = true)
            val updated = current.map {
                if (it.id == recordId) {
                    it.copy(lastVerifiedMillis = System.currentTimeMillis(), lastVerifyOk = ok)
                } else it
            }
            writeIndexInternal(updated)
            _backups.value = updated
            ok
        }
    }

    suspend fun deleteBackup(recordId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val current = readIndexInternal()
            val target = current.firstOrNull { it.id == recordId }
            if (target != null) {
                val f = File(target.filePath)
                if (f.exists()) f.delete()
            }
            val updated = current.filterNot { it.id == recordId }
            writeIndexInternal(updated)
            _backups.value = updated
        }
    }

    private fun readIndexInternal(): List<LocalBackupRecord> {
        if (!indexFile.isFile) return emptyList()
        return runCatching {
            val raw = indexFile.readText(Charsets.UTF_8)
            val parsed = adapter.fromJson(raw).orEmpty()
            parsed.filter { File(it.filePath).isFile }
        }.getOrElse { emptyList() }
    }

    private fun writeIndexInternal(list: List<LocalBackupRecord>) {
        if (!vaultDir.exists()) vaultDir.mkdirs()
        val json = adapter.toJson(list)
        val tmp = File(vaultDir, "backups_index.json.tmp")
        FileOutputStream(tmp).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        if (indexFile.exists()) indexFile.delete()
        if (!tmp.renameTo(indexFile)) {
            tmp.copyTo(indexFile, overwrite = true)
            tmp.delete()
        }
    }

    companion object {
        fun computeSha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    md.update(buf, 0, read)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
