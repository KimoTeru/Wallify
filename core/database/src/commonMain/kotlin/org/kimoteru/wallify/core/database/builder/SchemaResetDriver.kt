package org.kimoteru.wallify.core.database.builder

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.execSQL
import org.kimoteru.wallify.core.database.AppDatabase

/** Whether the file already holds the table where Room keeps the hash. */
private const val HAS_HASH = "SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name = 'room_master_table'"

/** The hash of the tables the file was made with. */
private const val SAVED_HASH = "SELECT identity_hash FROM room_master_table WHERE id = 42"

/**
 * Before the first release the version of the database stays the same, and Room refuses to open a file whose tables
 * have changed under the same version. Here such a file is marked with another version before Room looks at it, and
 * Room then drops the tables and creates them anew (`fallbackToDestructiveMigration`). [schemaHash] is the hash of the
 * tables in the code; Room keeps the one of the file in the file.
 */
internal class SchemaResetDriver(
    private val driver: SQLiteDriver,
    private val schemaHash: String
) : SQLiteDriver by driver {

    override fun open(fileName: String): SQLiteConnection = driver.open(fileName).also { connection ->
        val savedHash = connection.savedHash()
        if (savedHash != null && savedHash != schemaHash) {
            connection.execSQL("PRAGMA user_version = ${AppDatabase.VERSION + 1}")
        }
    }

    /** `null` for a new file. */
    private fun SQLiteConnection.savedHash(): String? {
        val hasHash = prepare(HAS_HASH).use { row -> row.step() && row.getLong(0) > 0 }

        return if (hasHash) prepare(SAVED_HASH).use { row -> if (row.step()) row.getText(0) else null } else null
    }
}