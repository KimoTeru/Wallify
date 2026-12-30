package org.kimoteru.wallify.core.presentation.base

/** The component of a screen that sends no results back, which is the usual one. */
typealias BaseDefaultComponent<Logic, UiState, UiEvent, NavigationEvent> =
    BaseDefaultComponentCore<Logic, UiState, UiEvent, NavigationEvent, Nothing>

/** The component of a screen that holds a stack of screens and only navigates. */
typealias BaseNavigationDefaultComponent<Child, Config, Logic, NavigateEvent> =
    BaseNavigationDefaultComponentCore<Child, Config, Logic, Nothing, Nothing, NavigateEvent, Nothing>

/** The logic of a screen that sends no results back. */
typealias BaseLogic<UiState, UiEvent, NavigateEvent> =
    BaseLogicCore<UiState, UiEvent, NavigateEvent, Nothing>

/** The logic of a navigation screen, without a state of its own. */
typealias BaseNavigationLogic<NavigateEvent> =
    BaseNavigationLogicCore<Nothing, Nothing, NavigateEvent, Nothing>

/** What the Ui of a usual screen sees of its component. */
typealias BaseComponent<UiState, UiEvent> = BaseComponentCore<UiState, UiEvent, Nothing>

/** What the Ui of a navigation screen sees of its component: the stack of children. */
typealias BaseNavigationComponent<Child> = BaseNavigationComponentCore<Nothing, Nothing, Child, Nothing>