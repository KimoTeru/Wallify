package org.kimoteru.wallify.core.network.model.request.collection

/** `null` fields are not sent. */
data class CollectionRequest(
    val title: String? = null,
    val description: String? = null,
    val isPrivate: Boolean? = null
)