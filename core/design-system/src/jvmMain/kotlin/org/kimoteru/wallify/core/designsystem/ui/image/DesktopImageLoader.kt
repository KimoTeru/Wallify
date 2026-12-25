package org.kimoteru.wallify.core.designsystem.ui.image

import coil3.ImageLoader
import coil3.SingletonImageLoader

/** The image loader of the desktop app: the default one with [SmoothImageDecoder]. Call it before the first image. */
fun installDesktopImageLoader() {
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .components { add(SmoothImageDecoder.Factory()) }
            .build()
    }
}