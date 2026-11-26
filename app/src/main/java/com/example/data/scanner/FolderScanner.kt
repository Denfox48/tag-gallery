package com.example.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.example.data.local.entity.MediaEntity

object FolderScanner {

    fun scanFolderTree(context: Context, treeUri: Uri, folderId: Long): List<MediaEntity> {
        val resolver: ContentResolver = context.contentResolver
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val items = mutableListOf<MediaEntity>()

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
        )

        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modifiedIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                while (cursor.moveToNext()) {
                    val childDocId = cursor.getString(idIndex)
                    val mimeType = cursor.getString(mimeIndex) ?: ""
                    val name = cursor.getString(nameIndex) ?: "file"
                    val modified = if (modifiedIndex >= 0) cursor.getLong(modifiedIndex) else System.currentTimeMillis()
                    val size = if (sizeIndex >= 0) cursor.getLong(sizeIndex) else 0L

                    if (mimeType.startsWith("image/") || mimeType.startsWith("video/")) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                        items.add(
                            MediaEntity(
                                folderId = folderId,
                                uriString = fileUri.toString(),
                                displayName = name,
                                mimeType = mimeType,
                                dateModified = if (modified > 0) modified else System.currentTimeMillis(),
                                size = size,
                                isSample = false
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("FolderScanner", "Failed to scan tree uri: $treeUri", e)
        }

        return items
    }
}
