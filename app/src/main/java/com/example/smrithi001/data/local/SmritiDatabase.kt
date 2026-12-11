package com.example.smrithi001.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.smrithi001.data.local.converter.Converters
import com.example.smrithi001.data.local.dao.NoteDao
import com.example.smrithi001.data.local.dao.TaskDao
import com.example.smrithi001.data.local.entity.NoteEntity
import com.example.smrithi001.data.local.entity.TaskEntity

@Database(
    entities = [TaskEntity::class, NoteEntity::class],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class SmritiDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE tasks ADD COLUMN customIntervalDays INTEGER NOT NULL DEFAULT 1")
                connection.execSQL("ALTER TABLE tasks ADD COLUMN lastTriggeredAt INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE tasks ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'text'")
                connection.execSQL("ALTER TABLE tasks ADD COLUMN parserConfidence REAL")
                connection.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceRule TEXT")
                connection.execSQL("ALTER TABLE tasks ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING_SYNC'")
                connection.execSQL("ALTER TABLE tasks ADD COLUMN cancelledAt INTEGER")
            }
        }
    }
}
