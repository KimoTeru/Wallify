package org.kimoteru.wallify.core.datastore.storage

import org.kimoteru.wallify.core.common.files.appDirectory
import org.koin.core.annotation.Singleton

@Singleton
class JvmDataStorePathProvider : DataStorePathProvider {
    override fun producePath(): String = appDirectory().resolve(PREFERENCES_FILE_NAME).absolutePath
}