package dev.twotechy.inknest.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.HeaderIconButton
import dev.twotechy.inknest.ui.components.ScreenHeader
import dev.twotechy.inknest.ui.components.SearchField

@Composable
internal fun AppsTopBar(state: AppsUiState, actions: AppsActions) {
    if (state.isSearchActive) {
        val searchFocus = remember { FocusRequester() }
        LaunchedEffect(searchFocus) { searchFocus.requestFocus() }
        SearchField(
            state.searchQuery,
            stringResource(R.string.search_apps_hint),
            searchFocus,
            actions.onSearchQueryChanged,
            onClose = { actions.onSearchActiveChanged(false) },
            showClearAction = true,
        )
    } else {
        ScreenHeader(stringResource(R.string.apps_title)) {
            HeaderIconButton(R.drawable.ic_search, stringResource(R.string.search_apps)) {
                actions.onSearchActiveChanged(true)
            }
            AppsOptionsMenu(state, actions)
        }
    }
}
