package org.kimoteru.wallify.core.presentation.errors

import org.jetbrains.compose.resources.StringResource

/** A status not declared by the enum of a screen (`handleResponse`) gets the common handling. */
interface ApiError {
    val code: Int

    /** The snackbar text; `null` means the screen shows the failure itself. */
    val message: StringResource?
}

inline fun <reified T> Int.toApiError(): T? where T : Enum<T>, T : ApiError =
    enumValues<T>().firstOrNull { it.code == this }