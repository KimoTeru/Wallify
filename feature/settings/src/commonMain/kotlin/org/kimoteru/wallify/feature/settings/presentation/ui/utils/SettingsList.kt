package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.extensions.times2
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberCanUseExpandedLayout
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsWideWindow
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

/** Width of the sections, one or two columns of them; the title of the screen takes the same. */
@Composable
internal fun rememberSettingsMaxWidth(): Dp {
    val appSize = AppTheme.size

    return if (rememberIsWideWindow()) appSize.panel.contentMaxWidth.times2 else appSize.panel.contentMaxWidth
}

/**
 * The sections one under another, or in two columns when the window has room for both. In one column only the sections
 * on screen are composed: all of them at once hold the first frame of the tab for a quarter of a second on a phone.
 */
@Composable
internal fun SettingsList(
    modifier: Modifier = Modifier,
    uiState: UiState,
    state: LazyListState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    val isWideWindow = rememberIsWideWindow()
    val maxWidth = rememberSettingsMaxWidth()
    val appSections = appSections(uiState = uiState, obtainEvent = obtainEvent)
    val photoSections = photoSections(uiState = uiState, obtainEvent = obtainEvent)

    LazyColumn(
        modifier = modifier.fadeOnChange(isWideWindow),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(appPadding.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isWideWindow) {
            item(key = COLUMNS_KEY) {
                Row(
                    modifier = Modifier.widthIn(max = maxWidth),
                    horizontalArrangement = Arrangement.spacedBy(appPadding.medium)
                ) {
                    SectionColumn(modifier = Modifier.weight(1f), sections = appSections, state = state)

                    SectionColumn(modifier = Modifier.weight(1f), sections = photoSections, state = state)
                }
            }
        } else {
            itemsIndexed(items = appSections + photoSections, key = { _, section -> section.key }) { index, section ->
                Entering(modifier = Modifier.widthIn(max = maxWidth), order = index, state = state) {
                    section.content()
                }
            }
        }
    }
}

/** One of the two columns of a wide window. */
@Composable
private fun SectionColumn(
    modifier: Modifier = Modifier,
    sections: List<Section>,
    state: LazyListState
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        sections.forEachIndexed { index, section ->
            key(section.key) { Entering(order = index, state = state) { section.content() } }
        }
    }
}

/** The key of the single list item that holds both columns. */
private const val COLUMNS_KEY = "columns"

/** A card of the settings as the list takes it. */
private class Section(
    /** Tells the card apart from the others when the set of them changes. */
    val key: String,
    /** Draws the card. */
    val content: @Composable () -> Unit
)

/** The account and the look of the app. */
@Composable
private fun appSections(uiState: UiState, obtainEvent: (UiEvent) -> Unit): List<Section> {
    // A computer has no motor.
    val hasHaptics = LocalHaptics.current.isAvailable
    // Phones never reach the Expanded layout, so there is nothing to choose between there.
    val canChooseLayout = rememberCanUseExpandedLayout()

    return buildList {
        // In the list from the start: an item that comes later over the first one would be out of sight above it.
        add(
            Section("account") {
                uiState.account?.let { account -> AccountSection(account = account, obtainEvent = obtainEvent) }
            }
        )
        add(Section("appearance") { AppearanceSection(uiState = uiState, obtainEvent = obtainEvent) })
        add(Section("graphics") { GraphicsSection(uiState = uiState, obtainEvent = obtainEvent) })
        add(Section("animation") { AnimationSection(uiState = uiState, obtainEvent = obtainEvent) })
        if (hasHaptics) add(Section("haptics") { HapticSection(uiState = uiState, obtainEvent = obtainEvent) })
        if (uiState.glassMode != null) {
            add(Section("glass") { GlassSection(uiState = uiState, obtainEvent = obtainEvent) })
        }
        add(Section("language") { LanguageSection(uiState = uiState, obtainEvent = obtainEvent) })
        if (canChooseLayout) {
            add(Section("layout") { ScreenLayoutSection(uiState = uiState, obtainEvent = obtainEvent) })
        }
    }
}

/** The photos, the requests they cost and their source. */
@Composable
private fun photoSections(uiState: UiState, obtainEvent: (UiEvent) -> Unit): List<Section> {
    // Only a computer has them.
    val commands = LocalAppCommands.current

    return buildList {
        add(Section("photos") { PhotoLayoutSection(uiState = uiState, obtainEvent = obtainEvent) })
        add(Section("quality") { ImageQualitySection(uiState = uiState, obtainEvent = obtainEvent) })
        add(Section("downloads") { DownloadsSection(obtainEvent = obtainEvent) })
        add(Section("requests") { RequestsSection(uiState = uiState, obtainEvent = obtainEvent) })
        commands?.let { appCommands -> add(Section("shortcuts") { ShortcutsSection(commands = appCommands) }) }
        add(Section("about") { AboutSection() })
    }
}

/** The sections come one after another when the screen opens; one that is scrolled to does not wait for its turn. */
@Composable
private fun Entering(
    modifier: Modifier = Modifier,
    order: Int,
    state: LazyListState,
    content: @Composable () -> Unit
) {
    val enteringOrder = remember { Snapshot.withoutReadObservation { if (state.canScrollBackward) 0 else order } }

    Box(modifier = modifier.enteringBlock(order = enteringOrder)) { content() }
}