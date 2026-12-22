package com.azerostudio.kadan.data

import android.content.Context
import android.database.Cursor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * DatabaseInspector (v1.6.0) — reads the REAL Room database for the
 * "Struktur data" screen. Nothing here is dummy/hardcoded: table list
 * and CREATE statements come from sqlite_master, column schema from
 * PRAGMA table_info, row counts from SELECT COUNT(*), sample records
 * from SELECT * ... LIMIT, and sizes from the actual files on disk
 * (kadan.db + -wal + -shm) via Context.getDatabasePath.
 *
 * Read-only by construction: it only ever runs SELECT / PRAGMA reads
 * on Room's readable database. It cannot modify or delete data.
 */

data class ColumnInfo(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val defaultValue: String?,
    val primaryKeyPosition: Int
)

data class TableInfo(
    val name: String,
    val createSql: String?,
    val rowCount: Long,
    val columns: List<ColumnInfo>,
    /** Sample records, column name -> display value, in column order. */
    val sampleRows: List<List<Pair<String, String>>>
)

data class IndexInfo(
    val name: String,
    val tableName: String,
    val createSql: String?
)

data class DatabaseSnapshot(
    val databaseName: String,
    val userVersion: Int,
    val pageSizeBytes: Long,
    val pageCount: Long,
    val fileSizeBytes: Long,
    val walSizeBytes: Long,
    val shmSizeBytes: Long,
    val tables: List<TableInfo>,
    val indexes: List<IndexInfo>
) {
    val totalRows: Long get() = tables.sumOf { it.rowCount }
    val totalFileBytes: Long get() = fileSizeBytes + walSizeBytes + shmSizeBytes
}

object DatabaseInspector {

    private const val SAMPLE_LIMIT = 20
    private const val VALUE_MAX_CHARS = 120

    suspend fun inspect(context: Context, database: KadanDatabase): DatabaseSnapshot =
        withContext(Dispatchers.IO) {
            val sqlite = database.openHelper.readableDatabase

            val userVersion = pragmaLong(sqlite, "PRAGMA user_version").toInt()
            val pageSize = pragmaLong(sqlite, "PRAGMA page_size")
            val pageCount = pragmaLong(sqlite, "PRAGMA page_count")

            // Real tables first (skip sqlite_sequence? No — show it too,
            // transparency is the point; it is labelled by its name.
            // Android's internal android_metadata is also shown.)
            val tableDefs = mutableListOf<Pair<String, String?>>()
            val indexes = mutableListOf<IndexInfo>()
            sqlite.query(
                "SELECT type, name, tbl_name, sql FROM sqlite_master " +
                    "WHERE type IN ('table', 'index') ORDER BY type DESC, name ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val type = cursor.getString(0)
                    val name = cursor.getString(1)
                    val tblName = cursor.getString(2)
                    val sql = if (cursor.isNull(3)) null else cursor.getString(3)
                    if (type == "table") {
                        tableDefs += name to sql
                    } else if (!name.startsWith("sqlite_autoindex")) {
                        indexes += IndexInfo(name, tblName, sql)
                    }
                }
            }

            val tables = tableDefs.map { (name, sql) ->
                val quoted = quoteIdentifier(name)
                val columns = mutableListOf<ColumnInfo>()
                sqlite.query("PRAGMA table_info($quoted)").use { cursor ->
                    // cid, name, type, notnull, dflt_value, pk
                    while (cursor.moveToNext()) {
                        columns += ColumnInfo(
                            name = cursor.getString(1) ?: "?",
                            type = cursor.getString(2)?.takeIf { it.isNotBlank() } ?: "—",
                            notNull = cursor.getInt(3) != 0,
                            defaultValue = if (cursor.isNull(4)) null else cursor.getString(4),
                            primaryKeyPosition = cursor.getInt(5)
                        )
                    }
                }
                val rowCount = sqlite.query("SELECT COUNT(*) FROM $quoted").use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                }
                val sampleRows = mutableListOf<List<Pair<String, String>>>()
                sqlite.query("SELECT * FROM $quoted LIMIT $SAMPLE_LIMIT").use { cursor ->
                    val names = cursor.columnNames.toList()
                    while (cursor.moveToNext()) {
                        sampleRows += names.mapIndexed { index, column ->
                            column to displayValue(cursor, index)
                        }
                    }
                }
                TableInfo(name, sql, rowCount, columns, sampleRows)
            }

            val dbFile = context.getDatabasePath(KadanDatabase.DATABASE_NAME)
            DatabaseSnapshot(
                databaseName = KadanDatabase.DATABASE_NAME,
                userVersion = userVersion,
                pageSizeBytes = pageSize,
                pageCount = pageCount,
                fileSizeBytes = fileSize(dbFile),
                walSizeBytes = fileSize(File(dbFile.path + "-wal")),
                shmSizeBytes = fileSize(File(dbFile.path + "-shm")),
                tables = tables,
                indexes = indexes
            )
        }

    private fun pragmaLong(
        sqlite: androidx.sqlite.db.SupportSQLiteDatabase,
        pragma: String
    ): Long = sqlite.query(pragma).use { cursor ->
        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
    }

    private fun fileSize(file: File): Long = if (file.exists()) file.length() else 0L

    /** Backtick-quote an identifier from sqlite_master (never user input). */
    private fun quoteIdentifier(name: String): String =
        "`" + name.replace("`", "``") + "`"

    private fun displayValue(cursor: Cursor, index: Int): String {
        if (cursor.isNull(index)) return "NULL"
        val raw = when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_BLOB -> "<blob ${cursor.getBlob(index)?.size ?: 0} byte>"
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index).toString()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toString()
            else -> cursor.getString(index) ?: "NULL"
        }
        val oneLine = raw.replace('\n', ' ').replace('\r', ' ')
        return if (oneLine.length > VALUE_MAX_CHARS) {
            oneLine.take(VALUE_MAX_CHARS) + "…"
        } else {
            oneLine
        }
    }
}
