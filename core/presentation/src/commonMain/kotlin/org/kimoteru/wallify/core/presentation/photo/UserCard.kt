package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_collection_photos

/** A user in a list, ready to draw. */
@Immutable
data class UserCardUi(
    val username: String,
    val avatar: AvatarUi,
    /** The line under the name: `@jane • Oslo`. */
    val subtitle: String,
    val totalPhotos: Int
)

/** The card of the user for a list. */
fun User.toCardUi(): UserCardUi = UserCardUi(
    username = username,
    avatar = toAvatarUi(imageUrl = profileImage?.medium),
    subtitle = profileSubtitle(),
    totalPhotos = totalPhotos
)

/** Row of a user in search results: the avatar, the name with the line under it and the number of photos. */
@Composable
fun UserCard(
    modifier: Modifier = Modifier,
    card: UserCardUi,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        paddingValues = PaddingValues(appPadding.medium),
        onClick = onClick
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                avatar = card.avatar,
                size = appSize.avatar.large
            )

            UserCardText(
                modifier = Modifier.weight(1f),
                card = card
            )
        }
    }
}

/** The name of the user with the line under it and the number of photos, each on one line. */
@Composable
private fun UserCardText(
    modifier: Modifier = Modifier,
    card: UserCardUi
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Column(modifier = modifier) {
        Text(
            text = card.avatar.name,
            style = appTypography.h6.semiBold,
            color = appColor.text.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = card.subtitle,
            style = appTypography.h7.medium,
            color = appColor.text.subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = stringResource(Res.string.profile_collection_photos, card.totalPhotos),
            style = appTypography.h7.medium,
            color = appColor.text.subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}