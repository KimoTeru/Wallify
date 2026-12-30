package org.kimoteru.wallify.core.common.extensions

fun String.fileNameFromUrl(defaultName: String = "file"): String {
    val clean = lastPathSegment()
    val lastDot = clean.lastIndexOf('.')
    val name = if (lastDot > 0) clean.take(lastDot) else clean
    return name.ifBlank { defaultName }
}

fun String.formatFromUrl(): String {
    val ext = lastPathSegment().substringAfterLast('.', missingDelimiterValue = String.Empty).trim().trimStart('.')
    return ext.lowercase().ifBlank { "bin" }
}

private fun String.lastPathSegment(): String {
    val withoutQuery = substringBefore('#').substringBefore('?')
    val path = if ("://" in withoutQuery) {
        withoutQuery.substringAfter("://").substringAfter('/', missingDelimiterValue = String.Empty)
    } else {
        withoutQuery
    }
    return path.trimEnd('/').substringAfterLast('/').percentDecode().trim()
}

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

/** Malformed sequences are kept as they are. */
fun String.percentDecode(): String = if ('%' in this) decodeEscapes() else this

/** Rebuilds the text byte by byte: one letter may take several `%XX` in a row. */
private fun String.decodeEscapes(): String {
    val bytes = ArrayList<Byte>(length)
    var index = 0
    while (index < length) {
        val escaped = escapedByteAt(index)
        if (escaped != null) {
            bytes.add(escaped)
            index += 3
        } else {
            this[index].toString().encodeToByteArray().forEach(bytes::add)
            index++
        }
    }
    return bytes.toByteArray().decodeToString()
}

private fun String.escapedByteAt(index: Int): Byte? {
    val hasRoom = this[index] == '%' && index + 2 <= lastIndex
    val digits = if (hasRoom) substring(index + 1, index + 3) else null
    return digits?.takeIf { it.all { digit -> digit.isHexDigit() } }?.toInt(16)?.toByte()
}