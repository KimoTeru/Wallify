package org.kimoteru.wallify.core.presentation.errors

import org.jetbrains.compose.resources.StringResource

/** Empty on purpose: a general status here would take the failure away from the common handling. */
enum class DefaultApiError(
    override val code: Int,
    override val message: StringResource? = null
) : ApiError