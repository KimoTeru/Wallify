package org.kimoteru.wallify.feature.topics.presentation.ui.utils

import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.model.topic.Topic

/** The description of the topic [slug]; it comes with the list of topics, so it costs no request of its own. */
internal fun LazyPagingItems<Topic>.descriptionOf(slug: String?): String? = (0 until itemCount)
    .firstNotNullOfOrNull { index -> peek(index)?.takeIf { topic -> topic.slug == slug } }
    ?.description