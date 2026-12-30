package org.kimoteru.wallify.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** The same photo can sit in many lists, so order lives here and not in the item table. */
@Entity(
    tableName = "list_entry",
    primaryKeys = ["listKey", "position"],
    indices = [Index("itemId")]
)
data class ListEntryEntity(
    val listKey: String,
    val position: Int,
    val itemId: String
)

/**
 * A key without a row has never been loaded or was made stale. Keys of single items start with `item:`, so they never
 * meet the keys of lists. [isEnded] keeps a list that ends exactly on a page border from being asked for an empty page.
 */
@Entity(tableName = "list_state")
data class ListStateEntity(
    @PrimaryKey val listKey: String,
    val updatedAtEpochMillis: Long,
    val isEnded: Boolean = false
)