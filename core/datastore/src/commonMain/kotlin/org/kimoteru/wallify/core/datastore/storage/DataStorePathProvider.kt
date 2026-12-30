package org.kimoteru.wallify.core.datastore.storage

/** Tells where the preferences file lies, each platform has its own folder for it. */
expect class DataStorePathProvider {
    /** Absolute path of the preferences file. */
    fun producePath(): String
}