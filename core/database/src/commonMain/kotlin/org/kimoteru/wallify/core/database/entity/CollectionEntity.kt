package org.kimoteru.wallify.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.user.User

/** A saved collection with its cover and owner. */
@Entity(tableName = "collection")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val totalPhotos: Int,
    val isPrivate: Boolean,
    val coverPhoto: Photo?,
    val user: User?
)

/** The row that saves this collection. */
fun PhotoCollection.toEntity(): CollectionEntity = CollectionEntity(
    id = id,
    title = title,
    description = description,
    totalPhotos = totalPhotos,
    isPrivate = isPrivate,
    coverPhoto = coverPhoto,
    user = user
)

/** The saved collection as the layers above read it. */
fun CollectionEntity.toDomain(): PhotoCollection = PhotoCollection(
    id = id,
    title = title,
    description = description,
    totalPhotos = totalPhotos,
    isPrivate = isPrivate,
    coverPhoto = coverPhoto,
    user = user
)