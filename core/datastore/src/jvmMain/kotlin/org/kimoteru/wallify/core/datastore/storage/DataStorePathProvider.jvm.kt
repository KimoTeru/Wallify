package org.kimoteru.wallify.core.datastore.storage

import org.kimoteru.wallify.core.common.files.appDirectory
import org.koin.core.annotation.Singleton

/** The preferences file lies in the folder of the desktop app. */
@Singleton
actual class DataStorePathProvider {
    /** Absolute path of the preferences file. */
    actual fun producePath(): String = appDirectory().resolve(PREFERENCES_FILE_NAME).absolutePath
}