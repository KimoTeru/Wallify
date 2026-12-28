package org.kimoteru.wallify.core.presentation.errors

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.error_photo_forbidden
import org.kimoteru.wallify.core.resources.generated.resources.error_profile_invalid

/**
 * Failures of saving an own photo: 400 — the request was not accepted, 422 — fields were not accepted, 403 — the
 * session lacks the right to change photos (a sign-in made before the app asked for it).
 */
enum class PhotoApiError(
    override val code: Int,
    override val message: StringResource? = null
) : ApiError {
    BAD_REQUEST(400, Res.string.error_profile_invalid),
    FORBIDDEN(403, Res.string.error_photo_forbidden),
    INVALID_FIELDS(422, Res.string.error_profile_invalid)
}