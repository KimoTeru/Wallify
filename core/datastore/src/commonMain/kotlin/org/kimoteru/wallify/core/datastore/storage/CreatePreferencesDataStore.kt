package org.kimoteru.wallify.core.datastore.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import okio.Path.Companion.toPath

/** Name of the preferences file, the same on every platform. */
internal const val PREFERENCES_FILE_NAME = "wallify.preferences_pb"

/** A corrupted file is replaced with an empty one: the root reads the settings at start and would fail with it. */
internal fun createPreferencesDataStore(path: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
    ) { path.toPath() }

/** The store of the app, in the place the platform gives for it. */
internal fun createDataStore(pathProvider: DataStorePathProvider): DataStore<Preferences> =
    createPreferencesDataStore(pathProvider.producePath())