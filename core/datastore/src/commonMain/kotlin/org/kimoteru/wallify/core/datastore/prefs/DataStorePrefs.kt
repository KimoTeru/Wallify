package org.kimoteru.wallify.core.datastore.prefs

import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow

/** Single values kept on the device by a key, behind an interface so that data sources can take a fake. */
interface DataStorePrefs {
    /** The value of [key] now and after every change, [defValue] while nothing is saved. */
    fun <T> getFlow(key: Preferences.Key<T>, defValue: T): Flow<T>

    /** Like [getFlow], `null` while nothing is saved. */
    fun <T> getNullableFlow(key: Preferences.Key<T>): Flow<T?>

    /** The value of [key] once, [defValue] when nothing is saved. */
    suspend fun <T> get(key: Preferences.Key<T>, defValue: T): T

    /** The value of [key] once, `null` when nothing is saved. */
    suspend fun <T> getNullable(key: Preferences.Key<T>): T?

    /** Writes [value] under [key]. */
    suspend fun <T> save(key: Preferences.Key<T>, value: T)

    /** Forgets the value of [key]. */
    suspend fun <T> remove(key: Preferences.Key<T>)
}