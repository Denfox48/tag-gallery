package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MediaItemWithTags
import com.example.ui.components.FolderManagementDialog
import com.example.ui.components.FolderSelectorBar
import com.example.ui.components.MediaGridItem
import com.example.ui.components.MediaTagDialog
import com.example.ui.components.TagManagementDialog
import com.example.ui.components.TagSearchHeader
import com.example.ui.viewer.MediaViewerScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showFolderManagerDialog by remember { mutableStateOf(false) }
    var showTagManagerDialog by remember { mutableStateOf(false) }
    var quickTagItem by remember { mutableStateOf<MediaItemWithTags?>(null) }
    var showBulkTagDialog by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = uri.path ?: "Новая папка"
            val folderName = path.substringAfterLast(":").substringAfterLast("/").ifBlank { "Папка устройства" }
            viewModel.addFolderFromTree(uri, folderName)
        }
    }

    // If viewer is active, show fullscreen viewer
    if (uiState.activeViewerItem != null) {
        val activeItem = uiState.activeViewerItem!!
        val currentIndex = uiState.displayedItems.indexOfFirst { it.media.id == activeItem.media.id }.coerceAtLeast(0)

        MediaViewerScreen(
            item = activeItem,
            allTags = uiState.allTags,
            currentIndex = currentIndex,
            totalItems = uiState.displayedItems.size,
            onBack = { viewModel.closeViewer() },
            onNavigateNext = { viewModel.navigateViewer(1) },
            onNavigatePrev = { viewModel.navigateViewer(-1) },
            onToggleTag = { tagId ->
                viewModel.toggleTagForMedia(activeItem.media.id, tagId, activeItem.tags)
            },
            onCreateTag = { name, color ->
                viewModel.createTag(name, color)
            },
            onDeleteMedia = {
                viewModel.deleteMediaItem(activeItem.media.id, activeItem.media.folderId)
                viewModel.closeViewer()
            }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (uiState.isSelectionMode) {
                // Selection action bar
                TopAppBar(
                    title = {
                        Text(
                            text = "Выбрано: ${uiState.selectedMediaIds.size}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Отмена")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.selectAllDisplayed() },
                            modifier = Modifier.testTag("select_all_button")
                        ) {
                            Icon(imageVector = Icons.Default.SelectAll, contentDescription = "Выбрать все")
                        }

                        IconButton(
                            onClick = { showBulkTagDialog = true },
                            modifier = Modifier.testTag("bulk_tag_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = "Назначить теги",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = { viewModel.deleteSelectedMedia() },
                            modifier = Modifier.testTag("bulk_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            } else {
                // Standard app header
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Tag Gallery",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Только выбранные папки • Поиск +ТЭГ/-ТЭГ",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showFolderManagerDialog = true },
                            modifier = Modifier.testTag("header_folder_manager_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Папки",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        floatingActionButton = {
            if (!uiState.isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = { folderPickerLauncher.launch(null) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Добавить папку"
                        )
                    },
                    text = { Text("Добавить папку") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_folder")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Folder Selector Chips Row ("Все папки", Folder A, Folder B...)
            FolderSelectorBar(
                enabledFolders = uiState.enabledFolders,
                selectedFolderId = uiState.filterState.selectedFolderId,
                onSelectFolder = { folderId -> viewModel.selectFolderFilter(folderId) },
                onOpenFolderManager = { showFolderManagerDialog = true }
            )

            // Tag Search & 3-State Tag Filter Header (+TAG / -TAG)
            TagSearchHeader(
                allTags = uiState.allTags,
                filterState = uiState.filterState,
                resultCount = uiState.displayedItems.size,
                totalCount = uiState.totalCountInEnabledFolders,
                onQueryChange = { query -> viewModel.setSearchQuery(query) },
                onCycleTagFilter = { tagId -> viewModel.cycleTagFilter(tagId) },
                onClearFilters = { viewModel.clearAllFilters() },
                onOpenTagManager = { showTagManagerDialog = true }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Main Content Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.enabledFolders.isEmpty() -> {
                        // Empty state: No folders selected
                        EmptyFoldersView(
                            onAddFolder = { folderPickerLauncher.launch(null) },
                            onAddDemoFolders = { viewModel.addDemoFolders() }
                        )
                    }

                    uiState.displayedItems.isEmpty() -> {
                        // Empty state: Folders are active, but filters match nothing
                        EmptyFilterResultsView(
                            onClearFilters = { viewModel.clearAllFilters() }
                        )
                    }

                    else -> {
                        // Media Grid
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 140.dp),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = 80.dp // padding for FAB
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("media_grid")
                        ) {
                            items(uiState.displayedItems, key = { it.media.id }) { item ->
                                val isSelected = uiState.selectedMediaIds.contains(item.media.id)

                                MediaGridItem(
                                    item = item,
                                    isSelected = isSelected,
                                    isSelectionMode = uiState.isSelectionMode,
                                    onClick = {
                                        if (uiState.isSelectionMode) {
                                            viewModel.toggleMediaSelection(item.media.id)
                                        } else {
                                            viewModel.openViewer(item)
                                        }
                                    },
                                    onLongClick = {
                                        viewModel.toggleMediaSelection(item.media.id)
                                    },
                                    onQuickTagClick = {
                                        quickTagItem = item
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Folder Management
    if (showFolderManagerDialog) {
        FolderManagementDialog(
            allFolders = uiState.allFolders,
            onToggleFolderEnabled = { folderId, isEnabled ->
                viewModel.toggleFolderEnabled(folderId, isEnabled)
            },
            onRemoveFolder = { folderId ->
                viewModel.removeFolder(folderId)
            },
            onAddDeviceFolder = { uri, name ->
                viewModel.addFolderFromTree(uri, name)
            },
            onAddDemoFolders = {
                viewModel.addDemoFolders()
            },
            onDismiss = { showFolderManagerDialog = false }
        )
    }

    // Dialog: Tag Management
    if (showTagManagerDialog) {
        TagManagementDialog(
            allTags = uiState.allTags,
            onCreateTag = { name, color ->
                viewModel.createTag(name, color)
            },
            onDeleteTag = { tagId ->
                viewModel.deleteTag(tagId)
            },
            onDismiss = { showTagManagerDialog = false }
        )
    }

    // Dialog: Quick Tag for a single media item
    if (quickTagItem != null) {
        val item = quickTagItem!!
        val currentTagIds = item.tags.map { it.id }.toSet()

        MediaTagDialog(
            title = "Теги файла",
            allTags = uiState.allTags,
            assignedTagIds = currentTagIds,
            onToggleTag = { tagId ->
                viewModel.toggleTagForMedia(item.media.id, tagId, item.tags)
                // Refresh quickTagItem reference
                val updated = uiState.displayedItems.find { it.media.id == item.media.id }
                quickTagItem = updated
            },
            onCreateTag = { name, color ->
                viewModel.createTag(name, color)
            },
            onDismiss = { quickTagItem = null }
        )
    }

    // Dialog: Bulk Tagging for multiple selected items
    if (showBulkTagDialog) {
        MediaTagDialog(
            title = "Назначить теги (${uiState.selectedMediaIds.size} файлов)",
            allTags = uiState.allTags,
            assignedTagIds = emptySet(),
            onToggleTag = { tagId ->
                viewModel.addTagToSelected(tagId)
            },
            onCreateTag = { name, color ->
                viewModel.createTag(name, color)
            },
            onDismiss = { showBulkTagDialog = false }
        )
    }
}

@Composable
private fun EmptyFoldersView(
    onAddFolder: () -> Unit,
    onAddDemoFolders: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Нет выбранных папок",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Галерея настроена отображать файлы исключительно из выбранных вами папок, а не всю галерею целиком.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onAddFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Выбрать папку на устройстве")
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onAddDemoFolders,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Загрузить демонстрационные папки")
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterResultsView(
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Файлы не найдены",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Ни один медиафайл не соответствует выбранной комбинации тегов (+Включить / -Исключить).",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Сбросить фильтры тегов")
            }
        }
    }
}
