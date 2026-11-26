package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.MediaItemWithTags
import com.example.data.local.entity.TagEntity
import com.example.data.repository.GalleryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TagFilterMode {
    NEUTRAL,
    INCLUDED, // +TAG
    EXCLUDED  // -TAG
}

data class FilterUiState(
    val includedTagIds: Set<Long> = emptySet(),
    val excludedTagIds: Set<Long> = emptySet(),
    val searchQuery: String = "",
    val selectedFolderId: Long? = null // null = all enabled folders
)

data class GalleryUiState(
    val allFolders: List<FolderEntity> = emptyList(),
    val enabledFolders: List<FolderEntity> = emptyList(),
    val allTags: List<TagEntity> = emptyList(),
    val displayedItems: List<MediaItemWithTags> = emptyList(),
    val totalCountInEnabledFolders: Int = 0,
    val filterState: FilterUiState = FilterUiState(),
    val selectedMediaIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,
    val activeViewerItem: MediaItemWithTags? = null,
    val isLoading: Boolean = false
)

private data class RepoData(
    val allFolders: List<FolderEntity>,
    val enabledFolders: List<FolderEntity>,
    val allTags: List<TagEntity>,
    val allMedia: List<MediaItemWithTags>
)

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GalleryRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = GalleryRepository(db.galleryDao(), application)
        viewModelScope.launch {
            repository.initializeSampleDataIfNeeded()
        }
    }

    private val _filterState = MutableStateFlow(FilterUiState())
    private val _selectedMediaIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _activeViewerId = MutableStateFlow<Long?>(null)
    private val _isLoading = MutableStateFlow(false)

    private val repoDataFlow = combine(
        repository.allFolders,
        repository.enabledFolders,
        repository.allTags,
        repository.mediaForEnabledFolders
    ) { allFolders, enabledFolders, allTags, allMedia ->
        RepoData(allFolders, enabledFolders, allTags, allMedia)
    }

    val uiState: StateFlow<GalleryUiState> = combine(
        repoDataFlow,
        _filterState,
        _selectedMediaIds,
        _activeViewerId,
        _isLoading
    ) { repoData, filter, selectedIds, activeViewerId, loading ->

        // 1. Filter by specific folder tab if selected
        val folderFiltered = if (filter.selectedFolderId != null) {
            repoData.allMedia.filter { it.media.folderId == filter.selectedFolderId }
        } else {
            repoData.allMedia
        }

        // 2. Parse text query for +TAG and -TAG tokens as well
        val query = filter.searchQuery.trim()
        val textIncludedTagIds = mutableSetOf<Long>()
        val textExcludedTagIds = mutableSetOf<Long>()
        val plainTextTokens = mutableListOf<String>()

        if (query.isNotEmpty()) {
            val tokens = query.split(Regex("\\s+"))
            for (token in tokens) {
                if (token.startsWith("+") && token.length > 1) {
                    val tagName = token.substring(1).lowercase()
                    repoData.allTags.find { it.name.lowercase().contains(tagName) }?.let {
                        textIncludedTagIds.add(it.id)
                    }
                } else if (token.startsWith("-") && token.length > 1) {
                    val tagName = token.substring(1).lowercase()
                    repoData.allTags.find { it.name.lowercase().contains(tagName) }?.let {
                        textExcludedTagIds.add(it.id)
                    }
                } else {
                    plainTextTokens.add(token.lowercase())
                }
            }
        }

        val effectiveIncludedTagIds = filter.includedTagIds + textIncludedTagIds
        val effectiveExcludedTagIds = filter.excludedTagIds + textExcludedTagIds

        // 3. Filter media items by tags (+TAG / -TAG) and search text
        val filtered = folderFiltered.filter { item ->
            val itemTagIds = item.tags.map { it.id }.toSet()

            // MUST include ALL included tags
            if (effectiveIncludedTagIds.isNotEmpty()) {
                if (!itemTagIds.containsAll(effectiveIncludedTagIds)) {
                    return@filter false
                }
            }

            // MUST NOT include ANY excluded tags
            if (effectiveExcludedTagIds.isNotEmpty()) {
                if (itemTagIds.any { effectiveExcludedTagIds.contains(it) }) {
                    return@filter false
                }
            }

            // Plain text matches file name or tag names
            if (plainTextTokens.isNotEmpty()) {
                val matchesAll = plainTextTokens.all { term ->
                    item.media.displayName.lowercase().contains(term) ||
                    item.tags.any { it.name.lowercase().contains(term) }
                }
                if (!matchesAll) {
                    return@filter false
                }
            }

            true
        }

        val activeItem = if (activeViewerId != null) {
            repoData.allMedia.find { it.media.id == activeViewerId }
        } else {
            null
        }

        GalleryUiState(
            allFolders = repoData.allFolders,
            enabledFolders = repoData.enabledFolders,
            allTags = repoData.allTags,
            displayedItems = filtered,
            totalCountInEnabledFolders = repoData.allMedia.size,
            filterState = filter,
            selectedMediaIds = selectedIds,
            isSelectionMode = selectedIds.isNotEmpty(),
            activeViewerItem = activeItem,
            isLoading = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GalleryUiState(isLoading = true)
    )

    // --- Filter Controls ---

    fun cycleTagFilter(tagId: Long) {
        val current = _filterState.value
        val isIncluded = current.includedTagIds.contains(tagId)
        val isExcluded = current.excludedTagIds.contains(tagId)

        when {
            // Neutral -> Included (+TAG)
            !isIncluded && !isExcluded -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds + tagId,
                    excludedTagIds = current.excludedTagIds - tagId
                )
            }
            // Included (+TAG) -> Excluded (-TAG)
            isIncluded -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds - tagId,
                    excludedTagIds = current.excludedTagIds + tagId
                )
            }
            // Excluded (-TAG) -> Neutral
            else -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds - tagId,
                    excludedTagIds = current.excludedTagIds - tagId
                )
            }
        }
    }

    fun setTagFilterExplicitly(tagId: Long, mode: TagFilterMode) {
        val current = _filterState.value
        when (mode) {
            TagFilterMode.NEUTRAL -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds - tagId,
                    excludedTagIds = current.excludedTagIds - tagId
                )
            }
            TagFilterMode.INCLUDED -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds + tagId,
                    excludedTagIds = current.excludedTagIds - tagId
                )
            }
            TagFilterMode.EXCLUDED -> {
                _filterState.value = current.copy(
                    includedTagIds = current.includedTagIds - tagId,
                    excludedTagIds = current.excludedTagIds + tagId
                )
            }
        }
    }

    fun setSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun selectFolderFilter(folderId: Long?) {
        _filterState.value = _filterState.value.copy(selectedFolderId = folderId)
    }

    fun clearAllFilters() {
        _filterState.value = FilterUiState(selectedFolderId = _filterState.value.selectedFolderId)
    }

    // --- Folder Management ---

    fun addFolderFromTree(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.addFolderFromUri(uri, displayName)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleFolderEnabled(folderId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleFolderEnabled(folderId, isEnabled)
            if (_filterState.value.selectedFolderId == folderId && !isEnabled) {
                _filterState.value = _filterState.value.copy(selectedFolderId = null)
            }
        }
    }

    fun removeFolder(folderId: Long) {
        viewModelScope.launch {
            repository.removeFolder(folderId)
            if (_filterState.value.selectedFolderId == folderId) {
                _filterState.value = _filterState.value.copy(selectedFolderId = null)
            }
        }
    }

    fun addDemoFolders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.addDemoFolders()
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Tag Assignment & Management ---

    fun createTag(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createTag(name, colorHex)
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            repository.deleteTag(tagId)
            _filterState.value = _filterState.value.copy(
                includedTagIds = _filterState.value.includedTagIds - tagId,
                excludedTagIds = _filterState.value.excludedTagIds - tagId
            )
        }
    }

    fun setTagsForMedia(mediaId: Long, tagIds: List<Long>) {
        viewModelScope.launch {
            repository.setTagsForMedia(mediaId, tagIds)
        }
    }

    fun toggleTagForMedia(mediaId: Long, tagId: Long, currentTags: List<TagEntity>) {
        val currentTagIds = currentTags.map { it.id }
        val newTagIds = if (currentTagIds.contains(tagId)) {
            currentTagIds - tagId
        } else {
            currentTagIds + tagId
        }
        setTagsForMedia(mediaId, newTagIds)
    }

    fun addTagToSelected(tagId: Long) {
        val ids = _selectedMediaIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.addTagToMultipleMedia(ids, tagId)
        }
    }

    fun removeTagFromSelected(tagId: Long) {
        val ids = _selectedMediaIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.removeTagFromMultipleMedia(ids, tagId)
        }
    }

    fun deleteSelectedMedia() {
        val ids = _selectedMediaIds.value
        val items = uiState.value.displayedItems.filter { ids.contains(it.media.id) }
        viewModelScope.launch {
            items.forEach { item ->
                repository.deleteMediaItem(item.media.id, item.media.folderId)
            }
            clearSelection()
        }
    }

    fun deleteMediaItem(mediaId: Long, folderId: Long) {
        viewModelScope.launch {
            repository.deleteMediaItem(mediaId, folderId)
        }
    }

    // --- Selection Mode ---

    fun toggleMediaSelection(mediaId: Long) {
        val current = _selectedMediaIds.value
        if (current.contains(mediaId)) {
            _selectedMediaIds.value = current - mediaId
        } else {
            _selectedMediaIds.value = current + mediaId
        }
    }

    fun selectAllDisplayed() {
        val allIds = uiState.value.displayedItems.map { it.media.id }.toSet()
        _selectedMediaIds.value = allIds
    }

    fun clearSelection() {
        _selectedMediaIds.value = emptySet()
    }

    // --- Fullscreen Media Viewer ---

    fun openViewer(item: MediaItemWithTags) {
        _activeViewerId.value = item.media.id
    }

    fun closeViewer() {
        _activeViewerId.value = null
    }

    fun navigateViewer(step: Int) {
        val items = uiState.value.displayedItems
        if (items.isEmpty()) return
        val currentId = _activeViewerId.value ?: return
        val currentIndex = items.indexOfFirst { it.media.id == currentId }
        if (currentIndex != -1) {
            val nextIndex = (currentIndex + step + items.size) % items.size
            _activeViewerId.value = items[nextIndex].media.id
        }
    }
}
