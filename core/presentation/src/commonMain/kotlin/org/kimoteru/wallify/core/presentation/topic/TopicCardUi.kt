package org.kimoteru.wallify.core.presentation.topic

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.photo.forQuality

@Immutable
data class TopicCardUi(
    val slug: String,
    val title: String,
    val coverUrl: String?
)

fun Topic.toCardUi(quality: ImageQuality): TopicCardUi = TopicCardUi(
    slug = slug,
    title = title,
    coverUrl = coverPhoto?.urls?.forQuality(quality)
)