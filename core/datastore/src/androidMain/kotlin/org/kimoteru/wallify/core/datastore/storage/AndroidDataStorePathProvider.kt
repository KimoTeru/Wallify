package org.kimoteru.wallify.core.datastore.storage

import android.content.Context
import org.koin.core.annotation.Singleton

@Singleton
class AndroidDataStorePathProvider(
    private val context: Context
) : DataStorePathProvider {
    override fun producePath(): String =
        context.filesDir.resolve(PREFERENCES_FILE_NAME).absolutePath
}