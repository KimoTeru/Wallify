package org.kimoteru.wallify.core.common.extensions

/** Name of the constant in lower case, the form backends and keys take. */
fun Enum<*>.lowercaseName(): String = name.lowercase()

/** [lowercaseName] with spaces for underscores, to read it as words. */
fun Enum<*>.lowercaseNameWithSpaces(): String = lowercaseName().replace(String.Underscore, String.Space)