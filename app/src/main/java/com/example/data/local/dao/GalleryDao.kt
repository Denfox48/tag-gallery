package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.MediaEntity
import com.example.data.local.entity.MediaItemWithTags
import com.example.data.local.entity.MediaTagCrossRef
import com.example.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GalleryDao {

    // --- Folders ---
    @Query("SELECT * FROM folders ORDER BY isSample ASC, displayName ASC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE isEnabled = 1 ORDER BY displayName ASC")
    fun getEnabledFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    @Query("UPDATE folders SET isEnabled = :isEnabled WHERE id = :folderId")
    suspend fun setFolderEnabled(folderId: Long, isEnabled: Boolean)

    @Query("UPDATE folders SET itemCount = (SELECT COUNT(*) FROM media_items WHERE folderId = :folderId) WHERE id = :folderId")
    suspend fun updateFolderItemCount(folderId: Long)

    // --- Tags ---
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTagsFlow(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :tagId LIMIT 1")
    suspend fun getTagById(tagId: Long): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTagById(tagId: Long)

    // --- Media Items ---
    @Transaction
    @Query("SELECT * FROM media_items WHERE folderId IN (SELECT id FROM folders WHERE isEnabled = 1) ORDER BY dateModified DESC")
    fun getMediaForEnabledFoldersFlow(): Flow<List<MediaItemWithTags>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE folderId = :folderId ORDER BY dateModified DESC")
    fun getMediaForFolderFlow(folderId: Long): Flow<List<MediaItemWithTags>>

    @Transaction
    @Query("SELECT * FROM media_items ORDER BY dateModified DESC")
    fun getAllMediaFlow(): Flow<List<MediaItemWithTags>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaItemWithTagsById(id: Long): MediaItemWithTags?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(media: MediaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItems(items: List<MediaEntity>): List<Long>

    @Query("DELETE FROM media_items WHERE id = :mediaId")
    suspend fun deleteMediaById(mediaId: Long)

    @Query("DELETE FROM media_items WHERE folderId = :folderId")
    suspend fun deleteMediaByFolderId(folderId: Long)

    // --- Media Tag Associations ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMediaTag(crossRef: MediaTagCrossRef)

    @Query("DELETE FROM media_tag_cross_ref WHERE mediaId = :mediaId AND tagId = :tagId")
    suspend fun deleteMediaTag(mediaId: Long, tagId: Long)

    @Query("DELETE FROM media_tag_cross_ref WHERE mediaId = :mediaId")
    suspend fun clearTagsForMedia(mediaId: Long)

    @Transaction
    suspend fun setTagsForMedia(mediaId: Long, tagIds: List<Long>) {
        clearTagsForMedia(mediaId)
        tagIds.forEach { tagId ->
            insertMediaTag(MediaTagCrossRef(mediaId, tagId))
        }
    }

    @Transaction
    suspend fun addTagToMultipleMedia(mediaIds: List<Long>, tagId: Long) {
        mediaIds.forEach { mediaId ->
            insertMediaTag(MediaTagCrossRef(mediaId, tagId))
        }
    }

    @Transaction
    suspend fun removeTagFromMultipleMedia(mediaIds: List<Long>, tagId: Long) {
        mediaIds.forEach { mediaId ->
            deleteMediaTag(mediaId, tagId)
        }
    }
}
