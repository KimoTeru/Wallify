package org.kimoteru.wallify.core.network.api

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.parameter
import io.ktor.http.Parameters
import org.kimoteru.wallify.core.common.extensions.Comma
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.topic.TopicsOrder

/** Query parameter names and fixed values of the backend API. */
internal object QueryParam {
    /** Number of the page, from 1. */
    const val PAGE = "page"

    /** How many items a page holds. */
    const val PER_PAGE = "per_page"

    /** Order of a list. */
    const val ORDER_BY = "order_by"

    /** Shape of the photos. */
    const val ORIENTATION = "orientation"

    /** How strictly unsuitable content is removed. */
    const val CONTENT_FILTER = "content_filter"

    /** Main color of the searched photos. */
    const val COLOR = "color"

    /** Ids of the collections to take photos from. */
    const val COLLECTIONS = "collections"

    /** Topics to take photos from. */
    const val TOPICS = "topics"

    /** Ids of the wanted items. */
    const val IDS = "ids"

    /** Author of the wanted photos. */
    const val USERNAME = "username"

    /** Words of a search. */
    const val QUERY = "query"

    /** Language of the words of a search. */
    const val LANG = "lang"

    /** How many random photos are asked. */
    const val COUNT = "count"

    /** Asks for the statistics of every photo of the list. */
    const val STATS = "stats"

    /** Step of the statistics. */
    const val RESOLUTION = "resolution"

    /** Number of steps of the statistics. */
    const val QUANTITY = "quantity"

    /** The photo to add to a collection or to remove from it. */
    const val PHOTO_ID = "photo_id"

    /** The only statistics frequency the backend supports. */
    const val RESOLUTION_DAYS = "days"

    /** Language of a search the backend uses when `lang` is absent; sending it would only need the beta access. */
    const val DEFAULT_LANGUAGE = "en"
}

/** Asks for one page of a list. */
internal fun HttpRequestBuilder.pagination(page: Int, perPage: Int) {
    parameter(QueryParam.PAGE, page)
    parameter(QueryParam.PER_PAGE, perPage)
}

/** Asks for the statistics of the last [quantity] days; `null` leaves the range of the backend. */
internal fun HttpRequestBuilder.statisticsRange(quantity: Int?) {
    parameter(QueryParam.RESOLUTION, QueryParam.RESOLUTION_DAYS)
    parameter(QueryParam.QUANTITY, quantity)
}

/** Form body from [fields]; fields with a `null` value are left out. */
internal fun formContent(vararg fields: Pair<String, Any?>): FormDataContent = FormDataContent(
    Parameters.build {
        fields.forEach { (name, value) -> value?.let { append(name, it.toString()) } }
    }
)

/*
 * Query values of the backend. For every enum below the API value is the constant name in lower case.
 * Keep the enum names in sync with the backend when adding a value.
 */

/** Value of the orientation parameter. */
internal fun PhotoOrientation.toQuery(): String = name.lowercase()

/** Value of the content filter parameter. */
internal fun ContentFilter.toQuery(): String = name.lowercase()

/** Value of the order parameter for photos of a collection or a topic. */
internal fun PhotosOrder.toQuery(): String = name.lowercase()

/** Value of the order parameter for photos of a user. */
internal fun UserPhotosOrder.toQuery(): String = name.lowercase()

/** Value of the order parameter of a search. */
internal fun SearchOrder.toQuery(): String = name.lowercase()

/** Value of the order parameter of the topics. */
internal fun TopicsOrder.toQuery(): String = name.lowercase()

/** Value of the color parameter; black and white is the one value written apart. */
internal fun PhotoColor.toQuery(): String = when (this) {
    PhotoColor.BlackAndWhite -> "black_and_white"
    else -> name.lowercase()
}

/** Comma-separated list for a query parameter; an empty list means "no filter". */
internal fun <T> List<T>.toQueryList(): String? =
    takeIf { it.isNotEmpty() }?.joinToString(String.Comma)