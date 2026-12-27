package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "modules")
data class ModuleEntity(
    @PrimaryKey val id: String,
    val numberPrefix: String,
    val displayName: String,
    val description: String,
    val categoryName: String,
    val isDeprecated: Boolean,
    val isFromLiveRepo: Boolean,
    val isNewInRepo: Boolean,
    val sha: String,
    val htmlUrl: String,
    val hasCheckCleanScript: Boolean,
    val updatedAtMillis: Long,
)

@Entity(tableName = "commits")
data class CommitEntity(
    @PrimaryKey val sha: String,
    val shortSha: String,
    val message: String,
    val author: String,
    val dateIso: String,
    val htmlUrl: String,
    val orderIndex: Int,
)

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val type: String,
    val title: String,
    val detail: String,
    val isSuccess: Boolean,
)
