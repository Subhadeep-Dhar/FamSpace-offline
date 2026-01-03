package com.example.famsapce

import android.content.Intent
import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.example.famsapce.data.entity.FileEntity
import com.example.famsapce.data.entity.FolderEntity
import com.example.famsapce.data.entity.MemberEntity
import com.example.famsapce.data.entity.SpaceEntity
import com.example.famsapce.data.util.FileStorageManager
import com.example.famsapce.ui.AccessMode
import com.example.famsapce.ui.AddMemberDialog
import com.example.famsapce.ui.AddSpaceDialog
import com.example.famsapce.ui.MemberViewModel
import com.example.famsapce.ui.SortOrder
import com.example.famsapce.ui.theme.FamSapceTheme
import java.io.File


class MainActivity : ComponentActivity() {

    private val filePickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { handlePickedFile(it) }
        }

    private lateinit var viewModel: MemberViewModel

    private fun handlePickedFile(uri: android.net.Uri) {
        if (viewModel.accessMode.value != AccessMode.OWNER) return

        val memberId = viewModel.activeMemberId.value ?: return
        val memberName = viewModel.activeMemberName.value ?: return
        val folderId = viewModel.activeFolderId.value ?: return
        val folderPath = viewModel.activeFolderPath.value ?: return

        val contentResolver = applicationContext.contentResolver
        val inputStream = contentResolver.openInputStream(uri) ?: return
        val fileName = contentResolver.query(uri, null, null, null, null)?.use {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex)
        } ?: "file"

        val savedFile = FileStorageManager.saveFile(
            context = this,
            inputStream = inputStream,
            memberName = memberName,
            folderPath = folderPath,
            fileName = fileName
        )

        viewModel.addFile(
            folderId = folderId,
            fileName = fileName,
            filePath = savedFile.absolutePath,
            mimeType = contentResolver.getType(uri),
            fileSize = savedFile.length()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[MemberViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            FamSapceTheme {
                MainScreen(viewModel) { filePickerLauncher.launch(arrayOf("*/*")) }
            }
        }
    }

    @Composable
    fun MainScreen(viewModel: MemberViewModel, onLaunchFilePicker: () -> Unit) {
        val scope = rememberCoroutineScope()
        var previewImagePath by remember { mutableStateOf<String?>(null) }
        var showAddSpaceDialog by remember { mutableStateOf(false) }
        var showAddMemberDialog by remember { mutableStateOf(false) }
        var showAddFolderDialog by remember { mutableStateOf(false) }
        var showRenameDialog by remember { mutableStateOf<Any?>(null) }
        var showDeleteDialog by remember { mutableStateOf<Any?>(null) }

        val selectedSpace by viewModel.selectedSpace.collectAsState()
        val selectedMember by viewModel.selectedMember.collectAsState()
        val folderStack by viewModel.folderStack.collectAsState()
        val searchQuery by viewModel.searchQuery.collectAsState()
        val sortOrder by viewModel.sortOrder.collectAsState()
        val accessMode by viewModel.accessMode.collectAsState()
        val readOnlySimulationEnabled by viewModel.readOnlySimulationEnabled.collectAsState()


        LaunchedEffect(selectedSpace, selectedMember, folderStack, searchQuery, sortOrder) {
            viewModel.loadData()
        }

        BackHandler(enabled = previewImagePath != null || selectedMember != null || selectedSpace != null) {
            when {
                previewImagePath != null -> previewImagePath = null
                folderStack.isNotEmpty() -> viewModel.navigateBackInFolder()
                selectedMember != null -> viewModel.clearSelectedMember()
                else -> viewModel.clearSelectedSpace()
            }
        }

        Scaffold(
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Read-Only Simulation")
                    Switch(
                        checked = readOnlySimulationEnabled,
                        onCheckedChange = {
                            if (it) {
                                viewModel.enableReadOnlySimulation()
                            } else {
                                viewModel.disableReadOnlySimulation()
                            }
                        }
                    )
                }
            },
            floatingActionButton = {
                 if (accessMode == AccessMode.OWNER) {
                    if (selectedSpace == null) {
                        AddSpaceButton { showAddSpaceDialog = true }
                    } else if (selectedMember == null) {
                        AddMemberButton { showAddMemberDialog = true }
                    } else {
                        Row {
                            AddFolderButton { showAddFolderDialog = true }
                            Spacer(modifier = Modifier.width(16.dp))
                            AddFileButton { onLaunchFilePicker() }
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(modifier = Modifier.padding(paddingValues)) {
                if (selectedSpace == null) {
                    SpaceScreen(viewModel)
                } else if (selectedMember == null) {
                    MemberScreen(viewModel, onRename = { showRenameDialog = it }, onDelete = { showDeleteDialog = it })
                } else {
                    selectedMember?.let {
                        FolderScreen(
                            viewModel = viewModel,
                            onRename = { showRenameDialog = it },
                            onDelete = { showDeleteDialog = it },
                            onPreview = { previewImagePath = it },
                            onOpenFile = { filePath, mimeType -> openFile(filePath, mimeType) }
                        )
                    }
                }
            }
        }

        if (previewImagePath != null) {
            ImagePreview(
                filePath = previewImagePath!!,
                onClose = { previewImagePath = null },
                onShare = { shareFile(File(previewImagePath!!)) },
                onDownload = { downloadFile(File(previewImagePath!!)) }
            )
        }

        if (showAddSpaceDialog) {
            AddSpaceDialog(
                onDismiss = { showAddSpaceDialog = false },
                onAdd = { spaceName ->
                    viewModel.addSpace(spaceName)
                    showAddSpaceDialog = false
                }
            )
        }

        if (showAddMemberDialog) {
            AddMemberDialog(
                onDismiss = { showAddMemberDialog = false },
                onAdd = { name, role ->
                    viewModel.addMember(name, role)
                    showAddMemberDialog = false
                }
            )
        }

        if (showAddFolderDialog) {
            com.example.famsapce.ui.AddFolderDialog(
                onDismiss = { showAddFolderDialog = false },
                onAdd = { folderName ->
                    viewModel.addFolder(folderName)
                    showAddFolderDialog = false
                }
            )
        }

        if (showRenameDialog != null) {
            val (currentName, fileExtension, onRename) = when (val item = showRenameDialog) {
                is MemberEntity -> Triple(item.name, "") { newName: String ->
                    viewModel.renameMember(item, newName)
                }
                is FileEntity -> {
                    val baseName = item.fileName.substringBeforeLast('.')
                    val extension = item.fileName.substringAfterLast('.', "")
                    Triple(baseName, if (extension.isNotEmpty()) ".$extension" else "") { newBaseName: String ->
                        val finalNewName = if (extension.isNotEmpty()) "$newBaseName.$extension" else newBaseName
                        val newFile = FileStorageManager.renameFileOrFolder(File(item.filePath), finalNewName)
                        if (newFile != null) {
                            viewModel.renameFile(item, finalNewName, newFile.absolutePath)
                        }
                    }
                }
                is FolderEntity -> {
                    Triple(item.folderName, "") { newName: String ->
                        val parentPath = if (viewModel.activeFolderPath.value == "__ROOT__") {
                            FileStorageManager.getMemberDir(this, viewModel.activeMemberName.value!!).absolutePath
                        } else {
                            File(FileStorageManager.getMemberDir(this, viewModel.activeMemberName.value!!), viewModel.activeFolderPath.value!!).absolutePath
                        }
                        val oldFile = File(parentPath, item.folderName)
                        val newFile = FileStorageManager.renameFileOrFolder(oldFile, newName)
                        if (newFile != null) {
                            viewModel.renameFolder(item, newName, oldFile.absolutePath)
                        }
                    }
                }
                else -> Triple("", "", { _: String -> })
            }

            RenameDialog(
                currentName = currentName,
                fileExtension = fileExtension,
                onDismiss = { showRenameDialog = null },
                onRename = { newName ->
                    onRename(newName)
                    showRenameDialog = null
                }
            )
        }

        if (showDeleteDialog != null) {
            DeleteConfirmationDialog(
                onDismiss = { showDeleteDialog = null },
                onConfirm = {
                    when (val item = showDeleteDialog) {
                        is MemberEntity -> viewModel.deleteMember(item)
                        is FolderEntity -> {
                            val parentDir = if (viewModel.activeFolderPath.value == "__ROOT__") {
                                FileStorageManager.getMemberDir(this, viewModel.activeMemberName.value!!)
                            } else {
                                File(FileStorageManager.getMemberDir(this, viewModel.activeMemberName.value!!), viewModel.activeFolderPath.value!!)
                            }
                            val folderPath = File(parentDir, item.folderName).absolutePath
                            viewModel.deleteFolder(item, folderPath)
                        }
                        is FileEntity -> viewModel.deleteFile(item)
                    }
                    showDeleteDialog = null
                }
            )
        }
    }

    @Composable
    fun SpaceScreen(viewModel: MemberViewModel) {
        val spaces by viewModel.spaces.collectAsState()

        Column {
            Text(
                "Spaces",
                fontSize = 24.sp,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )

            if (spaces.isEmpty()) {
                EmptySpacesState()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    items(spaces) { space ->
                        SpaceGridItem(
                            space = space,
                            onClick = { viewModel.selectSpace(space) }
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun MemberScreen(viewModel: MemberViewModel, onRename: (MemberEntity) -> Unit, onDelete: (MemberEntity) -> Unit) {
        val members by viewModel.members.collectAsState()
        val searchQuery by viewModel.searchQuery.collectAsState()
        val sortOrder by viewModel.sortOrder.collectAsState()
        val accessMode by viewModel.accessMode.collectAsState()

        Column {
            Text(
                "Members",
                fontSize = 24.sp,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )
            SearchBar(searchQuery = searchQuery, onQueryChange = { viewModel.setSearchQuery(it) })
            SortOptions(sortOrder = sortOrder, onSortOrderChange = { viewModel.setSortOrder(it) })

            if (members.isEmpty()) {
                EmptyMembersState()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    items(members) { member ->
                        MemberGridItem(
                            member = member,
                            onRename = { onRename(member) },
                            onDelete = { onDelete(member) },
                            onClick = { viewModel.selectMember(member) },
                            accessMode = accessMode
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun FolderScreen(
        viewModel: MemberViewModel,
        onRename: (Any) -> Unit,
        onDelete: (Any) -> Unit,
        onPreview: (String) -> Unit,
        onOpenFile: (String, String?) -> Unit
    ) {
        val folders by viewModel.folders.collectAsState()
        val files by viewModel.files.collectAsState()
        val selectedMember by viewModel.selectedMember.collectAsState()
        val folderStack by viewModel.folderStack.collectAsState()
        val searchQuery by viewModel.searchQuery.collectAsState()
        val sortOrder by viewModel.sortOrder.collectAsState()
        val accessMode by viewModel.accessMode.collectAsState()

        LazyColumn(
            modifier = Modifier.padding(16.dp)
        ) {
            item {
                BreadcrumbNavigation(
                    selectedMember = selectedMember,
                    folderStack = folderStack,
                    onBackToMembers = { viewModel.clearSelectedMember() },
                    onMemberSelected = { viewModel.navigateToRoot() },
                    onFolderSelected = { viewModel.navigateToFolder(it) }
                )
                SearchBar(searchQuery = searchQuery, onQueryChange = { viewModel.setSearchQuery(it) })
                SortOptions(sortOrder = sortOrder, onSortOrderChange = { viewModel.setSortOrder(it) })
            }

            if (folders.isEmpty() && files.isEmpty()) {
                item { EmptyState() }
            }

            items(folders) { folder ->
                FileListItem(
                    name = folder.folderName,
                    icon = Icons.Filled.Folder,
                    onRename = { onRename(folder) },
                    onDelete = { onDelete(folder) },
                    onClick = { viewModel.selectFolder(folder) },
                    accessMode = accessMode
                )
            }

            items(files) { file ->
                AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                    FileListItem(
                        name = file.fileName,
                        icon = Icons.Filled.Description,
                        onShare = { shareFile(File(file.filePath)) },
                        onDownload = { downloadFile(File(file.filePath)) },
                        onRename = { onRename(file) },
                        onDelete = { onDelete(file) },
                        onClick = {
                            val ext = file.fileName.substringAfterLast('.', "").lowercase()
                            if (ext in listOf("jpg", "jpeg", "png", "webp", "bmp")) {
                                onPreview(file.filePath)
                            } else {
                                onOpenFile(file.filePath, file.mimeType)
                            }
                        },
                        accessMode = accessMode
                    )
                }
            }
        }
    }

    private fun openFile(filePath: String, mimeType: String?) {
        try {
            val file = File(filePath)
            if (!file.exists()) {
                Log.e("OpenFile", "File not found at path: $filePath")
                return
            }
            val uri = FileProvider.getUriForFile(this, "com.example.famsapce.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Open with"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error opening file: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(this, "com.example.famsapce.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = contentResolver.getType(uri)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share File"))
    }

    private fun downloadFile(file: File) {
        try {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val destFile = File(downloadsDir, file.name)
            file.copyTo(destFile, overwrite = true)
            MediaScannerConnection.scanFile(this, arrayOf(destFile.absolutePath), null, null)
            Toast.makeText(this, "File downloaded to Downloads folder", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error downloading file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun DeleteConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Deletion") },
        text = { Text("Are you sure you want to delete this item? This action cannot be undone.") },
        confirmButton = { Button(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("This folder is empty. Add files or folders to get started.", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun EmptySpacesState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("No spaces yet, click on the plus icon to add a space.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}


@Composable
fun EmptyMembersState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("No members yet, click on the plus icon to add member.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun BreadcrumbNavigation(
    selectedMember: MemberEntity?,
    folderStack: List<FolderEntity>,
    onBackToMembers: () -> Unit,
    onMemberSelected: () -> Unit,
    onFolderSelected: (FolderEntity) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        selectedMember?.let {
            IconButton(onClick = {
                if (folderStack.isEmpty()) onBackToMembers() else onFolderSelected(folderStack.last())
            }) { Icon(Icons.Filled.ArrowBack, "Back") }
            Text(it.name, modifier = Modifier.clickable(onClick = onMemberSelected), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            folderStack.forEachIndexed { index, folder ->
                Text(" > ")
                Text(
                    folder.folderName,
                    modifier = if (index < folderStack.size - 1) Modifier.clickable { onFolderSelected(folder) } else Modifier,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (index < folderStack.size - 1) FontWeight.Normal else FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SpaceGridItem(space: SpaceEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(8.dp)
            .height(200.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) { 
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp), 
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = "Space",
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = space.spaceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
fun MemberGridItem(member: MemberEntity, onRename: () -> Unit, onDelete: () -> Unit, onClick: () -> Unit, accessMode: AccessMode) {
    var showMenu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.padding(8.dp).height(200.dp).clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Person, "Member", modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                member.role?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            if (accessMode == AccessMode.OWNER) {
                IconButton({ showMenu = true }, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Filled.MoreVert, "More options") }
                DropdownMenu(showMenu, { showMenu = false }) {
                    DropdownMenuItem({ Text("Rename") }, { showMenu = false; onRename() })
                    DropdownMenuItem({ Text("Delete") }, { showMenu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun FileListItem(
    name: String,
    icon: ImageVector,
    onClick: () -> Unit,
    onRename: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    accessMode: AccessMode
) {
    var showMenu by remember { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null)
            Spacer(Modifier.width(16.dp))
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.weight(1f))
            if (accessMode == AccessMode.OWNER) {
                IconButton({ showMenu = true }) { Icon(Icons.Filled.MoreVert, "More options") }
                DropdownMenu(showMenu, { showMenu = false }) {
                    onShare?.let { DropdownMenuItem({ Text("Share") }, { showMenu = false; it() }) }
                    onDownload?.let { DropdownMenuItem({ Text("Download") }, { showMenu = false; it() }) }
                    onRename?.let { DropdownMenuItem({ Text("Rename") }, { showMenu = false; it() }) }
                    onDelete?.let { DropdownMenuItem({ Text("Delete") }, { showMenu = false; it() }) }
                }
            }
        }
    }
}

@Composable
fun RenameDialog(currentName: String, onDismiss: () -> Unit, onRename: (String) -> Unit, fileExtension: String = "") {
    var newName by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(newName, { newName = it }, label = { Text("New Name") })
                if (fileExtension.isNotEmpty()) Text(fileExtension, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 4.dp))
            }
        },
        confirmButton = { Button({ onRename(newName) }) { Text("Rename") } },
        dismissButton = { Button(onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ImagePreview(filePath: String, onClose: () -> Unit, onShare: () -> Unit, onDownload: () -> Unit) {
    BackHandler(true, onClose)
    Box(Modifier.fillMaxSize().clickable(onClick = onClose)) {
        android.graphics.BitmapFactory.decodeFile(filePath)?.asImageBitmap()?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                Button(onShare) { Icon(Icons.Filled.Share, "Share"); Spacer(Modifier.width(8.dp)); Text("Share") }
                Spacer(Modifier.width(16.dp))
                Button(onDownload) { Icon(Icons.Filled.Download, "Download"); Spacer(Modifier.width(8.dp)); Text("Download") }
            }
        }
    }
}

@Composable
fun SearchBar(searchQuery: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = searchQuery,
        onValueChange = onQueryChange,
        label = { Text("Search") },
        leadingIcon = { Icon(Icons.Filled.Search, "Search") },
        trailingIcon = { if (searchQuery.isNotEmpty()) IconButton({ onQueryChange("") }) { Icon(Icons.Filled.Clear, "Clear search") } },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun SortOptions(sortOrder: SortOrder, onSortOrderChange: (SortOrder) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        IconButton({ showMenu = true }) { Icon(Icons.Filled.Sort, "Sort options") }
        DropdownMenu(showMenu, { showMenu = false }) {
            DropdownMenuItem({ Text("Name (A-Z)") }, { onSortOrderChange(SortOrder.NAME_ASC) })
            DropdownMenuItem({ Text("Name (Z-A)") }, { onSortOrderChange(SortOrder.NAME_DESC) })
            DropdownMenuItem({ Text("Date (Newest)") }, { onSortOrderChange(SortOrder.DATE_DESC) })
            DropdownMenuItem({ Text("Date (Oldest)") }, { onSortOrderChange(SortOrder.DATE_ASC) })
        }
    }
}

@Composable
fun AddSpaceButton(onClick: () -> Unit) {
    FloatingActionButton(onClick) { Icon(Icons.Filled.Add, "Add Space") }
}


@Composable
fun AddMemberButton(onClick: () -> Unit) {
    FloatingActionButton(onClick) { Icon(Icons.Filled.Add, "Add Member") }
}

@Composable
fun AddFolderButton(onClick: () -> Unit) {
    FloatingActionButton(onClick) {
        Row(Modifier.padding(horizontal = 16.dp)) {
            Icon(Icons.Filled.Folder, "Add Folder")
            Spacer(Modifier.width(8.dp))
            Text("Add Folder")
        }
    }
}

@Composable
fun AddFileButton(onClick: () -> Unit) {
    FloatingActionButton(onClick) {
        Row(Modifier.padding(horizontal = 16.dp)) {
            Icon(Icons.Filled.Add, "Add File")
            Spacer(Modifier.width(8.dp))
            Text("Add File")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    FamSapceTheme { Greeting("Android") }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text("Hello $name!", modifier)
}
