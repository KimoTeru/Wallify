package org.kimoteru.wallify.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/** The real schema and queries on a database that lives only in memory. */
internal fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()