package org.kimoteru.wallify.core.presentation.photo

import org.kimoteru.wallify.core.model.photo.PhotoOrientation

/** `null` means any orientation. */
fun PhotoOrientation.toggled(selected: PhotoOrientation?): PhotoOrientation? = takeIf { it != selected }