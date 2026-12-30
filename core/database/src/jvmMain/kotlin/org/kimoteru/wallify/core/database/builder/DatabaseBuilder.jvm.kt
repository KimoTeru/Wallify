package org.kimoteru.wallify.core.database.builder

import androidx.room.Room
import androidx.room.RoomDatabase
import org.kimoteru.wallify.core.common.files.appDirectory
import org.kimoteru.wallify.core.database.AppDatabase
import org.koin.core.annotation.Singleton

/** The database file in the folder of the app in the home of the user. */
@Singleton
actual class DatabaseBuilder {
    /** A builder pointed at [appDirectory]. */
    actual fun builder(): RoomDatabase.Builder<AppDatabase> {
        val file = appDirectory().resolve(AppDatabase.FILE_NAME)
        return Room.databaseBuilder<AppDatabase>(name = file.absolutePath)
    }
}