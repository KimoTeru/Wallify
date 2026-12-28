package org.kimoteru.wallify.feature.collections.presentation.ui

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.model.collection.PhotoCollection

/** Text of the form of a collection, the same for a new one and for a change; part of the contracts of both screens. */
@Immutable
data class CollectionForm(
    val title: String = String.Empty,
    val description: String = String.Empty,
    val isPrivate: Boolean = false
) {

    /** The backend refuses a collection without a title. */
    val isValid: Boolean
        get() = title.isNotBlank()

    fun with(change: Change): CollectionForm = when (change) {
        is Change.Title -> copy(title = change.value)
        is Change.Description -> copy(description = change.value)
        is Change.Privacy -> copy(isPrivate = change.isPrivate)
    }

    /** What the user has changed in the form. */
    sealed interface Change {
        data class Title(val value: String) : Change
        data class Description(val value: String) : Change
        data class Privacy(val isPrivate: Boolean) : Change
    }

    companion object {
        fun of(collection: PhotoCollection): CollectionForm = CollectionForm(
            title = collection.title,
            description = collection.description.orEmpty(),
            isPrivate = collection.isPrivate
        )
    }
}