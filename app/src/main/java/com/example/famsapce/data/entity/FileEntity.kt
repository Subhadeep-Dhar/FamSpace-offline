package com.example.famsapce.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "files",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["folderId"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FileEntity(
    @PrimaryKey(autoGenerate = true)
    val fileId: Int = 0,
    val folderId: Int,
    val fileName: String,
    val filePath: String,
    val mimeType: String?,
    val fileSize: Long,
    val createdAt: Long = System.currentTimeMillis()
)
