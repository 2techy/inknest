package dev.twotechy.inknest.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.library.LibraryRepository
import dev.twotechy.inknest.data.repository.preferences.UserPreferencesRepository
import dev.twotechy.inknest.data.repository.reading.ReadingOpenRepository
import dev.twotechy.inknest.model.LibraryBrowsingPreferences
import dev.twotechy.inknest.ui.shared.ReadingOpenStateHolder
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
internal class LibraryViewModel(
    private val repository: LibraryRepository,
    private val savedState: SavedStateHandle,
    openingRepository: ReadingOpenRepository,
    private val preferences: UserPreferencesRepository,
    private val queryDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val restoredKeys = savedState.keys().toSet()
    private var browsingLoaded = false
    private val changedBrowsingKeys = mutableSetOf<String>()
    private val browsingWrites = Channel<LibraryBrowsingPreferences>(Channel.CONFLATED)
    private val saveError = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val stored = preferences.libraryBrowsing.first()
            for ((key, value) in mapOf(
                "libraryBrowse" to stored.browse,
                "libraryView" to stored.layout,
                "librarySort" to stored.sort,
                "libraryAuthor" to stored.authorKey,
                "libraryAuthorName" to stored.authorName,
                "librarySeries" to stored.seriesKey,
                "librarySeriesName" to stored.seriesName,
            )) {
                if (key !in restoredKeys && key !in changedBrowsingKeys) savedState[key] = value
            }
            browsingLoaded = true
            if (changedBrowsingKeys.isNotEmpty()) {
                enqueueBrowsingWrite()
            }
        }
        viewModelScope.launch {
            for (value in browsingWrites) {
                try {
                    preferences.setLibraryBrowsing(value)
                    saveError.value = false
                } catch (_: IOException) {
                    saveError.value = true
                }
            }
        }
    }

    private fun updateBrowsing(vararg changes: Pair<String, String?>) {
        for ((key, value) in changes) {
            savedState[key] = value
            if (!browsingLoaded) changedBrowsingKeys.add(key)
        }
        // Defer the first write until untouched fields have been restored.
        if (browsingLoaded) enqueueBrowsingWrite()
    }

    private fun enqueueBrowsingWrite() {
        browsingWrites.trySend(
            LibraryBrowsingPreferences(
                browse = savedState["libraryBrowse"] ?: LibraryBrowse.Books.name,
                layout = savedState["libraryView"] ?: LibraryViewMode.Grid.name,
                sort = savedState["librarySort"] ?: LibrarySort.Recent.name,
                authorKey = savedState["libraryAuthor"],
                authorName = savedState["libraryAuthorName"],
                seriesKey = savedState["librarySeries"],
                seriesName = savedState["librarySeriesName"],
            ),
        )
    }

    val bookOpening = ReadingOpenStateHolder(openingRepository, viewModelScope)
    private var refreshJob: Job? = null
    private val options = combine(
        savedState.getStateFlow("libraryQuery", ""),
        savedState.getStateFlow("librarySearching", false),
        savedState.getStateFlow("libraryFilter", LibraryFilter.All.name),
        savedState.getStateFlow("librarySort", LibrarySort.Recent.name),
        savedState.getStateFlow("libraryView", LibraryViewMode.Grid.name),
    ) { query, searching, filter, sort, view ->
        LibraryOptions(
            if (searching) query else "",
            searching,
            LibraryFilter.entries.find { it.name == filter } ?: LibraryFilter.All,
            LibrarySort.entries.find { it.name == sort } ?: LibrarySort.Recent,
            LibraryViewMode.entries.find { it.name == view } ?: LibraryViewMode.Grid,
        )
    }
        .combine(savedState.getStateFlow<String?>("libraryFolder", null)) { options, folder ->
            options.copy(folderUri = folder)
        }
    private val browsing = combine(
        options,
        savedState.getStateFlow("libraryBrowse", LibraryBrowse.Books.name),
        savedState.getStateFlow<String?>("libraryAuthor", null),
        savedState.getStateFlow<String?>("libraryAuthorName", null),
    ) { options, browse, author, name ->
        options.copy(
            browse =
                LibraryBrowse.entries.find {
                    it.name == browse
                } ?: LibraryBrowse.Books,
            authorKey = author,
            authorName = name,
        )
    }
    private val seriesBrowsing = combine(
        browsing,
        savedState.getStateFlow<String?>("librarySeries", null),
        savedState.getStateFlow<String?>("librarySeriesName", null),
        savedState.getStateFlow("libraryHomeSearch", false),
    ) { options, series, name, homeSearch ->
        if (homeSearch) {
            options.withoutShelf().copy(browse = LibraryBrowse.Books)
        } else {
            options.copy(seriesKey = series, seriesName = name)
        }
    }
    private val catalog = repository.catalog
    val uiState = combine(catalog, seriesBrowsing) { catalog, options -> catalog to options }
        .mapLatest { (catalog, options) ->
            val selected = options.folderUri?.takeIf { uri ->
                catalog.folders.any { it.uri == uri }
            }
            val removed = selected != options.folderUri && !catalog.loading
            val scoped = options.copy(folderUri = selected)
            val effective = if (removed) {
                folder(null)
                scoped.withoutShelf()
            } else {
                scoped
            }
            withContext(queryDispatcher) {
                libraryUiState(catalog, effective)
            }
        }.combine(saveError) { state, failed -> state.copy(preferencesSaveFailed = failed) }
        .combine(preferences.readError) { state, error ->
            state.copy(preferencesReadFailed = error != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private fun LibraryOptions.withoutShelf() = copy(
        authorKey = null,
        authorName = null,
        seriesKey = null,
        seriesName = null,
    )

    fun startHomeSearch() {
        // Search across books without changing the saved shelf, even during a late read.
        savedState["libraryHomeSearch"] = true
        savedState["libraryFolder"] = null
        savedState["libraryQuery"] = ""
        filter(LibraryFilter.All)
        searching(true)
    }

    fun query(value: String) {
        // An IME can finish composing after the search field has already been closed.
        if (savedState.get<Boolean>("librarySearching") != true) return
        savedState["libraryQuery"] = value
    }
    fun searching(value: Boolean) {
        savedState["librarySearching"] = value
        if (!value) {
            savedState["libraryQuery"] = ""
            savedState["libraryHomeSearch"] = false
        }
    }
    fun filter(value: LibraryFilter) {
        savedState["libraryFilter"] = value.name
    }
    fun sort(value: LibrarySort) {
        updateBrowsing("librarySort" to value.name)
    }
    fun toggleView() {
        val next = if (savedState.get<String>("libraryView") == LibraryViewMode.List.name) {
            LibraryViewMode.Grid
        } else {
            LibraryViewMode.List
        }
        updateBrowsing("libraryView" to next.name)
    }
    fun folder(uri: String?) {
        if (savedState.get<Boolean>("libraryHomeSearch") != true) backToAuthors()
        savedState["libraryFolder"] = uri
    }
    fun browse(value: LibraryBrowse) {
        savedState["libraryHomeSearch"] = false
        updateBrowsing(
            "libraryBrowse" to value.name,
            "librarySeries" to null,
            "librarySeriesName" to null,
            "libraryAuthor" to null,
            "libraryAuthorName" to null,
        )
    }
    fun author(value: LibraryAuthor) {
        updateBrowsing("libraryAuthorName" to value.name, "libraryAuthor" to value.key)
    }
    fun series(value: LibrarySeries) {
        updateBrowsing(
            "librarySeriesName" to value.name,
            "librarySeries" to value.key,
            "librarySort" to LibrarySort.Series.name,
        )
    }
    fun backToAuthors() {
        updateBrowsing(
            "librarySeries" to null,
            "librarySeriesName" to null,
            "libraryAuthor" to null,
            "libraryAuthorName" to null,
        )
    }
    fun clearFilters() {
        folder(null)
        searching(false)
        filter(LibraryFilter.All)
    }
    fun refresh() {
        if (refreshJob?.isActive == true || uiState.value.isRefreshing) return
        refreshJob = viewModelScope.launch {
            try {
                repository.refresh()
            } catch (_: IOException) {
                // Repository sync state retains cached data and carries the error.
            }
        }
    }
}
