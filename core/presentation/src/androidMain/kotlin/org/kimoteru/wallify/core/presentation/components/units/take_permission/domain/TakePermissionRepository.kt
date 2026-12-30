package org.kimoteru.wallify.core.presentation.components.units.take_permission.domain

/** What the app does once a permission is granted. */
interface TakePermissionRepository {
    /** Turns push notifications on, if the app can send them. */
    suspend fun tryEnablePushNotify()
}