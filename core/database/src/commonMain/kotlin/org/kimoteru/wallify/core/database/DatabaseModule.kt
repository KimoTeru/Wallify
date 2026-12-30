package org.kimoteru.wallify.core.database

import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.database.builder.DatabaseBuilder
import org.kimoteru.wallify.core.database.builder.build
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.ListDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.dao.StatsDao
import org.kimoteru.wallify.core.database.dao.TopicDao
import org.kimoteru.wallify.core.database.dao.UserDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/** Gives the app its one database and the DAOs of its tables. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.core.database")
class DatabaseModule {
    /** The one database of the app, opened on the first use. */
    @Singleton
    fun appDatabase(builder: DatabaseBuilder, appDispatchers: AppDispatchers): AppDatabase =
        builder.build(appDispatchers)

    /** Photos. */
    @Singleton
    fun photoDao(database: AppDatabase): PhotoDao = database.photoDao()

    /** Users. */
    @Singleton
    fun userDao(database: AppDatabase): UserDao = database.userDao()

    /** Collections. */
    @Singleton
    fun collectionDao(database: AppDatabase): CollectionDao = database.collectionDao()

    /** Topics. */
    @Singleton
    fun topicDao(database: AppDatabase): TopicDao = database.topicDao()

    /** Statistics. */
    @Singleton
    fun statsDao(database: AppDatabase): StatsDao = database.statsDao()

    /** Order and age of the lists. */
    @Singleton
    fun listDao(database: AppDatabase): ListDao = database.listDao()
}