package com.example

import com.example.data.ssh.NacSshClient
import com.example.data.ssh.TarArchiveBuilder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class TarArchiveBuilderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun buildFromDirectory_producesValidUstarArchiveWithModesLongLinkAndMd5() {
        val source = tempFolder.newFolder("pkg")
        val nestedDir = File(source, "scripts/sub")
        nestedDir.mkdirs()

        val regularFile = File(source, "README.txt").apply {
            writeText("nac_unchained test readme\n")
        }
        val scriptFile = File(nestedDir, "install.sh").apply {
            writeText("#!/bin/sh\necho ok\n")
        }

        val longDir = File(source, "very_long_directory_name_segment_01/very_long_directory_name_segment_02")
        longDir.mkdirs()
        val longFile = File(longDir, "extra_long_configuration_file_name_for_gnu_longlink_test.cfg").apply {
            writeText("enabled=1\n")
        }
        val expectedLongRelPath =
            "very_long_directory_name_segment_01/very_long_directory_name_segment_02/extra_long_configuration_file_name_for_gnu_longlink_test.cfg"
        assertTrue(expectedLongRelPath.toByteArray(Charsets.UTF_8).size > 100)

        // Ignored metadata folder should not appear in the archive.
        File(source, ".git").mkdirs()
        File(source, ".git/HEAD").writeText("ref: refs/heads/main\n")

        val outTar = File(tempFolder.root, "out/package.tar")
        val bundle = TarArchiveBuilder.buildFromDirectory(source, outTar)

        assertTrue(outTar.exists())
        assertEquals(outTar.length(), bundle.sizeBytes)
        assertEquals(0L, bundle.sizeBytes % 512L)
        assertEquals(3, bundle.fileCount)

        val actualBytes = outTar.readBytes()
        val computedMd5 = MessageDigest.getInstance("MD5")
            .digest(actualBytes)
            .joinToString("") { "%02x".format(it) }
        assertEquals(computedMd5, bundle.md5)

        // Parse and validate every USTAR block header and entry payload.
        val parsedEntries = parseTar(actualBytes)
        val byPath = parsedEntries.associateBy { it.path }

        assertTrue(byPath.containsKey("scripts/"))
        assertEquals("0000755", byPath.getValue("scripts/").modeOctal)
        assertEquals('5', byPath.getValue("scripts/").typeFlag)

        assertTrue(byPath.containsKey("scripts/sub/"))
        assertEquals("0000755", byPath.getValue("scripts/sub/").modeOctal)
        assertEquals('5', byPath.getValue("scripts/sub/").typeFlag)

        assertTrue(byPath.containsKey("README.txt"))
        assertEquals("0000644", byPath.getValue("README.txt").modeOctal)
        assertEquals('0', byPath.getValue("README.txt").typeFlag)
        assertArrayEquals(regularFile.readBytes(), byPath.getValue("README.txt").content)

        assertTrue(byPath.containsKey("scripts/sub/install.sh"))
        assertEquals("0000755", byPath.getValue("scripts/sub/install.sh").modeOctal)
        assertEquals('0', byPath.getValue("scripts/sub/install.sh").typeFlag)
        assertArrayEquals(scriptFile.readBytes(), byPath.getValue("scripts/sub/install.sh").content)

        assertTrue(byPath.containsKey(expectedLongRelPath))
        assertEquals("0000644", byPath.getValue(expectedLongRelPath).modeOctal)
        assertArrayEquals(longFile.readBytes(), byPath.getValue(expectedLongRelPath).content)

        assertTrue(parsedEntries.none { it.path.startsWith(".git") })

        // Verify deterministic output across repeated builds.
        val outTar2 = File(tempFolder.root, "out/package2.tar")
        val bundle2 = TarArchiveBuilder.buildFromDirectory(source, outTar2)
        assertEquals(bundle.sizeBytes, bundle2.sizeBytes)
        assertEquals(bundle.md5, bundle2.md5)
    }

    @Test
    fun validateRelativePath_rejectsUnsafePaths() {
        val unsafe = listOf(
            "",
            "   ",
            "/etc/passwd",
            "../escape.sh",
            "scripts/../../escape.sh",
            "./dot.sh",
            "scripts/./sub.sh",
            "null\u0000byte.txt",
        )
        for (path in unsafe) {
            try {
                TarArchiveBuilder.validateRelativePath(path)
                fail("Expected IllegalArgumentException for unsafe path: '$path'")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        }
        TarArchiveBuilder.validateRelativePath("scripts/install.sh")
        TarArchiveBuilder.validateRelativePath("README.md")
    }

    @Test
    fun isSafeTarCommand_allowsOnlyExpectedTarPathsAndBusybox() {
        assertTrue(NacSshClient.isSafeTarCommand("tar"))
        assertTrue(NacSshClient.isSafeTarCommand("/bin/tar"))
        assertTrue(NacSshClient.isSafeTarCommand("/usr/bin/tar"))
        assertTrue(NacSshClient.isSafeTarCommand("/opt/bin/tar"))
        assertTrue(NacSshClient.isSafeTarCommand("busybox tar"))
        assertTrue(NacSshClient.isSafeTarCommand("/bin/busybox tar"))

        assertFalse(NacSshClient.isSafeTarCommand(""))
        assertFalse(NacSshClient.isSafeTarCommand("tar; rm -rf /"))
        assertFalse(NacSshClient.isSafeTarCommand("/bin/../bin/tar"))
        assertFalse(NacSshClient.isSafeTarCommand("sh -c tar"))
        assertFalse(NacSshClient.isSafeTarCommand("/bin/busybox sh"))
    }

    private data class ParsedTarEntry(
        val path: String,
        val modeOctal: String,
        val typeFlag: Char,
        val content: ByteArray,
    )

    private fun parseTar(bytes: ByteArray): List<ParsedTarEntry> {
        val entries = mutableListOf<ParsedTarEntry>()
        var offset = 0
        var pendingLongName: String? = null

        while (offset + 512 <= bytes.size) {
            val header = bytes.copyOfRange(offset, offset + 512)
            if (header.all { it == 0.toByte() }) {
                // Verify two trailing zero blocks exist.
                assertTrue(offset + 1024 <= bytes.size)
                assertTrue(bytes.copyOfRange(offset + 512, offset + 1024).all { it == 0.toByte() })
                break
            }

            // Verify USTAR magic and checksum.
            val magic = String(header, 257, 5, Charsets.US_ASCII)
            assertEquals("ustar", magic)
            val storedChecksum = String(header, 148, 8, Charsets.US_ASCII).trim('\u0000', ' ').toLong(8)
            var computedChecksum = 0L
            for (i in 0 until 512) {
                val b = if (i in 148 until 156) ' '.code else (header[i].toInt() and 0xFF)
                computedChecksum += b
            }
            assertEquals(storedChecksum, computedChecksum)

            val rawName = String(header, 0, 100, Charsets.UTF_8).substringBefore('\u0000')
            val modeOctal = String(header, 100, 8, Charsets.US_ASCII).substringBefore('\u0000')
            val sizeStr = String(header, 124, 12, Charsets.US_ASCII).substringBefore('\u0000').trim()
            val size = if (sizeStr.isEmpty()) 0L else sizeStr.toLong(8)
            val typeFlag = header[156].toInt().toChar()

            offset += 512
            val payload = if (size > 0L) bytes.copyOfRange(offset, offset + size.toInt()) else ByteArray(0)
            val paddedSize = if (size == 0L) 0 else (((size + 511L) / 512L) * 512L).toInt()
            offset += paddedSize

            if (typeFlag == 'L') {
                assertEquals("././@LongLink", rawName)
                pendingLongName = String(payload, Charsets.UTF_8).substringBefore('\u0000')
            } else {
                val effectivePath = pendingLongName ?: rawName
                pendingLongName = null
                entries.add(ParsedTarEntry(effectivePath, modeOctal, typeFlag, payload))
            }
        }
        return entries
    }
}
