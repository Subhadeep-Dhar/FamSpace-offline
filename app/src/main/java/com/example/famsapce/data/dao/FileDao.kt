package com.example.famsapce.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.famsapce.data.entity.FileEntity

@Dao
interface FileDao {

    @Insert
    suspend fun insertFile(file: FileEntity)

    @Update
    suspend fun updateFile(file: FileEntity)

    @Delete
    suspend fun deleteFile(file: FileEntity)

    @Query("SELECT * FROM files WHERE folderId = :folderId ORDER BY createdAt ASC")
    suspend fun getFilesByFolder(folderId: Int): List<FileEntity>

    @Query("SELECT * FROM files WHERE folderId = :folderId AND fileName LIKE '%' || :query || '%' ORDER BY createdAt ASC")
    suspend fun searchFiles(folderId: Int, query: String): List<FileEntity>

    @Query("WITH RECURSIVE FolderHierarchy(folderId) AS (SELECT folderId FROM folders WHERE folderId = :folderId UNION ALL SELECT f.folderId FROM folders f JOIN FolderHierarchy fh ON f.parentFolderId = fh.folderId) SELECT * FROM files WHERE folderId IN (SELECT folderId FROM FolderHierarchy)")
    suspend fun getAllFilesRecursive(folderId: Int): List<FileEntity>
}
