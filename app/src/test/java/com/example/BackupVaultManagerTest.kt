package com.example

import com.example.data.local.BackupVaultManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupVaultManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun commitVerifyReloadAndDeleteBackup_worksEndToEnd() = runTest {
        val vaultDir = tempFolder.newFolder("vault")
        val manager = BackupVaultManager(vaultDir)

        val pulled = tempFolder.newFile("pulled.tar.gz.tmp")
        pulled.writeText("fake-tar-gz-backup-content-12345")

        val record = manager.commitPulledBackup(
            tempFile = pulled,
            host = "192.168.4.2",
            firmwareHint = "44.07.33.32",
            architecture = "armv7l",
            moduleFolders = listOf("06_AA_Proxy_Cluster_Map", "02_Wireless_AA_CarPlay"),
        ).getOrThrow()

        assertEquals(listOf("02_Wireless_AA_CarPlay", "06_AA_Proxy_Cluster_Map"), record.moduleFolders)
        assertTrue(File(record.filePath).isFile)
        assertEquals(1, manager.backups.value.size)

        // Verify SHA-256 passes
        assertTrue(manager.verifyBackup(record.id).getOrThrow())

        // Reloading from disk preserves metadata index
        val reloaded = BackupVaultManager(vaultDir)
        assertEquals(1, reloaded.backups.value.size)
        assertEquals(record.sha256, reloaded.backups.value.first().sha256)

        // Tampering file triggers SHA-256 mismatch
        File(record.filePath).writeText("corrupted-content")
        assertFalse(reloaded.verifyBackup(record.id).getOrThrow())
        assertFalse(reloaded.backups.value.first().lastVerifyOk)

        // Deleting removes both file and index record
        reloaded.deleteBackup(record.id).getOrThrow()
        assertTrue(reloaded.backups.value.isEmpty())
        assertFalse(File(record.filePath).exists())
    }
}
