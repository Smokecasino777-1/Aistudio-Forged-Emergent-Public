package com.example.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.Creation
import com.example.data.local.SearchHistoryEntity
import com.example.data.repository.CreationRepository
import com.example.data.repository.CreationWithMedia
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State-driven sorting options for organizing digital assets in the Library View
 * by Date Modified, Name, or File Size.
 */
enum class LibrarySortOption(val displayName: String, val shortBadge: String) {
    DATE_MODIFIED_DESC("Date Modified (Newest First)", "Newest"),
    DATE_MODIFIED_ASC("Date Modified (Oldest First)", "Oldest"),
    NAME_ASC("Name (A → Z)", "Name A–Z"),
    NAME_DESC("Name (Z → A)", "Name Z–A"),
    FILE_SIZE_DESC("File Size (Largest First)", "Size ↓"),
    FILE_SIZE_ASC("File Size (Smallest First)", "Size ↑");

    /**
     * Deterministically sorts a list of [Creation] items according to this [LibrarySortOption].
     */
    fun sortCreations(
        items: List<Creation>,
        fileSizeResolver: (Creation) -> Long = ::defaultEstimateFileSizeBytes
    ): List<Creation> {
        return when (this) {
            DATE_MODIFIED_DESC -> items.sortedByDescending { it.timestamp }
            DATE_MODIFIED_ASC -> items.sortedBy { it.timestamp }
            NAME_ASC -> items.sortedBy { it.title.lowercase() }
            NAME_DESC -> items.sortedByDescending { it.title.lowercase() }
            FILE_SIZE_DESC -> items.sortedByDescending { fileSizeResolver(it) }
            FILE_SIZE_ASC -> items.sortedBy { fileSizeResolver(it) }
        }
    }

    companion object {
        fun defaultEstimateFileSizeBytes(creation: Creation): Long {
            if (creation.localFilePath.isNotBlank()) {
                val diskFile = runCatching { File(creation.localFilePath) }.getOrNull()
                if (diskFile != null && diskFile.exists() && diskFile.length() > 0L) {
                    return diskFile.length()
                }
            }
            return when (creation.type) {
                "VIDEO" -> 14_800_000L
                "MODEL_3D" -> 4_200_000L
                "MUSIC" -> 6_500_000L
                "AVATAR" -> 2_900_000L
                else -> 2_400_000L
            } + (creation.id % 1000L) * 1024L
        }
    }
}

data class MediaGalleryUiState(
    val creationsWithMedia: List<CreationWithMedia> = emptyList(),
    val searchQuery: String = "",
    val activeFilterType: String = "ALL",
    val activeFolderFilter: String = "ALL",
    val activeSortOption: LibrarySortOption = LibrarySortOption.DATE_MODIFIED_DESC,
    val isMultiSelectMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val isExporting: Boolean = false,
    val exportStatusMessage: String? = null
)

/**
 * ViewModel for managing the Media Gallery library, local Room recent-project cache,
 * Room-backed search history suggestions, state-driven asset sorting, multi-select
 * batch operations (batch delete & batch folder move), starter templates, and MediaStore exports.
 */
class MediaGalleryViewModel(
    private val repository: CreationRepository,
    context: Context
) : ViewModel() {

    private val appContext = context.applicationContext

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilterType = MutableStateFlow("ALL")
    val activeFilterType: StateFlow<String> = _activeFilterType.asStateFlow()

    private val _activeFolderFilter = MutableStateFlow("ALL")
    val activeFolderFilter: StateFlow<String> = _activeFolderFilter.asStateFlow()

    private val _activeSortOption = MutableStateFlow(LibrarySortOption.DATE_MODIFIED_DESC)
    val activeSortOption: StateFlow<LibrarySortOption> = _activeSortOption.asStateFlow()

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportStatusMessage = MutableStateFlow<String?>(null)
    val exportStatusMessage: StateFlow<String?> = _exportStatusMessage.asStateFlow()

    /**
     * Local Room Database Cache of recent projects (top 20) — populates the UI immediately
     * while background synchronization with Firebase runs asynchronously.
     */
    val recentProjectsCache: StateFlow<List<CreationWithMedia>> = repository
        .getRecentProjectsCacheFlow(appContext, limit = 20)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    /**
     * Room-backed search history suggestions reactive to the current search query input.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val searchSuggestions: StateFlow<List<SearchHistoryEntity>> = _searchQuery
        .flatMapLatest { query ->
            repository.getSearchSuggestionsFlow(query, limit = 6)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val creationsWithMedia: StateFlow<List<CreationWithMedia>> = _activeFilterType
        .flatMapLatest { filter ->
            if (filter == "ALL") {
                repository.getCreationsWithMediaFlow(appContext)
            } else {
                repository.getCreationsByTypeWithMedia(appContext, filter)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        viewModelScope.launch {
            repository.recordSearchQuery(trimmed)
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch {
            repository.deleteSearchHistoryQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearAllSearchHistory()
        }
    }

    fun onFilterSelected(type: String) {
        _activeFilterType.value = type
    }

    fun onFolderFilterSelected(folderName: String) {
        _activeFolderFilter.value = folderName
    }

    fun onSortOptionSelected(sortOption: LibrarySortOption) {
        _activeSortOption.value = sortOption
    }

    fun toggleMultiSelectMode() {
        val next = !_isMultiSelectMode.value
        _isMultiSelectMode.value = next
        if (!next) {
            _selectedIds.value = emptySet()
        }
    }

    fun enableMultiSelectWithItem(id: Long) {
        _isMultiSelectMode.value = true
        _selectedIds.update { it + id }
    }

    fun toggleItemSelection(id: Long) {
        _selectedIds.update { current ->
            if (current.contains(id)) current - id else current + id
        }
    }

    fun selectAllItems(ids: List<Long>) {
        _isMultiSelectMode.value = true
        _selectedIds.value = ids.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
        _isMultiSelectMode.value = false
    }

    /**
     * Batch-deletes all currently selected creations from device storage and the local Room cache.
     */
    fun batchDeleteSelected(
        allCreations: List<Creation>,
        onComplete: (Int) -> Unit = {}
    ) {
        val targetIds = _selectedIds.value
        if (targetIds.isEmpty()) return
        val itemsToDelete = allCreations.filter { targetIds.contains(it.id) }
        viewModelScope.launch {
            val count = repository.batchDeleteCreations(appContext, itemsToDelete)
            _selectedIds.value = emptySet()
            _isMultiSelectMode.value = false
            onComplete(count)
        }
    }

    /**
     * Batch-moves all currently selected creations to the specified folder in a single action.
     */
    fun batchMoveSelectedToFolder(
        targetFolder: String,
        onComplete: (Int) -> Unit = {}
    ) {
        val targetIds = _selectedIds.value.toList()
        if (targetIds.isEmpty()) return
        viewModelScope.launch {
            repository.batchMoveToFolder(targetIds, targetFolder)
            val count = targetIds.size
            _selectedIds.value = emptySet()
            _isMultiSelectMode.value = false
            onComplete(count)
        }
    }

    /**
     * Instantiates a pre-built CAD or Video starter project skeleton into the local Room cache.
     */
    fun createFromStarterTemplate(
        template: StarterProjectTemplate,
        onComplete: (Creation) -> Unit = {}
    ) {
        viewModelScope.launch {
            val created = repository.instantiateStarterTemplate(appContext, template)
            onComplete(created)
        }
    }

    fun exportCreationToGallery(context: Context, creation: Creation) {
        if (_isExporting.value) return
        _isExporting.value = true
        viewModelScope.launch {
            val result = repository.exportCreationToMediaStore(context, creation)
            _isExporting.value = false
            result.fold(
                onSuccess = { savedPath ->
                    _exportStatusMessage.value = "Saved to Gallery: $savedPath"
                },
                onFailure = { err ->
                    _exportStatusMessage.value = "Export failed: ${err.localizedMessage ?: "Unknown error"}"
                }
            )
        }
    }

    fun deleteCreation(creation: Creation) {
        viewModelScope.launch {
            repository.deleteCreation(creation)
        }
    }

    fun clearExportMessage() {
        _exportStatusMessage.value = null
    }

    class Factory(
        private val repository: CreationRepository,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MediaGalleryViewModel(repository, context) as T
        }
    }
}
