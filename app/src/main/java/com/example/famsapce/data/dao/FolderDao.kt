package com.example.famsapce.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.famsapce.data.entity.FolderEntity

@Dao
interface FolderDao {

    @Insert
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("SELECT * FROM folders WHERE memberId = :memberId AND parentFolderId IS NULL ORDER BY createdAt ASC")
    suspend fun getRootFolders(memberId: Int): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE parentFolderId = :parentFolderId ORDER BY createdAt ASC")
    suspend fun getSubFolders(parentFolderId: Int): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE parentFolderId = :parentFolderId AND folderName LIKE '%' || :query || '%' ORDER BY createdAt ASC")
    suspend fun searchSubFolders(parentFolderId: Int, query: String): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE memberId = :memberId AND parentFolderId IS NULL AND folderName LIKE '%' || :query || '%' ORDER BY createdAt ASC")
    suspend fun searchRootFolders(memberId: Int, query: String): List<FolderEntity>

    @Query("WITH RECURSIVE FolderHierarchy(folderId) AS (SELECT folderId FROM folders WHERE folderId = :folderId UNION ALL SELECT f.folderId FROM folders f JOIN FolderHierarchy fh ON f.parentFolderId = fh.folderId) SELECT * FROM folders WHERE folderId IN (SELECT folderId FROM FolderHierarchy)")
    suspend fun getAllFoldersRecursive(folderId: Int): List<FolderEntity>
}
