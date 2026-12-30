package org.kimoteru.wallify.core.network.model.response

private const val REFERRAL_QUERY = "utm_source=Wallify&utm_medium=referral"

/** The backend asks for referral parameters on links to its photo and profile pages. */
internal fun String.withReferral(): String {
    val separator = if (contains('?')) '&' else '?'
    return "$this$separator$REFERRAL_QUERY"
}