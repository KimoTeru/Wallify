package org.kimoteru.wallify.core.presentation.ui

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable

/** Tells Android that the first screen is drawn, which ends the measure of the start. */
@Composable
internal actual fun ReportToSystem(isShown: () -> Boolean) = ReportDrawnWhen(isShown)