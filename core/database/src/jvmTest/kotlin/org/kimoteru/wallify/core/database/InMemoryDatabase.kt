package org.kimoteru.wallify.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

internal fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()