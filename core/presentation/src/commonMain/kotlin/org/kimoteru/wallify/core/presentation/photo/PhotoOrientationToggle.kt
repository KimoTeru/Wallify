package org.kimoteru.wallify.core.presentation.photo

import org.kimoteru.wallify.core.model.photo.PhotoOrientation

/** The choice after a tap on this orientation chip: the chip, or `null` (any) if it was the [selected] one. */
fun PhotoOrientation.toggled(selected: PhotoOrientation?): PhotoOrientation? = takeIf { it != selected }