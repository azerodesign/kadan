package com.azerostudio.kadan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/*
 * Kadan database — Room, local only ("kadan.db").
 *
 * v1 (<= v1.5.9): tasks only.
 * v2 (v1.6.0): + notes (Obsidian-style markdown notes). The upgrade is a
 * real migration, NOT fallbackToDestructiveMigration: existing tasks
 * must survive the update untouched. MIGRATION_1_2 only CREATEs the new
 * table; it never alters or drops `tasks`.
 *
 * The CREATE TABLE below must match the Note entity exactly (column
 * names, types, NOT NULL, primary key) or Room's post-migration schema
 * validation will refuse to open the database. Boolean -> INTEGER,
 * Long -> INTEGER, String -> TEXT, @PrimaryKey(autoGenerate) ->
 * INTEGER PRIMARY KEY AUTOINCREMENT.
 */
@Database(entities = [Task::class, Note::class], version = 2, exportSchema = false)
abstract class KadanDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    abstract fun noteDao(): NoteDao

    companion object {
        const val DATABASE_NAME = "kadan.db"
        const val DATABASE_VERSION = 2

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, " +
                        "`pinned` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        @Volatile
        private var instance: KadanDatabase? = null

        fun get(context: Context): KadanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KadanDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
        }
    }
}
