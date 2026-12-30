package org.kimoteru.wallify.core.presentation.components.units.take_permission.data

import org.kimoteru.wallify.core.presentation.components.units.take_permission.domain.TakePermissionRepository
import org.koin.core.annotation.Singleton

/** Empty: the app has no push service. */
@Singleton
class TakePermissionRepositoryImpl : TakePermissionRepository {
    override suspend fun tryEnablePushNotify() = Unit
}