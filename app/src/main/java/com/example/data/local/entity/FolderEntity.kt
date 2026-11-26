package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uriString: String,
    val displayName: String,
    val isEnabled: Boolean = true,
    val isSample: Boolean = false,
    val itemCount: Int = 0,
    val lastScanned: Long = System.currentTimeMillis()
)
