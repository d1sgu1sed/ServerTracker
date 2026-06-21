package com.servertracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.servertracker.data.local.dao.ServerDao
import com.servertracker.data.local.entities.ServerEntity

@Database(entities = [ServerEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
}
