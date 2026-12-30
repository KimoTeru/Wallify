package org.kimoteru.wallify.feature.splash.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name

/** The letter in the middle and the name under it, on the background of the screens after it. */
@Composable
internal fun SplashPicture(
    modifier: Modifier = Modifier,
    progress: () -> Float,
    nameModifier: Modifier = Modifier,
    isEmpty: Boolean = false
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isEmpty) {
            Spacer(modifier = Modifier.weight(1f))

            SplashMark(progress = progress)

            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = appPadding.largeSpecial)
                    .applyIfNotNull { nameModifier },
                text = stringResource(Res.string.app_name),
                style = appTypography.h3.semiBold,
                color = appColor.text.title
            )
        }
    }
}