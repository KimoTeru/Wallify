package org.kimoteru.wallify.core.database.builder

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import org.kimoteru.wallify.core.database.AppDatabase
import org.koin.core.annotation.Singleton

/** The database file in the databases folder of the Android app. */
@Singleton
actual class DatabaseBuilder(
    private val context: Context
) {
    /** Creates the folder first: before the first database there is none. */
    actual fun builder(): RoomDatabase.Builder<AppDatabase> {
        val appContext = context.applicationContext
        val file = appContext.getDatabasePath(AppDatabase.FILE_NAME)
        file.parentFile?.mkdirs()
        return Room.databaseBuilder<AppDatabase>(
            context = appContext,
            name = file.absolutePath
        )
    }
}