package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable

/**
 * Tells the system that the app has something to show once [isShown] is `true`: the splash of Android waits for it.
 * [isShown] reads states and is asked again when they change.
 */
@Composable
expect fun ReportContentShown(isShown: () -> Boolean)