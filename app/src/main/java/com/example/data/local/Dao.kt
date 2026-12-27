package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ModuleDao {
    @Query("SELECT * FROM modules ORDER BY numberPrefix ASC, id ASC")
    fun observeModules(): Flow<List<ModuleEntity>>

    @Query("SELECT id FROM modules")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(modules: List<ModuleEntity>)

    @Query("DELETE FROM modules WHERE id NOT IN (:keepIds)")
    suspend fun deleteRemoved(keepIds: List<String>)
}

@Dao
interface CommitDao {
    @Query("SELECT * FROM commits ORDER BY orderIndex ASC")
    fun observeCommits(): Flow<List<CommitEntity>>

    @Query("DELETE FROM commits")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(commits: List<CommitEntity>)
}

@Dao
interface ActionLogDao {
    @Query("SELECT * FROM action_logs ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<ActionLogEntity>>

    @Insert
    suspend fun insert(log: ActionLogEntity)

    @Query("DELETE FROM action_logs")
    suspend fun clearAll()
}
