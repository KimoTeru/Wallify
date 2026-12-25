package org.kimoteru.wallify.core.presentation.ui

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable

@Composable
actual fun ReportContentShown(isShown: () -> Boolean) = ReportDrawnWhen(isShown)