package org.kimoteru.wallify.core.platform.locale

import java.util.Locale

actual fun setAppLocale(languageTag: String) = Locale.setDefault(Locale.forLanguageTag(languageTag))