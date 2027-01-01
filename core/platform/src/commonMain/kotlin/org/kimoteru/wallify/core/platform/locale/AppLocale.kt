package org.kimoteru.wallify.core.platform.locale

/** `getString` outside of Compose reads the strings in the default locale and takes no language of its own. */
expect fun setAppLocale(languageTag: String)