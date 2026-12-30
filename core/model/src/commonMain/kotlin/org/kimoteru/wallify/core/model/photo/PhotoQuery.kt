package org.kimoteru.wallify.core.model.photo

/** Shape of a photo, to ask only for the ones that fit a screen. */
enum class PhotoOrientation { Landscape, Portrait, Squarish }

/** `High` additionally removes content that may be unsuitable for younger audiences. */
enum class ContentFilter { Low, High }

/** Main color of the photos a search can be narrowed to. */
enum class PhotoColor { BlackAndWhite, Black, White, Yellow, Orange, Red, Purple, Magenta, Green, Teal, Blue }

/** Order of photos of a collection or a topic. */
enum class PhotosOrder { Latest, Oldest, Popular }

/** Order of photos on a profile; unlike [PhotosOrder] it can go by views and downloads. */
enum class UserPhotosOrder { Latest, Oldest, Popular, Views, Downloads }

/** Order of search results: by the match or by the date. */
enum class SearchOrder { Relevant, Latest }

/**
 * Filters of a random photo. Every field is optional and they narrow the pool together,
 * except that [query] cannot be combined with [collectionIds] or [topics].
 * [topics] hold topic ids or slugs.
 */
data class RandomPhotoQuery(
    val collectionIds: List<String> = emptyList(),
    val topics: List<String> = emptyList(),
    val username: String? = null,
    val query: String? = null,
    val orientation: PhotoOrientation? = null,
    val contentFilter: ContentFilter? = null
)

/** What the user searches photos for and the filters of the search; a `null` filter narrows nothing. */
data class SearchPhotosQuery(
    val query: String,
    val order: SearchOrder? = null,
    val collectionIds: List<String> = emptyList(),
    val contentFilter: ContentFilter? = null,
    val color: PhotoColor? = null,
    val orientation: PhotoOrientation? = null
)