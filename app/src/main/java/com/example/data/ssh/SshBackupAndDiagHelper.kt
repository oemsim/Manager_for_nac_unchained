package com.example.data.ssh

import com.example.domain.VerifiedBaseline
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.GZIPOutputStream

/**
 * Modular helper for read-only NAC factory backup extraction (`/opt/nac-unchained/backup/`)
 * and upstream v2.2 diagnostics (`feature-apply.sh --status`, batch `check-clean.sh`).
 */
internal object SshBackupAndDiagHelper {

    suspend fun pullFactoryBackupsToFile(
        session: Session?,
        targetFile: File,
        onLog: (String) -> Unit,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val backupRoot = VerifiedBaseline.BACKUP_ROOT_PATH

            val folderOut = execCapture(active, "ls -1 ${shellQuote(backupRoot)} 2>/dev/null || true")
            val folders = folderOut.stdout
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .sorted()
                .toList()
            if (folders.isEmpty()) {
                error("Ünite üzerinde $backupRoot/ altında kopyalanacak fabrika yedeği bulunamadı.")
            }

            onLog("• Fabrika yedekleri bulundu (${folders.size} klasör): ${folders.joinToString(", ")}")
            targetFile.parentFile?.mkdirs()

            val hasTar = execCapture(active, "command -v tar >/dev/null 2>&1 && echo YES || echo NO")
                .stdout.trim().equals("YES", ignoreCase = true)

            if (hasTar) {
                onLog("• Salt okunur tar akışı ile yedekler çekiliyor (NAC üzerindeki yedeklere dokunulmaz)...")
                val tarCode = streamTarToGzip(active, "/opt/nac-unchained", "backup", targetFile)
                if (tarCode == 0 && targetFile.isFile && targetFile.length() > 64L) {
                    onLog("✓ Fabrika yedekleri tar.gz olarak indirildi (${targetFile.length()} bayt).")
                    return@runCatching folders
                }
                onLog("⚠ tar akışı tamamlanamadı (kod: $tarCode); SFTP özyinelemeli yedek indirmeye geçiliyor...")
                if (targetFile.exists()) targetFile.delete()
            } else {
                onLog("• NAC üzerinde 'tar' bulunamadı; SFTP özyinelemeli indirme kullanılıyor...")
            }

            sftpBackupTreeToTarGz(active, backupRoot, targetFile, onLog)
            require(targetFile.isFile && targetFile.length() > 32L) {
                "SFTP yedek arşivi oluşturulamadı."
            }
            onLog("✓ Fabrika yedekleri SFTP ile tar.gz olarak indirildi (${targetFile.length()} bayt).")
            folders
        }
    }

    suspend fun runFeatureApplyStatus(
        session: Session?,
        remotePath: String,
        onLog: (String) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val qBase = shellQuote(remotePath.trim().trimEnd('/').ifBlank { VerifiedBaseline.REMOTE_STAGE_PATH })
            val probeCmd = "for p in " +
                "${VerifiedBaseline.FEATURES_ROOT_PATH}/06_AA_Proxy_Cluster_Map/feature-apply.sh " +
                "${VerifiedBaseline.FEATURES_ROOT_PATH}/02_Wireless_AA_CarPlay/feature-apply.sh " +
                "/opt/nac-unchained/_framework/feature-apply.sh " +
                "$qBase/06_AA_Proxy_Cluster_Map/feature-apply.sh " +
                "$qBase/_framework/feature-apply.sh; do " +
                "if [ -f \"\$p\" ]; then echo \"\$p\"; break; fi; done"
            val scriptPath = execCapture(active, probeCmd).stdout.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                ?: error("feature-apply.sh bulunamadı (Modül 06/02 kurulu değil veya v2.2 paketi aktarılmamış).")

            val cmd = "sh ${shellQuote(scriptPath)} --status 2>&1"
            onLog("$ $cmd")
            val res = execCapture(active, cmd, timeoutMs = 20_000)
            res.stdout.lineSequence().forEach { line ->
                if (line.isNotBlank()) onLog("  $line")
            }
            if (res.stderr.isNotBlank()) {
                res.stderr.lineSequence().forEach { line ->
                    if (line.isNotBlank()) onLog("  $line")
                }
            }
            val summary = (res.stdout + "\n" + res.stderr).trim()
            if (res.exitCode != 0 && summary.isBlank()) {
                error("feature-apply.sh --status çıkış kodu ${res.exitCode} ile döndü.")
            }
            summary.ifBlank { "OK" }
        }
    }

    suspend fun runAllCheckClean(
        session: Session?,
        remotePath: String,
        onLog: (String) -> Unit,
    ): Result<Map<String, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val base = remotePath.trim().trimEnd('/').ifBlank { VerifiedBaseline.REMOTE_STAGE_PATH }
            val qBase = shellQuote(base)
            val listCmd = "for f in $qBase/*/check-clean.sh; do [ -f \"\$f\" ] && basename \"\$(dirname \"\$f\")\"; done 2>/dev/null | sort"
            val modules = execCapture(active, listCmd).stdout
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() && it.matches(Regex("^[A-Za-z0-9._-]+$")) }
                .toList()

            if (modules.isEmpty()) {
                error("$base altında check-clean.sh scripti bulunamadı. Önce v2.2 paketini aktarın.")
            }

            onLog("• Toplu check-clean.sh kontrolü başlatılıyor (${modules.size} modül, salt okunur)...")
            val results = linkedMapOf<String, Boolean>()
            for (mod in modules) {
                val cmd = "cd $qBase && sh ${shellQuote("$mod/check-clean.sh")} 2>&1"
                val res = execCapture(active, cmd, timeoutMs = 20_000)
                val ok = res.exitCode == 0
                results[mod] = ok
                onLog("${if (ok) "✓" else "⚠"} check-clean ($mod): kod=${res.exitCode}")
                res.stdout.lineSequence().filter { it.isNotBlank() }.take(3).forEach {
                    onLog("    $it")
                }
            }
            val passed = results.values.count { it }
            onLog("• Toplu check-clean.sh özeti: $passed / ${results.size} temiz.")
            results
        }
    }

    private fun streamTarToGzip(
        session: Session,
        parentDir: String,
        targetName: String,
        outFile: File,
    ): Int {
        val channel = session.openChannel("exec") as ChannelExec
        return try {
            channel.setCommand("tar -cf - -C ${shellQuote(parentDir)} ${shellQuote(targetName)}")
            val errBuf = ByteArrayOutputStream()
            channel.setErrStream(errBuf)
            val input = channel.inputStream
            channel.connect(15_000)

            GZIPOutputStream(FileOutputStream(outFile)).use { gz ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    gz.write(buf, 0, read)
                }
                gz.finish()
            }

            val deadline = System.currentTimeMillis() + 10_000L
            while (!channel.isClosed && System.currentTimeMillis() < deadline) {
                Thread.sleep(40L)
            }
            channel.exitStatus
        } finally {
            runCatching { channel.disconnect() }
        }
    }

    private fun sftpBackupTreeToTarGz(
        session: Session,
        remoteRoot: String,
        outFile: File,
        onLog: (String) -> Unit,
    ) {
        val sftp = session.openChannel("sftp") as ChannelSftp
        try {
            sftp.connect(15_000)
            GZIPOutputStream(FileOutputStream(outFile)).use { gz ->
                var fileCount = 0
                fun walk(remotePath: String, relPath: String) {
                    @Suppress("UNCHECKED_CAST")
                    val entries = sftp.ls(remotePath) as VectorCompat
                    for (entry in entries) {
                        val name = entry.filename
                        if (name == "." || name == "..") continue
                        val childRemote = "$remotePath/$name"
                        val childRel = if (relPath.isEmpty()) name else "$relPath/$name"
                        if (entry.attrs.isDir) {
                            writeTarHeader(gz, "$childRel/", 0L, true)
                            walk(childRemote, childRel)
                        } else if (!entry.attrs.isLink) {
                            val bytes = ByteArrayOutputStream()
                            sftp.get(childRemote, bytes)
                            val data = bytes.toByteArray()
                            writeTarHeader(gz, childRel, data.size.toLong(), false)
                            gz.write(data)
                            val pad = (512 - (data.size % 512)) % 512
                            if (pad > 0) gz.write(ByteArray(pad))
                            fileCount++
                        }
                    }
                }
                walk(remoteRoot, "backup")
                // Two 512-byte zero blocks terminate a POSIX tar archive
                gz.write(ByteArray(1024))
                gz.finish()
                onLog("• SFTP ile $fileCount yedek dosyası arşivlendi.")
            }
        } finally {
            runCatching { sftp.disconnect() }
        }
    }

    private fun writeTarHeader(out: OutputStream, name: String, size: Long, isDir: Boolean) {
        val header = ByteArray(512)
        val safeName = name.take(100).toByteArray(Charsets.UTF_8)
        System.arraycopy(safeName, 0, header, 0, safeName.size)
        val mode = if (isDir) "0000755\u0000" else "0000644\u0000"
        mode.toByteArray(Charsets.US_ASCII).copyInto(header, 100)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 108)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 116)
        val sizeOct = String.format("%011o\u0000", if (isDir) 0L else size)
        sizeOct.toByteArray(Charsets.US_ASCII).copyInto(header, 124)
        val mtimeOct = String.format("%011o\u0000", System.currentTimeMillis() / 1000L)
        mtimeOct.toByteArray(Charsets.US_ASCII).copyInto(header, 136)
        // Fill checksum field with spaces first
        "        ".toByteArray(Charsets.US_ASCII).copyInto(header, 148)
        header[156] = (if (isDir) '5' else '0').code.toByte()
        "ustar\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 257)
        "00".toByteArray(Charsets.US_ASCII).copyInto(header, 263)
        var sum = 0
        for (b in header) sum += b.toInt() and 0xFF
        val chk = String.format("%06o\u0000 ", sum)
        chk.toByteArray(Charsets.US_ASCII).copyInto(header, 148)
        out.write(header)
    }

    private data class CaptureResult(val exitCode: Int, val stdout: String, val stderr: String)

    private fun execCapture(session: Session, command: String, timeoutMs: Int = 15_000): CaptureResult {
        val channel = session.openChannel("exec") as ChannelExec
        return try {
            channel.setCommand(command)
            val out = ByteArrayOutputStream()
            val err = ByteArrayOutputStream()
            channel.outputStream = null
            channel.setErrStream(err)
            val input = channel.inputStream
            channel.connect(timeoutMs)

            val buf = ByteArray(4096)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                while (input.available() > 0) {
                    val read = input.read(buf, 0, buf.size)
                    if (read < 0) break
                    out.write(buf, 0, read)
                }
                if (channel.isClosed && input.available() == 0) break
                Thread.sleep(25L)
            }
            CaptureResult(
                exitCode = channel.exitStatus,
                stdout = out.toString(Charsets.UTF_8.name()),
                stderr = err.toString(Charsets.UTF_8.name()),
            )
        } finally {
            runCatching { channel.disconnect() }
        }
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}

private typealias VectorCompat = java.util.Vector<ChannelSftp.LsEntry>
