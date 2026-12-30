package org.kimoteru.wallify.feature.collections.presentation.ui

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.model.collection.PhotoCollection

/** Text of the form of a collection, the same for a new one and for a change; part of the contracts of both screens. */
@Immutable
data class CollectionForm(
    /** The name of the collection as typed. */
    val title: String = String.Empty,
    /** The optional text about the collection. */
    val description: String = String.Empty,
    /** Whether only the author sees the collection. */
    val isPrivate: Boolean = false
) {

    /** The backend refuses a collection without a title. */
    val isValid: Boolean
        get() = title.isNotBlank()

    /** The form with one field changed by the user. */
    fun with(change: Change): CollectionForm = when (change) {
        is Change.Title -> copy(title = change.value)
        is Change.Description -> copy(description = change.value)
        is Change.Privacy -> copy(isPrivate = change.isPrivate)
    }

    /** What the user has changed in the form. */
    sealed interface Change {
        /** A new text of the title. */
        data class Title(val value: String) : Change

        /** A new text of the description. */
        data class Description(val value: String) : Change

        /** The switch of the visibility. */
        data class Privacy(val isPrivate: Boolean) : Change
    }

    /** Makes the form of an existing collection. */
    companion object {
        /** The form filled with what [collection] has now, for its change. */
        fun of(collection: PhotoCollection): CollectionForm = CollectionForm(
            title = collection.title,
            description = collection.description.orEmpty(),
            isPrivate = collection.isPrivate
        )
    }
}