package org.kimoteru.wallify.core.presentation.extensions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.collectLatest
import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent

/** Takes the one-time events of the flow while the screen is composed, always with the latest [onEach]. */
@Composable
fun <T> StateEventFlowWithContent<T>.collectAsEffect(onEach: (T) -> Unit) {
    val currentOnEach by rememberUpdatedState(onEach)

    LaunchedEffect(this) {
        collectLatest { value ->
            currentOnEach(value)
        }
    }
}