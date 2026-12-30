package org.kimoteru.wallify.core.datastore.storage

import android.content.Context
import org.koin.core.annotation.Singleton

/** The preferences file lies in the private files of the Android app. */
@Singleton
actual class DataStorePathProvider(
    private val context: Context
) {
    /** Absolute path of the preferences file. */
    actual fun producePath(): String =
        context.filesDir.resolve(PREFERENCES_FILE_NAME).absolutePath
}