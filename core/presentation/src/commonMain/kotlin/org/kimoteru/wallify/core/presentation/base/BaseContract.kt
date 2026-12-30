package org.kimoteru.wallify.core.presentation.base

/** What the contract of every screen is made of. */
interface BaseContract {
    /** What the Ui of a screen draws. */
    interface UiState

    /** State that every screen has. */
    data class BaseUiState(
        val isLoading: Boolean = false
    )

    /** What the user did on a screen. */
    interface UiEvent {
        /** "Back" was asked for. */
        data object NavigateBack : UiEvent
    }

    /** A one-time command of the logic for the Ui. */
    interface ComponentEvent
}

/** A screen the logic asks to open. */
interface BaseNavigationEvent