package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.plus_jakarta_sans_bold
import org.kimoteru.wallify.core.resources.generated.resources.plus_jakarta_sans_medium
import org.kimoteru.wallify.core.resources.generated.resources.plus_jakarta_sans_regular
import org.kimoteru.wallify.core.resources.generated.resources.plus_jakarta_sans_semibold

/** The weights of `TextStyles`, one font file for each. */
private val AppFontWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** Plus Jakarta Sans in the four weights the typography uses. Loads from `core:resources`. */
@Composable
fun rememberAppFontFamily(): FontFamily {
    val regular = Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal)
    val medium = Font(Res.font.plus_jakarta_sans_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold)

    val family = remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
    LoadEveryWeight(family)

    return family
}

/**
 * A weight is read from its file when the first text asks for it, in the middle of a frame: 3 ms on a fast phone. The
 * first screen does not use all of them, so the rest are read right after it, one per frame, and not when another
 * screen opens.
 */
@Composable
private fun LoadEveryWeight(family: FontFamily) {
    val resolver = LocalFontFamilyResolver.current

    LaunchedEffect(resolver, family) {
        AppFontWeights.forEach { weight ->
            withFrameNanos { }
            resolver.resolve(fontFamily = family, fontWeight = weight)
        }
    }
}