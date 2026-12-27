package com.example.data.ssh

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

data class TarArchiveBundle(
    val tarFile: File,
    val sizeBytes: Long,
    val md5: String,
    val fileCount: Int,
)

/**
 * Pure-Kotlin POSIX/USTAR tar writer with safe path validation, GNU LongLink support
 * for paths over 100 bytes, deterministic ordering, and MD5 digest computation.
 */
object TarArchiveBuilder {

    private const val BLOCK_SIZE = 512
    private const val TYPE_DIR = '5'.code.toByte()
    private const val TYPE_FILE = '0'.code.toByte()
    private const val TYPE_LONG_NAME = 'L'.code.toByte()

    fun buildFromDirectory(
        sourceDir: File,
        outputTarFile: File,
        onProgress: ((Float) -> Unit)? = null,
    ): TarArchiveBundle {
        require(sourceDir.isDirectory) { "Source directory does not exist: ${sourceDir.name}" }
        val canonicalRoot = sourceDir.canonicalPath.trimEnd(File.separatorChar) + File.separator

        val dirs = mutableListOf<String>()
        val files = mutableListOf<Pair<File, String>>()
        collectSafeEntries(sourceDir, canonicalRoot, dirs, files)
        dirs.sort()
        files.sortBy { it.second }

        require(files.isNotEmpty()) { "No regular files found to archive." }

        outputTarFile.parentFile?.mkdirs()
        val md5Digest = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(16 * 1024)

        FileOutputStream(outputTarFile).use { fos ->
            BufferedOutputStream(fos, 32 * 1024).use { bos ->
                DigestOutputStream(bos, md5Digest).use { dos ->
                    for (relDir in dirs) {
                        val dirPath = if (relDir.endsWith('/')) relDir else "$relDir/"
                        writeHeader(
                            out = dos,
                            path = dirPath,
                            sizeBytes = 0L,
                            mode = 0x1ED, // 0755
                            typeFlag = TYPE_DIR,
                        )
                    }

                    files.forEachIndexed { idx, (file, relPath) ->
                        val fileSize = file.length()
                        val mode = if (relPath.endsWith(".sh")) 0x1ED else 0x1A4 // 0755 or 0644
                        writeHeader(
                            out = dos,
                            path = relPath,
                            sizeBytes = fileSize,
                            mode = mode,
                            typeFlag = TYPE_FILE,
                        )

                        var written = 0L
                        BufferedInputStream(FileInputStream(file), 16 * 1024).use { bis ->
                            while (true) {
                                val read = bis.read(buffer)
                                if (read <= 0) break
                                dos.write(buffer, 0, read)
                                written += read
                            }
                        }
                        require(written == fileSize) { "File changed while archiving: $relPath" }
                        writePadding(dos, fileSize)
                        onProgress?.invoke((idx + 1).toFloat() / files.size.toFloat())
                    }

                    // Two 512-byte zero blocks terminate a tar archive.
                    dos.write(ByteArray(BLOCK_SIZE * 2))
                    dos.flush()
                }
            }
        }

        val md5Hex = md5Digest.digest().joinToString("") { "%02x".format(it) }
        return TarArchiveBundle(
            tarFile = outputTarFile,
            sizeBytes = outputTarFile.length(),
            md5 = md5Hex,
            fileCount = files.size,
        )
    }

    private fun collectSafeEntries(
        current: File,
        canonicalRoot: String,
        dirs: MutableList<String>,
        files: MutableList<Pair<File, String>>,
    ) {
        val children = current.listFiles().orEmpty().sortedBy { it.name }
        for (child in children) {
            // Skip hidden OS metadata directories or unsafe symlinks.
            if (child.name == ".git" || child.name == "__MACOSX") continue
            val canonicalChild = child.canonicalPath
            if (!canonicalChild.startsWith(canonicalRoot)) {
                error("Unsafe path or symlink detected outside archive root: ${child.name}")
            }
            val relative = canonicalChild.removePrefix(canonicalRoot).replace(File.separatorChar, '/')
            validateRelativePath(relative)
            if (child.isDirectory) {
                dirs.add(relative)
                collectSafeEntries(child, canonicalRoot, dirs, files)
            } else if (child.isFile) {
                files.add(child to relative)
            }
        }
    }

    fun validateRelativePath(relativePath: String) {
        require(relativePath.isNotBlank()) { "Empty archive path" }
        require(!relativePath.startsWith('/')) { "Absolute path rejected: $relativePath" }
        require(!relativePath.contains('\u0000')) { "Null byte rejected: $relativePath" }
        val segments = relativePath.split('/')
        require(segments.none { it == ".." || it == "." }) { "Path traversal rejected: $relativePath" }
    }

    private fun writeHeader(
        out: OutputStream,
        path: String,
        sizeBytes: Long,
        mode: Int,
        typeFlag: Byte,
    ) {
        val pathBytes = path.toByteArray(Charsets.UTF_8)
        val headerName: ByteArray
        if (pathBytes.size > 100) {
            // GNU LongLink record for paths exceeding standard 100-byte USTAR name field.
            val longData = pathBytes + byteArrayOf(0)
            val longHeader = createRawHeader(
                nameBytes = "././@LongLink".toByteArray(Charsets.UTF_8),
                sizeBytes = longData.size.toLong(),
                mode = 0x1A4,
                typeFlag = TYPE_LONG_NAME,
            )
            out.write(longHeader)
            out.write(longData)
            writePadding(out, longData.size.toLong())
            headerName = pathBytes.copyOf(100)
        } else {
            headerName = pathBytes
        }

        val header = createRawHeader(
            nameBytes = headerName,
            sizeBytes = sizeBytes,
            mode = mode,
            typeFlag = typeFlag,
        )
        out.write(header)
    }

    private fun createRawHeader(
        nameBytes: ByteArray,
        sizeBytes: Long,
        mode: Int,
        typeFlag: Byte,
    ): ByteArray {
        val header = ByteArray(BLOCK_SIZE)
        System.arraycopy(nameBytes, 0, header, 0, minOf(nameBytes.size, 100))

        writeOctal(header, 100, 8, mode.toLong())
        writeOctal(header, 108, 8, 0L) // uid
        writeOctal(header, 116, 8, 0L) // gid
        writeOctal(header, 124, 12, sizeBytes)
        writeOctal(header, 136, 12, 0L) // deterministic mtime

        // Checksum field filled with ASCII spaces during computation.
        for (i in 148 until 156) header[i] = ' '.code.toByte()

        header[156] = typeFlag

        // USTAR magic and version.
        val magic = "ustar".toByteArray(Charsets.US_ASCII)
        System.arraycopy(magic, 0, header, 257, magic.size)
        header[262] = 0
        header[263] = '0'.code.toByte()
        header[264] = '0'.code.toByte()

        var checksum = 0L
        for (b in header) {
            checksum += (b.toInt() and 0xFF)
        }
        val chksumStr = String.format("%06o\u0000 ", checksum)
        val chksumBytes = chksumStr.toByteArray(Charsets.US_ASCII)
        System.arraycopy(chksumBytes, 0, header, 148, minOf(chksumBytes.size, 8))

        return header
    }

    private fun writeOctal(buffer: ByteArray, offset: Int, length: Int, value: Long) {
        val octal = value.toString(8)
        val digits = length - 1
        val padded = octal.padStart(digits, '0').takeLast(digits)
        val bytes = padded.toByteArray(Charsets.US_ASCII)
        System.arraycopy(bytes, 0, buffer, offset, bytes.size)
        buffer[offset + length - 1] = 0
    }

    private fun writePadding(out: OutputStream, writtenBytes: Long) {
        val remainder = (writtenBytes % BLOCK_SIZE).toInt()
        if (remainder != 0) {
            out.write(ByteArray(BLOCK_SIZE - remainder))
        }
    }
}
