package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ModuleEntity::class,
        CommitEntity::class,
        ActionLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun moduleDao(): ModuleDao
    abstract fun commitDao(): CommitDao
    abstract fun actionLogDao(): ActionLogDao
}
