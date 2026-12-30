package org.kimoteru.wallify.core.designsystem.ui.locale

import androidx.compose.runtime.Composable
import java.util.Locale

/** Makes the language of the app the default one of the Java process. */
@Composable
internal actual fun ApplyAppLocale(languageTag: String) {
    Locale.setDefault(Locale.forLanguageTag(languageTag))
}