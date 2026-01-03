package com.example.famsapce.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.famsapce.data.database.AppDatabase
import com.example.famsapce.data.entity.FileEntity
import com.example.famsapce.data.entity.FolderEntity
import com.example.famsapce.data.entity.MemberEntity
import com.example.famsapce.data.entity.SpaceEntity
import com.example.famsapce.data.util.DeviceIdManager
import com.example.famsapce.data.util.FileStorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AccessMode {
    OWNER,
    READ_ONLY
}

class MemberViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)

    private val _deviceId = MutableStateFlow<String?>(null)
    val deviceId: StateFlow<String?> = _deviceId.asStateFlow()

    private val _spaces = MutableStateFlow<List<SpaceEntity>>(emptyList())
    val spaces: StateFlow<List<SpaceEntity>> = _spaces.asStateFlow()

    private val _members = MutableStateFlow<List<MemberEntity>>(emptyList())
    val members: StateFlow<List<MemberEntity>> = _members.asStateFlow()

    private val _folders = MutableStateFlow<List<FolderEntity>>(emptyList())
    val folders: StateFlow<List<FolderEntity>> = _folders.asStateFlow()

    private val _files = MutableStateFlow<List<FileEntity>>(emptyList())
    val files: StateFlow<List<FileEntity>> = _files.asStateFlow()

    private val _selectedSpace = MutableStateFlow<SpaceEntity?>(null)
    val selectedSpace: StateFlow<SpaceEntity?> = _selectedSpace.asStateFlow()

    private val _selectedMember = MutableStateFlow<MemberEntity?>(null)
    val selectedMember: StateFlow<MemberEntity?> = _selectedMember.asStateFlow()

    private val _folderStack = MutableStateFlow<List<FolderEntity>>(emptyList())
    val folderStack: StateFlow<List<FolderEntity>> = _folderStack.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NAME_ASC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _activeMemberId = MutableStateFlow<Int?>(null)
    val activeMemberId: StateFlow<Int?> = _activeMemberId.asStateFlow()

    private val _activeMemberName = MutableStateFlow<String?>(null)
    val activeMemberName: StateFlow<String?> = _activeMemberName.asStateFlow()

    private val _activeFolderId = MutableStateFlow<Int?>(null)
    val activeFolderId: StateFlow<Int?> = _activeFolderId.asStateFlow()

    private val _activeFolderPath = MutableStateFlow<String?>(null)
    val activeFolderPath: StateFlow<String?> = _activeFolderPath.asStateFlow()

    private val _readOnlySimulationEnabled = MutableStateFlow(false)
    val readOnlySimulationEnabled: StateFlow<Boolean> = _readOnlySimulationEnabled.asStateFlow()

    val accessMode: StateFlow<AccessMode> = combine(
        selectedSpace, deviceId, _readOnlySimulationEnabled
    ) { space, id, isSimulationEnabled ->
        if (isSimulationEnabled) {
            AccessMode.READ_ONLY
        } else if (space == null || space.controllerDeviceId == id) {
            AccessMode.OWNER
        } else {
            AccessMode.READ_ONLY
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccessMode.OWNER)

    private fun canWrite(): Boolean {
        return accessMode.value == AccessMode.OWNER
    }

    init {
        viewModelScope.launch {
            _deviceId.value = DeviceIdManager.getOrCreateDeviceId(application)
        }
    }

    fun enableReadOnlySimulation() {
        _readOnlySimulationEnabled.value = true
    }

    fun disableReadOnlySimulation() {
        _readOnlySimulationEnabled.value = false
    }

    fun loadData() {
        viewModelScope.launch {
            if (selectedSpace.value == null) {
                loadSpaces()
            } else if (selectedMember.value == null) {
                loadMembers()
            } else {
                loadFoldersAndFiles()
            }
        }
    }

    private suspend fun loadSpaces() {
        _spaces.value = db.spaceDao().getAllSpaces()
    }

    private suspend fun loadMembers() {
        val spaceId = selectedSpace.value?.spaceId ?: return
        val memberList = if (searchQuery.value.isBlank()) {
            db.memberDao().getMembersForSpace(spaceId)
        } else {
            db.memberDao().searchMembersInSpace(spaceId, searchQuery.value)
        }
        _members.value = sortMembers(memberList)
    }

    private suspend fun loadFoldersAndFiles() {
        val member = selectedMember.value ?: return
        val currentFolder = folderStack.value.lastOrNull()

        val folderId = currentFolder?.folderId ?: db.folderDao().getRootFolders(member.memberId).first().folderId

        val folderList = if (searchQuery.value.isBlank()) {
            db.folderDao().getSubFolders(folderId)
        } else {
            db.folderDao().searchSubFolders(folderId, searchQuery.value)
        }
        _folders.value = sortFolders(folderList)

        val fileList = if (searchQuery.value.isBlank()) {
            db.fileDao().getFilesByFolder(folderId)
        } else {
            db.fileDao().searchFiles(folderId, searchQuery.value)
        }
        _files.value = sortFiles(fileList)

        _activeFolderId.value = folderId
        _activeFolderPath.value = folderStack.value.joinToString("/") { it.folderName }.ifEmpty { "__ROOT__" }
    }

    fun selectSpace(space: SpaceEntity) {
        _selectedSpace.value = space
        _selectedMember.value = null
        _searchQuery.value = ""
    }

    fun clearSelectedSpace() {
        _selectedSpace.value = null
        _selectedMember.value = null
        _searchQuery.value = ""
    }

    fun selectMember(member: MemberEntity) {
        _activeMemberId.value = member.memberId
        _activeMemberName.value = member.name
        _selectedMember.value = member
        _folderStack.value = emptyList()
        _searchQuery.value = ""
        viewModelScope.launch {
            ensureRootFolder(member.memberId)
        }
    }

    fun clearSelectedMember() {
        _selectedMember.value = null
        _searchQuery.value = ""
    }

    fun selectFolder(folder: FolderEntity) {
        _folderStack.value += folder
        _searchQuery.value = ""
    }

    fun navigateBackInFolder() {
        if (folderStack.value.isNotEmpty()) {
            _folderStack.value = folderStack.value.dropLast(1)
            _searchQuery.value = ""
        }
    }

    fun navigateToRoot() {
        _folderStack.value = emptyList()
        _searchQuery.value = ""
    }

    fun navigateToFolder(folder: FolderEntity) {
        val index = folderStack.value.indexOf(folder)
        if (index != -1) {
            _folderStack.value = folderStack.value.subList(0, index + 1)
            _searchQuery.value = ""
        }
    }

    fun addSpace(spaceName: String) {
        viewModelScope.launch {
            val deviceId = _deviceId.value ?: return@launch
            db.spaceDao().insertSpace(SpaceEntity(spaceName = spaceName, controllerDeviceId = deviceId))
            loadSpaces()
        }
    }

    fun addMember(name: String, role: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            val spaceId = selectedSpace.value?.spaceId ?: return@launch
            db.memberDao().insertMember(MemberEntity(spaceId = spaceId, name = name, role = role))
            loadMembers()
        }
    }

    fun addFolder(folderName: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            val memberId = selectedMember.value?.memberId ?: return@launch
            val parentFolderId = activeFolderId.value ?: return@launch
            db.folderDao().insertFolder(FolderEntity(memberId = memberId, parentFolderId = parentFolderId, folderName = folderName))
            loadFoldersAndFiles()
        }
    }

    fun addFile(folderId: Int, fileName: String, filePath: String, mimeType: String?, fileSize: Long) {
        if (!canWrite()) return
        viewModelScope.launch {
            db.fileDao().insertFile(FileEntity(folderId = folderId, fileName = fileName, filePath = filePath, mimeType = mimeType, fileSize = fileSize))
            loadFoldersAndFiles()
        }
    }

    fun renameFile(file: FileEntity, newName: String, newPath: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            db.fileDao().updateFile(file.copy(fileName = newName, filePath = newPath))
            loadFoldersAndFiles()
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String, oldPath: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            db.folderDao().updateFolder(folder.copy(folderName = newName))
            updateChildFilePaths(folder.folderId, oldPath, File(File(oldPath).parent, newName).absolutePath)
            _folderStack.value = folderStack.value.map {
                if (it.folderId == folder.folderId) it.copy(folderName = newName) else it
            }
            loadFoldersAndFiles()
        }
    }

    fun renameMember(member: MemberEntity, newName: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            val appBaseDir = FileStorageManager.getAppBaseDir(getApplication())
            val oldMemberDir = File(appBaseDir, member.name)
            val newMemberDir = File(appBaseDir, newName)

            db.folderDao().getRootFolders(member.memberId).forEach {
                updateChildFilePaths(it.folderId, oldMemberDir.absolutePath, newMemberDir.absolutePath)
            }

            db.memberDao().updateMember(member.copy(name = newName))
            loadMembers()
        }
    }

    private suspend fun updateChildFilePaths(folderId: Int, oldPathPrefix: String, newPathPrefix: String) {
        db.fileDao().getFilesByFolder(folderId).forEach {
            db.fileDao().updateFile(it.copy(filePath = it.filePath.replaceFirst(oldPathPrefix, newPathPrefix)))
        }
        db.folderDao().getSubFolders(folderId).forEach {
            updateChildFilePaths(it.folderId, oldPathPrefix, newPathPrefix)
        }
    }

    fun deleteMember(member: MemberEntity) {
        if (!canWrite()) return
        viewModelScope.launch {
            FileStorageManager.deleteFileOrFolder(File(FileStorageManager.getAppBaseDir(getApplication()), member.name))
            val rootFolders = db.folderDao().getRootFolders(member.memberId)
            rootFolders.forEach { rootFolder ->
                val foldersToDelete = db.folderDao().getAllFoldersRecursive(rootFolder.folderId)
                val filesToDelete = db.fileDao().getAllFilesRecursive(rootFolder.folderId)
                filesToDelete.forEach { db.fileDao().deleteFile(it) }
                foldersToDelete.forEach { db.folderDao().deleteFolder(it) }
            }
            db.memberDao().deleteMember(member)
            loadMembers()
        }
    }

    fun deleteFolder(folder: FolderEntity, folderPath: String) {
        if (!canWrite()) return
        viewModelScope.launch {
            FileStorageManager.deleteFileOrFolder(File(folderPath))
            val foldersToDelete = db.folderDao().getAllFoldersRecursive(folder.folderId)
            val filesToDelete = db.fileDao().getAllFilesRecursive(folder.folderId)
            filesToDelete.forEach { db.fileDao().deleteFile(it) }
            foldersToDelete.forEach { db.folderDao().deleteFolder(it) }
            loadFoldersAndFiles()
        }
    }

    fun deleteFile(file: FileEntity) {
        if (!canWrite()) return
        viewModelScope.launch {
            FileStorageManager.deleteFileOrFolder(File(file.filePath))
            db.fileDao().deleteFile(file)
            loadFoldersAndFiles()
        }
    }

    private suspend fun ensureRootFolder(memberId: Int) {
        if (db.folderDao().getRootFolders(memberId).isEmpty()) {
            db.folderDao().insertFolder(FolderEntity(memberId = memberId, parentFolderId = null, folderName = "ROOT"))
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(sortOrder: SortOrder) {
        _sortOrder.value = sortOrder
        viewModelScope.launch {
            if (selectedMember.value == null) {
                _members.value = sortMembers(members.value)
            } else {
                _folders.value = sortFolders(folders.value)
                _files.value = sortFiles(files.value)
            }
        }
    }

    private fun sortMembers(members: List<MemberEntity>): List<MemberEntity> {
        return when (sortOrder.value) {
            SortOrder.NAME_ASC -> members.sortedBy { it.name }
            SortOrder.NAME_DESC -> members.sortedByDescending { it.name }
            SortOrder.DATE_ASC -> members.sortedBy { it.createdAt }
            SortOrder.DATE_DESC -> members.sortedByDescending { it.createdAt }
        }
    }

    private fun sortFolders(folders: List<FolderEntity>): List<FolderEntity> {
        return when (sortOrder.value) {
            SortOrder.NAME_ASC -> folders.sortedBy { it.folderName }
            SortOrder.NAME_DESC -> folders.sortedByDescending { it.folderName }
            SortOrder.DATE_ASC -> folders.sortedBy { it.createdAt }
            SortOrder.DATE_DESC -> folders.sortedByDescending { it.createdAt }
        }
    }

    private fun sortFiles(files: List<FileEntity>): List<FileEntity> {
        return when (sortOrder.value) {
            SortOrder.NAME_ASC -> files.sortedBy { it.fileName }
            SortOrder.NAME_DESC -> files.sortedByDescending { it.fileName }
            SortOrder.DATE_ASC -> files.sortedBy { it.createdAt }
            SortOrder.DATE_DESC -> files.sortedByDescending { it.createdAt }
        }
    }
}

enum class SortOrder {
    NAME_ASC,
    NAME_DESC,
    DATE_ASC,
    DATE_DESC
}
