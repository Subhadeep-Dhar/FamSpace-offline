package com.example.famsapce.data.util

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object FileStorageManager {

    // Base app directory
    fun getAppBaseDir(context: Context): File {
        val baseDir = File(context.filesDir, "FamSpace")
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        return baseDir
    }

    // Member directory (Son, Daughter, etc.)
    fun getMemberDir(context: Context, memberName: String): File {
        val memberDir = File(getAppBaseDir(context), memberName)
        if (!memberDir.exists()) {
            memberDir.mkdirs()
        }
        return memberDir
    }

    // Folder inside member (Documents, Photos, etc.)
    fun getFolderDir(
        context: Context,
        memberName: String,
        folderPath: String
    ): File {
        val folderDir = File(getMemberDir(context, memberName), folderPath)
        if (!folderDir.exists()) {
            folderDir.mkdirs()
        }
        return folderDir
    }

    // Copy file from input stream into app storage
    fun saveFile(
        context: Context,
        inputStream: InputStream,
        memberName: String,
        folderPath: String,
        fileName: String
    ): File {

        val targetDir =
            if (folderPath == "__ROOT__")
                getMemberDir(context, memberName)
            else
                getFolderDir(context, memberName, folderPath)

        val targetFile = File(targetDir, fileName)

        FileOutputStream(targetFile).use { output ->
            inputStream.copyTo(output)
        }

        return targetFile
    }

    fun renameFileOrFolder(oldFile: File, newName: String): File? {
        val newFile = File(oldFile.parent, newName)
        if (oldFile.renameTo(newFile)) {
            return newFile
        }
        return null
    }

    fun deleteFileOrFolder(file: File): Boolean {
        return file.deleteRecursively()
    }
}
