package org.kimoteru.wallify.core.database.builder

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.database.AppDatabase
import org.kimoteru.wallify.core.database.AppDatabaseConstructor

/** Knows where the database file of a platform lies. */
expect class DatabaseBuilder {
    /** A builder pointed at that file. */
    fun builder(): RoomDatabase.Builder<AppDatabase>
}

/** Opens the database of the app with the shared settings. */
fun DatabaseBuilder.build(appDispatchers: AppDispatchers): AppDatabase = builder().buildDatabase(appDispatchers)

/** The database is only a copy of the backend's data: with another schema it is created anew, not migrated. */
internal fun RoomDatabase.Builder<AppDatabase>.buildDatabase(appDispatchers: AppDispatchers): AppDatabase =
    setDriver(SchemaResetDriver(BundledSQLiteDriver(), AppDatabaseConstructor.initialize().schemaHash()))
        .setQueryCoroutineContext(appDispatchers.io)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()