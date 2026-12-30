package org.kimoteru.wallify.core.common.response

enum class ResponseErrorType {
    /** No HTTP status ([ResponseError.DEBUG_ERROR_CODE]): no connection, timeout or an unreadable answer. */
    Network,

    BadRequest,

    Unauthorized,

    Forbidden,

    RateLimited,

    NotFound,

    Server,

    Unknown;

    companion object {
        private const val BAD_REQUEST_CODE = 400

        private const val FORBIDDEN_CODE = 403

        private const val NOT_FOUND_CODE = 404

        private const val TOO_MANY_REQUESTS_CODE = 429

        private const val SERVER_ERROR_CODE = 500

        fun of(
            code: Int,
            isRateLimited: Boolean = false
        ): ResponseErrorType = when {
            code == ResponseError.DEBUG_ERROR_CODE -> Network
            isRateLimited || code == TOO_MANY_REQUESTS_CODE -> RateLimited
            code == BAD_REQUEST_CODE -> BadRequest
            code == ResponseError.UNAUTHORIZED_CODE -> Unauthorized
            code == FORBIDDEN_CODE -> Forbidden
            code == NOT_FOUND_CODE -> NotFound
            code >= SERVER_ERROR_CODE -> Server
            else -> Unknown
        }
    }
}