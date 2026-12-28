package org.kimoteru.wallify.core.designsystem.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import org.robolectric.Robolectric

/** What [content] returns on a screen of the phone. */
internal fun <T : Any> composed(content: @Composable () -> T?): T? {
    var result: T? = null

    Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
        controller.setup().get().setContent { result = content() }
    }

    return result
}