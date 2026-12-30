package org.kimoteru.wallify.core.common.extensions

/** No text: the default of a value that may stay unfilled and the separator of a join without gaps. */
val String.Companion.Empty: String
    get() = ""

/** Question mark, such as before the query of an address. */
val String.Companion.Question: String
    get() = "?"

/** Full stop, such as before the extension of a file name. */
val String.Companion.Dot: String
    get() = "."

/** Separator of words. */
val String.Companion.Space: String
    get() = " "

/** Separator of several messages in one line. */
val String.Companion.SemicolonSpace: String
    get() = "; "

/** Separator of values in a request parameter, where a space is not allowed. */
val String.Companion.Comma: String
    get() = ","

/** Separator of items in a list the user reads. */
val String.Companion.CommaSpace: String
    get() = ", "

/** Separator of words in identifiers and file names. */
val String.Companion.Underscore: String
    get() = "_"

/** Line break. */
val String.Companion.NewLine: String
    get() = "\n"

/** The letter between the width and the height of a picture. */
val String.Companion.X: String
    get() = "x"

/** Separator of the parts of an address or a path. */
val String.Companion.Slash: String
    get() = "/"

/** Hyphen, such as between the parts of a name. */
val String.Companion.Dash: String
    get() = "-"

/** Dollar sign, which cannot be written as is in a Kotlin literal everywhere. */
val String.Companion.Dollar: String
    get() = "$"

/** Sign after a share of a hundred. */
val String.Companion.Percent: String
    get() = "%"

/** Separator of unrelated facts in one line of text. */
val String.Companion.Bullet: String
    get() = "•"

/** Asterisk: a wildcard, or a mark at a figure. */
val String.Companion.Star: String
    get() = "*"

/** Opening parenthesis. */
val String.Companion.StartComma: String
    get() = "("

/** Closing parenthesis. */
val String.Companion.EndComma: String
    get() = ")"

/** A space at which a line does not break, to keep a number with its unit. */
val String.Companion.Nbsp: String
    get() = "\u00A0"

/** Stands for a value that could not be found out. */
val String.Companion.Unknown: String
    get() = "unknown"

/** Sign before the digits of a color or before a tag. */
val String.Companion.Hash: String
    get() = "#"

/** Sign before the name of a user. */
val String.Companion.At: String
    get() = "@"

/** The text with a capital first letter. */
fun String.titleCaseFirstChar() = replaceFirstChar(Char::titlecase)

/** `null` instead of a text that [converter] rejects. */
fun String.toNullIf(converter: (String) -> Boolean): String? {
    return if (converter(this)) null else this
}

/** `null` instead of an empty or blank text, to fall back with `?:`. */
fun String.nullIfBlank(): String? = ifBlank { null }

/** As many letters as an avatar circle holds. */
private const val MAX_INITIALS = 2

/** Base of the digits of a color written as text. */
private const val HEX_RADIX = 16

/** Length of `RRGGBB`. */
private const val HEX_RGB_LENGTH = 6

/** The alpha bits of a color that is not transparent. */
private const val OPAQUE_ALPHA = 0xFF000000

/** Up to two first letters of the words of a name, upper case: "Jane van Doe" -> "JV". Empty for a blank name. */
fun String.initials(): String =
    split(String.Space)
        .mapNotNull { word -> word.firstOrNull()?.uppercaseChar() }
        .take(MAX_INITIALS)
        .joinToString(String.Empty)

/** `#RRGGBB` (the `#` is optional) to an opaque ARGB value (`0xFFRRGGBB`), or `null` for anything else. */
fun String.toArgbOrNull(): Long? =
    removePrefix(String.Hash)
        .takeIf { it.length == HEX_RGB_LENGTH }
        ?.toLongOrNull(HEX_RADIX)
        ?.let { rgb -> OPAQUE_ALPHA or rgb }