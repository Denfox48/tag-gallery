package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.dao.GalleryDao
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.MediaEntity
import com.example.data.local.entity.MediaItemWithTags
import com.example.data.local.entity.TagEntity
import com.example.data.scanner.FolderScanner
import com.example.data.scanner.SampleDataGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class GalleryRepository(
    private val dao: GalleryDao,
    private val context: Context
) {

    val allFolders: Flow<List<FolderEntity>> = dao.getAllFoldersFlow()
    val enabledFolders: Flow<List<FolderEntity>> = dao.getEnabledFoldersFlow()
    val allTags: Flow<List<TagEntity>> = dao.getAllTagsFlow()
    val mediaForEnabledFolders: Flow<List<MediaItemWithTags>> = dao.getMediaForEnabledFoldersFlow()

    suspend fun initializeSampleDataIfNeeded() = withContext(Dispatchers.IO) {
        val existingFolders = dao.getAllFoldersFlow().firstOrNull()
        if (existingFolders.isNullOrEmpty()) {
            SampleDataGenerator.seedSampleDataIfEmpty(dao)
        }
    }

    suspend fun addFolderFromUri(treeUri: Uri, folderName: String): Long = withContext(Dispatchers.IO) {
        val folder = FolderEntity(
            uriString = treeUri.toString(),
            displayName = folderName,
            isEnabled = true,
            isSample = false,
            itemCount = 0
        )
        val folderId = dao.insertFolder(folder)

        // Scan the folder files
        val scannedItems = FolderScanner.scanFolderTree(context, treeUri, folderId)
        if (scannedItems.isNotEmpty()) {
            dao.insertMediaItems(scannedItems)
            dao.updateFolderItemCount(folderId)
        }
        folderId
    }

    suspend fun rescanFolder(folderId: Long) = withContext(Dispatchers.IO) {
        val folder = dao.getFolderById(folderId) ?: return@withContext
        if (folder.isSample) return@withContext

        val uri = Uri.parse(folder.uriString)
        val scannedItems = FolderScanner.scanFolderTree(context, uri, folderId)
        // Insert new / update
        if (scannedItems.isNotEmpty()) {
            dao.insertMediaItems(scannedItems)
        }
        dao.updateFolderItemCount(folderId)
    }

    suspend fun toggleFolderEnabled(folderId: Long, isEnabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setFolderEnabled(folderId, isEnabled)
    }

    suspend fun removeFolder(folderId: Long) = withContext(Dispatchers.IO) {
        dao.deleteFolderById(folderId)
    }

    suspend fun createTag(name: String, colorHex: String): Long = withContext(Dispatchers.IO) {
        dao.insertTag(TagEntity(name = name.trim(), colorHex = colorHex))
    }

    suspend fun updateTag(tag: TagEntity) = withContext(Dispatchers.IO) {
        dao.updateTag(tag)
    }

    suspend fun deleteTag(tagId: Long) = withContext(Dispatchers.IO) {
        dao.deleteTagById(tagId)
    }

    suspend fun setTagsForMedia(mediaId: Long, tagIds: List<Long>) = withContext(Dispatchers.IO) {
        dao.setTagsForMedia(mediaId, tagIds)
    }

    suspend fun addTagToMultipleMedia(mediaIds: List<Long>, tagId: Long) = withContext(Dispatchers.IO) {
        dao.addTagToMultipleMedia(mediaIds, tagId)
    }

    suspend fun removeTagFromMultipleMedia(mediaIds: List<Long>, tagId: Long) = withContext(Dispatchers.IO) {
        dao.removeTagFromMultipleMedia(mediaIds, tagId)
    }

    suspend fun deleteMediaItem(mediaId: Long, folderId: Long) = withContext(Dispatchers.IO) {
        dao.deleteMediaById(mediaId)
        dao.updateFolderItemCount(folderId)
    }

    suspend fun addDemoFolders() = withContext(Dispatchers.IO) {
        SampleDataGenerator.seedSampleDataIfEmpty(dao)
    }
}
