package org.kimoteru.wallify.core.presentation.ui

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable

@Composable
internal actual fun ReportToSystem(isShown: () -> Boolean) = ReportDrawnWhen(isShown)