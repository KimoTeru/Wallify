package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable

/** Ends the system measure of the app start (`StartupBenchmark`). */
@Composable
expect fun ReportContentShown(isShown: Boolean)