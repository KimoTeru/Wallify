package org.kimoteru.wallify.core.presentation.extensions

import androidx.compose.material3.SnackbarDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration

/** How long the logic keeps a snackbar of this duration on screen. */
fun NotifierDuration.toMillis(): Long =
    when (this) {
        NotifierDuration.Indefinite -> Long.MAX_VALUE
        NotifierDuration.Long -> 10_000L
        NotifierDuration.Short -> 4_000L
    }

/** Only for the Ui: the logic does not know Material. */
fun NotifierDuration.toSnackbarDuration(): SnackbarDuration =
    when (this) {
        NotifierDuration.Indefinite -> SnackbarDuration.Indefinite
        NotifierDuration.Long -> SnackbarDuration.Long
        NotifierDuration.Short -> SnackbarDuration.Short
    }