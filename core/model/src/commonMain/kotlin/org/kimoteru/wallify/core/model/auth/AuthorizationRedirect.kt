package org.kimoteru.wallify.core.model.auth

sealed interface AuthorizationRedirect {

    data class Granted(val code: String) : AuthorizationRedirect

    /** [reason] is the backend's own description. */
    data class Denied(val reason: String) : AuthorizationRedirect
}