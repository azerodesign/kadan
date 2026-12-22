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
 * v3 (v1.7.0): + tasks.priority (INTEGER NOT NULL DEFAULT 1),
 * tasks.recurrence (TEXT NOT NULL DEFAULT ''), dan tabel
 * custom_categories. MIGRATION_2_3 hanya ADD COLUMN ber-default +
 * CREATE TABLE baru; baris tugas/knote lama tidak disentuh. Tugas lama
 * kategori Rutinitas (isRecurring=1) di-backfill recurrence='harian'
 * supaya auto-roll langsung jalan untuk rutinitas yang sudah ada.
 *
 * The CREATE TABLE below must match the Note entity exactly (column
 * names, types, NOT NULL, primary key) or Room's post-migration schema
 * validation will refuse to open the database. Boolean -> INTEGER,
 * Long -> INTEGER, String -> TEXT, @PrimaryKey(autoGenerate) ->
 * INTEGER PRIMARY KEY AUTOINCREMENT.
 */
@Database(entities = [Task::class, Note::class, CustomCategory::class], version = 5, exportSchema = false)
abstract class KadanDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    abstract fun noteDao(): NoteDao

    abstract fun customCategoryDao(): CustomCategoryDao

    companion object {
        const val DATABASE_NAME = "kadan.db"
        const val DATABASE_VERSION = 5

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `tasks` ADD COLUMN `priority` INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE `tasks` ADD COLUMN `recurrence` TEXT NOT NULL DEFAULT ''"
                )
                // Rutinitas lama (flag isRecurring) jadi harian.
                db.execSQL(
                    "UPDATE `tasks` SET `recurrence` = 'harian' WHERE `isRecurring` = 1"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`icon` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        @Volatile
        private var instance: KadanDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN completedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        // v5 (v1.9.12): + tasks.reminderMode (0 notifikasi, 1 alarm
        // suara). ADD COLUMN ber-default saja; tugas lama jadi mode
        // notifikasi, tidak ada yang tiba-tiba bunyi alarm.
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): KadanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KadanDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build().also { instance = it }
            }
        }
    }
}
