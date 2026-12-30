package org.kimoteru.wallify.core.network.api

import org.kimoteru.wallify.core.common.extensions.Slash
import org.kimoteru.wallify.core.common.extensions.Space
import org.kimoteru.wallify.core.common.extensions.Star

/**
 * Request statistics group paths by these templates. A new path in an API class needs its template here, otherwise it
 * is counted as its first segment followed by a star.
 */
internal object EndpointTemplates {
    private val templates: List<List<String>> = listOf(
        "photos",
        "photos/random",
        "photos/{id}",
        "photos/{id}/download",
        "collections",
        "collections/{id}",
        "collections/{id}/photos",
        "collections/{id}/related",
        "collections/{id}/add",
        "collections/{id}/remove",
        "search/photos",
        "search/collections",
        "search/users",
        "topics",
        "topics/{id_or_slug}",
        "topics/{id_or_slug}/photos",
        "me",
        "users/{username}",
        "users/{username}/photos",
        "users/{username}/collections",
        "users/{username}/statistics",
        "oauth/token"
    ).map { template -> template.split(String.Slash) }

    /** A fixed segment wins over a placeholder, so `photos/random` is not taken for `photos/{id}`. */
    fun of(method: String, encodedPath: String): String {
        val segments = encodedPath.split(String.Slash).filter { it.isNotEmpty() }
        val template = templates
            .filter { template -> template.matches(segments) }
            .maxByOrNull { template -> template.count { segment -> !segment.isPlaceholder() } }
            ?: segments.unknownTemplate()
        return method + String.Space + String.Slash + template.joinToString(String.Slash)
    }

    private fun List<String>.matches(segments: List<String>): Boolean =
        size == segments.size && zip(segments).all { (template, segment) ->
            template.isPlaceholder() || template == segment
        }

    private fun String.isPlaceholder(): Boolean = startsWith(PLACEHOLDER_START)

    /** Ids of a path without a template must not split the statistics. */
    private fun List<String>.unknownTemplate(): List<String> = when {
        isEmpty() -> emptyList()
        size == 1 -> this
        else -> listOf(first(), String.Star)
    }

    private const val PLACEHOLDER_START = "{"
}