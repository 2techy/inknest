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
    private var browsingChanged = false
    private var rememberBrowsing = true
    private val browsingWrites = Channel<LibraryBrowsingPreferences>(Channel.CONFLATED)
    private val saveError = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val stored = preferences.libraryBrowsing.first()
            if (!browsingChanged) {
                for ((key, value) in mapOf(
                    "libraryBrowse" to stored.browse,
                    "libraryView" to stored.layout,
                    "librarySort" to stored.sort,
                    "libraryAuthor" to stored.authorKey,
                    "libraryAuthorName" to stored.authorName,
                    "librarySeries" to stored.seriesKey,
                    "librarySeriesName" to stored.seriesName,
                )) {
                    if (key !in restoredKeys) savedState[key] = value
                }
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

    private fun persistBrowsing() {
        browsingChanged = true
        if (!rememberBrowsing) return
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
    ) { options, series, name -> options.copy(seriesKey = series, seriesName = name) }
    private val catalog = repository.catalog
    val uiState = combine(catalog, seriesBrowsing) { catalog, options -> catalog to options }
        .mapLatest { (catalog, options) ->
            val selected = options.folderUri?.takeIf { uri ->
                catalog.folders.any { it.uri == uri }
            }
            val removed = selected != options.folderUri && !catalog.loading
            if (removed) {
                folder(null)
            }
            val effective = options.copy(
                folderUri = selected,
                authorKey = if (removed) null else options.authorKey,
                authorName = if (removed) null else options.authorName,
                seriesKey = if (removed) null else options.seriesKey,
                seriesName = if (removed) null else options.seriesName,
            )
            withContext(queryDispatcher) {
                libraryUiState(catalog, effective)
            }
        }.combine(saveError) { state, failed -> state.copy(preferencesSaveFailed = failed) }
        .combine(preferences.readError) { state, error ->
            state.copy(preferencesReadFailed = error != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun startHomeSearch() {
        rememberBrowsing = false
        try {
            clearFilters()
            browse(LibraryBrowse.Books)
            searching(true)
        } finally {
            rememberBrowsing = true
        }
    }

    fun query(value: String) {
        // An IME can finish composing after the search field has already been closed.
        if (savedState.get<Boolean>("librarySearching") != true) return
        savedState["libraryQuery"] = value
    }
    fun searching(value: Boolean) {
        savedState["librarySearching"] = value
        if (!value) savedState["libraryQuery"] = ""
    }
    fun filter(value: LibraryFilter) {
        savedState["libraryFilter"] = value.name
    }
    fun sort(value: LibrarySort) {
        savedState["librarySort"] = value.name
        persistBrowsing()
    }
    fun toggleView() {
        savedState["libraryView"] =
            if (savedState.get<String>("libraryView") == LibraryViewMode.List.name) {
                LibraryViewMode.Grid.name
            } else {
                LibraryViewMode.List.name
            }
        persistBrowsing()
    }
    fun folder(uri: String?) {
        backToAuthors()
        savedState["libraryFolder"] = uri
    }
    fun browse(value: LibraryBrowse) {
        backToAuthors()
        savedState["libraryBrowse"] = value.name
        persistBrowsing()
    }
    fun author(value: LibraryAuthor) {
        savedState["libraryAuthorName"] = value.name
        savedState["libraryAuthor"] = value.key
        persistBrowsing()
    }
    fun series(value: LibrarySeries) {
        savedState["librarySeriesName"] = value.name
        savedState["librarySeries"] = value.key
        sort(LibrarySort.Series)
    }
    fun backToAuthors() {
        savedState["librarySeries"] = null
        savedState["librarySeriesName"] = null
        savedState["libraryAuthor"] = null
        savedState["libraryAuthorName"] = null
        persistBrowsing()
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
