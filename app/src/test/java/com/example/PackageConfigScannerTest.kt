package com.example

import com.example.data.local.PackageConfigScanner
import com.example.domain.ClusterTypeChoice
import com.example.domain.ConfigValueKind
import com.example.domain.EditableConfigFile
import com.example.domain.PreInstallConfig
import com.example.domain.matchesSelectedPrefixes
import com.example.domain.modulePrefixOf
import com.example.domain.overrideCountForFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PackageConfigScannerTest {

    @Test
    fun isSafeConfigPath_acceptsOnlySafeTextConfigs() {
        assertTrue(PackageConfigScanner.isSafeConfigPath("10_Misc_Stuff/settings.conf"))
        assertTrue(PackageConfigScanner.isSafeConfigPath("06_AA_Proxy_Cluster_Map/payload/config"))
        assertTrue(PackageConfigScanner.isSafeConfigPath("config.ini"))
        assertTrue(PackageConfigScanner.isSafeConfigPath("06_AA_Proxy_Cluster_Map/app.env"))
        assertTrue(PackageConfigScanner.isSafeConfigPath("options.txt"))

        assertFalse(PackageConfigScanner.isSafeConfigPath("../evil.conf"))
        assertFalse(PackageConfigScanner.isSafeConfigPath("/etc/a.conf"))
        assertFalse(PackageConfigScanner.isSafeConfigPath("01_AA_AutoStart/install.sh"))
        assertFalse(PackageConfigScanner.isSafeConfigPath("README.md"))
        assertFalse(PackageConfigScanner.isSafeConfigPath("about.txt"))
        assertFalse(PackageConfigScanner.isSafeConfigPath(""))
    }

    @Test
    fun parseEntries_handlesCrlfCommentsBooleansQuotesAndInlineComments() {
        val sample = buildString {
            append("# Enable album art\r\n")
            append("SHOW_ALBUM_ART=1 # inline note\r\n")
            append("USE_TRUE_FLAG=true\r\n")
            append("USE_YES_FLAG=no\r\n")
            append("USE_ON_FLAG=on\r\n")
            append("# Custom display title\r\n")
            append("CLUSTER_LABEL=\"Peugeot VP1\"\r\n")
            append("SINGLE_QUOTED='hello'\r\n")
        }

        val entries = PackageConfigScanner.parseEntries(sample)
        assertEquals(6, entries.size)

        assertEquals("SHOW_ALBUM_ART", entries[0].key)
        assertEquals("1", entries[0].defaultValue)
        assertEquals(ConfigValueKind.BOOLEAN_01, entries[0].kind)
        assertEquals("Enable album art • inline note", entries[0].comment)

        assertEquals(ConfigValueKind.BOOLEAN_TRUE_FALSE, entries[1].kind)
        assertEquals("true", entries[1].defaultValue)

        assertEquals(ConfigValueKind.BOOLEAN_YES_NO, entries[2].kind)
        assertEquals("no", entries[2].defaultValue)

        assertEquals(ConfigValueKind.BOOLEAN_ON_OFF, entries[3].kind)
        assertEquals("on", entries[3].defaultValue)

        assertEquals(ConfigValueKind.TEXT, entries[4].kind)
        assertEquals("Peugeot VP1", entries[4].defaultValue)
        assertEquals("Custom display title", entries[4].comment)

        assertEquals("hello", entries[5].defaultValue)
    }

    @Test
    fun applyOverridesToText_preservesCommentsOrderQuotesAndStrictLf() {
        val original = "# Header comment\r\nENABLED=0\r\nTITLE=\"Old\"\r\n# Footer\r\nMODE='auto'\r\n"
        val updated = PackageConfigScanner.applyOverridesToText(
            rawText = original,
            overrides = mapOf(
                "ENABLED" to "1",
                "TITLE" to "New\r\nTitle",
                "MODE" to "manual",
            ),
        )

        assertFalse(updated.contains('\r'))
        val lines = updated.split('\n')
        assertEquals("# Header comment", lines[0])
        assertEquals("ENABLED=1", lines[1])
        assertEquals("TITLE=\"NewTitle\"", lines[2])
        assertEquals("# Footer", lines[3])
        assertEquals("MODE='manual'", lines[4])
    }

    @Test
    fun scanZip_discoversOnlySafeConfigFiles() {
        val tempZip = File.createTempFile("nac_cfg_test_", ".zip")
        try {
            ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
                fun addEntry(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                addEntry("nac_unchained-v2.1/06_AA_Proxy_Cluster_Map/payload/config", "PICTURE=\"0 0 0 0\"\nCROP_FULL_ROUTE=\"10\"\nCROP_WINDOW_ROUTE=\"5\"\n")
                addEntry("nac_unchained-v2.1/10_Misc_Stuff/settings.conf", "# Track title\nSHOW_TITLE=1\n")
                addEntry("nac_unchained-v2.1/01_AA_AutoStart/install.sh", "#!/bin/sh\nFOO=bar\n")
                addEntry("nac_unchained-v2.1/README.md", "# Docs\nKEY=val\n")
            }

            val scanned = PackageConfigScanner.scanZip(tempZip)
            assertEquals(2, scanned.size)
            assertEquals("06_AA_Proxy_Cluster_Map/payload/config", scanned[0].relativePath)
            assertEquals("06", scanned[0].modulePrefix)
            assertEquals(3, scanned[0].entries.size)
            assertEquals("PICTURE", scanned[0].entries[0].key)
            assertEquals("10_Misc_Stuff/settings.conf", scanned[1].relativePath)
            assertEquals("10", scanned[1].modulePrefix)
            assertEquals(1, scanned[1].entries.size)
            assertEquals("SHOW_TITLE", scanned[1].entries[0].key)
        } finally {
            tempZip.delete()
        }
    }

    @Test
    fun clusterTypeChoice_mapsReplyValuesAndMigratesLegacySafely() {
        assertNull(ClusterTypeChoice.ASK_DURING_INSTALL.replyValue)
        assertEquals("", ClusterTypeChoice.KEEP_EXISTING.replyValue)
        assertEquals(ClusterTypeChoice.KEEP_EXISTING, ClusterTypeChoice.fromCode("keep"))
        assertEquals(ClusterTypeChoice.ASK_DURING_INSTALL, ClusterTypeChoice.fromCode("cirocco"))
        assertEquals(ClusterTypeChoice.ASK_DURING_INSTALL, ClusterTypeChoice.fromCode("visteon"))
        assertEquals(ClusterTypeChoice.ASK_DURING_INSTALL, ClusterTypeChoice.fromCode("unknown"))
    }

    @Test
    fun parseEntries_capturesMultiLineHeaderAndQuotedInlineComments() {
        val sample = buildString {
            append("# First comment line\n")
            append("# Second comment line\n")
            append("PICTURE=\"0 0 0 0\" # margin px\n")
            append("EMPTY_FLAG= # optional override\n")
        }

        val entries = PackageConfigScanner.parseEntries(sample)
        assertEquals(2, entries.size)
        assertEquals("0 0 0 0", entries[0].defaultValue)
        assertEquals("First comment line Second comment line • margin px", entries[0].comment)
        assertEquals("", entries[1].defaultValue)
        assertEquals("optional override", entries[1].comment)
    }

    @Test
    fun moduleFilterHelpers_scopeFilesAndOverrideCountsToSelectedModules() {
        assertEquals("06", modulePrefixOf("06_AA_Proxy_Cluster_Map"))
        assertEquals("03", modulePrefixOf("03_Display_Options"))
        assertEquals("", modulePrefixOf("global.conf"))

        val f06 = EditableConfigFile("06_AA_Proxy_Cluster_Map/payload/config", "06", emptyList())
        val f03 = EditableConfigFile("03_Display_Options/payload/config", "03", emptyList())
        val root = EditableConfigFile("global.conf", "", emptyList())

        assertTrue(f06.matchesSelectedPrefixes(setOf("06")))
        assertFalse(f03.matchesSelectedPrefixes(setOf("06")))
        assertTrue(root.matchesSelectedPrefixes(setOf("06")))

        val config = PreInstallConfig(
            configOverrides = mapOf(
                f06.relativePath to mapOf("PICTURE" to "1 1 1 1"),
                f03.relativePath to mapOf("OFFSET" to "2"),
                root.relativePath to mapOf("LOG" to "1"),
            ),
        )
        assertEquals(2, config.overrideCountForFiles(listOf(f06, root)))
        assertEquals(1, config.overrideCountForFiles(listOf(root)))
    }

    @Test
    fun scanZip_parsesV22CameraAndMiscConfigs() {
        val tempZip = File.createTempFile("nac_v22_cfg_test_", ".zip")
        try {
            ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
                fun addEntry(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                addEntry(
                    "nac_unchained-v2.2/08_Rear_Camera_Tweaks/payload/config",
                    "MENU=bottom\nVIEW=stretched\nCONTRAST=100\nTWO_CAMERAS=1\n",
                )
                addEntry(
                    "nac_unchained-v2.2/10_Misc_Stuff/payload/config",
                    "CAR_KEY=1\nCOVER_NO_LEAK=1\n",
                )
            }

            val scanned = PackageConfigScanner.scanZip(tempZip)
            assertEquals(2, scanned.size)

            val mod08 = scanned[0]
            assertEquals("08_Rear_Camera_Tweaks/payload/config", mod08.relativePath)
            assertEquals("08", mod08.modulePrefix)
            assertEquals(4, mod08.entries.size)
            assertEquals(ConfigValueKind.TEXT, mod08.entries.first { it.key == "MENU" }.kind)
            assertEquals(ConfigValueKind.TEXT, mod08.entries.first { it.key == "VIEW" }.kind)
            assertEquals(ConfigValueKind.TEXT, mod08.entries.first { it.key == "CONTRAST" }.kind)
            assertEquals(ConfigValueKind.BOOLEAN_01, mod08.entries.first { it.key == "TWO_CAMERAS" }.kind)

            val mod10 = scanned[1]
            assertEquals("10_Misc_Stuff/payload/config", mod10.relativePath)
            assertEquals("10", mod10.modulePrefix)
            assertEquals(2, mod10.entries.size)
            assertEquals(ConfigValueKind.BOOLEAN_01, mod10.entries.first { it.key == "CAR_KEY" }.kind)
            assertEquals(ConfigValueKind.BOOLEAN_01, mod10.entries.first { it.key == "COVER_NO_LEAK" }.kind)
        } finally {
            tempZip.delete()
        }
    }
}
