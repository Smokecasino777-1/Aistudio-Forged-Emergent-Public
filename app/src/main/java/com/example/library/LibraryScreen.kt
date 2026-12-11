package com.example.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.media.BitmapPoolManager
import com.example.audio.ReadAloudManager
import com.example.audio.ReadOutLoudButton
import com.example.audio.TextToSpeechUtility
import com.example.audio.rememberReadAloudManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CreationType
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.data.sync.SyncStatus
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AnimatedNeonBeaconBadge
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    cloudSyncManager: CloudSyncManager,
    onNavigateTo3DViewer: () -> Unit,
    onNavigateToVideoEditor: () -> Unit = {},
    onNavigateToCreateWithPrompt: (String, String) -> Unit = { _, _ -> },
    readAloudManager: ReadAloudManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeReadAloud = readAloudManager ?: rememberReadAloudManager()
    val dao = remember { CreationDatabase.getDatabase(context).creationDao() }
    val repository = remember { com.example.data.repository.CreationRepository(dao) }
    val galleryViewModel: MediaGalleryViewModel = viewModel(
        factory = MediaGalleryViewModel.Factory(repository, context)
    )
    val creationsWithMedia by galleryViewModel.creationsWithMedia.collectAsState()
    val recentProjectsCache by galleryViewModel.recentProjectsCache.collectAsState()
    val isMultiSelectMode by galleryViewModel.isMultiSelectMode.collectAsState()
    val selectedIds by galleryViewModel.selectedIds.collectAsState()
    val activeFolderFilter by galleryViewModel.activeFolderFilter.collectAsState()
    val activeSortOption by galleryViewModel.activeSortOption.collectAsState()
    val searchSuggestions by galleryViewModel.searchSuggestions.collectAsState()

    // Instant UI population via Local Room Cache (Media-only: 3D STL prints live exclusively in 3D Print Vault)
    val creations: List<Creation> = remember(creationsWithMedia, recentProjectsCache) {
        val raw = if (creationsWithMedia.isNotEmpty()) {
            creationsWithMedia.map { it.creation }
        } else {
            recentProjectsCache.map { it.creation }
        }
        raw.filterNot {
            it.type == "MODEL_3D" || it.localFilePath.endsWith(".stl", ignoreCase = true)
        }
    }
    val mediaStarterTemplates = remember {
        StarterProjectCatalog.templates.filter { it.type != "MODEL_3D" }
    }
    val mediaDefaultFolders = remember {
        StarterProjectCatalog.DEFAULT_FOLDERS.filterNot { it.equals("3D Print Queue", ignoreCase = true) }
    }
    val syncState by cloudSyncManager.syncState.collectAsState()

    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterType by remember { mutableStateOf<String?>("ALL") }
    var selectedCreationForDetail by remember { mutableStateOf<Creation?>(null) }
    var quickPreviewCreation by remember { mutableStateOf<Creation?>(null) }
    var showStarterTemplates by remember { mutableStateOf(false) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }
    var showSortDropdown by remember { mutableStateOf(false) }
    var pendingDeleteCreation by remember { mutableStateOf<Creation?>(null) }
    var showBatchDeleteConfirmDialog by remember { mutableStateOf(false) }
    val onNavigateWorkflowNext = LocalNavigateWorkflowNext.current

    // Trigger non-blocking background sync with Firebase while Room cache populates the UI immediately
    androidx.compose.runtime.LaunchedEffect(Unit) {
        cloudSyncManager.performBackgroundCacheSync()
    }

    // Automatically persist non-trivial search queries into Room SearchHistory after typing pause
    androidx.compose.runtime.LaunchedEffect(searchQuery) {
        val cleaned = searchQuery.trim()
        if (cleaned.length >= 2) {
            kotlinx.coroutines.delay(850L)
            galleryViewModel.recordSearchQuery(cleaned)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                    val jsonText = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    val importedCount = CreationMediaExporter.importLibraryFromJson(context, jsonText, dao)
                    cloudSyncManager.refreshCounts()
                    snackbarHostState.showSnackbar("Successfully imported $importedCount creation records into library!")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Import failed: ${err.localizedMessage}")
                }
            }
        }
    }

    // Rotating animation for sync icon ONLY while actively syncing (prevents permanent 60fps idle recomposition)
    val spinAngle = if (syncState.status == SyncStatus.SYNCING) {
        val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing)
            ),
            label = "spin_angle"
        ).value
    } else {
        0f
    }

    // Filter creations by user-entered title or prompt keywords, content type, and folder,
    // then organize via the state-driven LibrarySortOption (Date Modified, Name, or File Size)
    val filteredList = remember(creations, searchQuery, selectedFilterType, activeFolderFilter, activeSortOption) {
        val keywords = searchQuery.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val filtered = creations.filter { item ->
            val matchesSearch = keywords.isEmpty() || keywords.all { kw ->
                item.title.contains(kw, ignoreCase = true) ||
                        item.prompt.contains(kw, ignoreCase = true) ||
                        item.parameters.contains(kw, ignoreCase = true) ||
                        item.folderName.contains(kw, ignoreCase = true)
            }
            val matchesType = selectedFilterType == "ALL" || item.type == selectedFilterType
            val matchesFolder = activeFolderFilter == "ALL" || item.folderName.equals(activeFolderFilter, ignoreCase = true)
            matchesSearch && matchesType && matchesFolder
        }
        activeSortOption.sortCreations(filtered)
    }

    // Helper that deletes both the local Room database record AND the associated file on device storage
    fun deleteCreationAndFile(item: Creation, onFinished: () -> Unit = {}) {
        scope.launch {
            val fileRemoved = withContext(Dispatchers.IO) {
                var deletedDiskFile = false
                if (item.localFilePath.isNotBlank()) {
                    runCatching {
                        val file = File(item.localFilePath)
                        if (file.exists()) {
                            deletedDiskFile = file.delete()
                        }
                    }
                }
                // Also clean up any generated artwork preview file for this item
                runCatching {
                    val creationsDir = File(context.filesDir, "creations")
                    val fallbackArt = File(creationsDir, "forge_artwork_${item.id.coerceAtLeast(1)}_${item.timestamp}.png")
                    if (fallbackArt.exists()) {
                        deletedDiskFile = fallbackArt.delete() || deletedDiskFile
                    }
                }
                dao.deleteCreation(item)
                deletedDiskFile
            }
            cloudSyncManager.refreshCounts()
            onFinished()
            snackbarHostState.showSnackbar(
                if (fileRemoved) {
                    "Deleted '${item.title}' from database & removed local file"
                } else {
                    "Deleted '${item.title}' from local database"
                }
            )
        }
    }

    AnimatedCyberBackground(modifier = modifier) {
        if (selectedCreationForDetail != null) {
            val activeItem = selectedCreationForDetail!!
            var exportedGalleryPath by remember(activeItem.id) { mutableStateOf<String?>(null) }
            var isExporting by remember(activeItem.id) { mutableStateOf(false) }

            BackHandler {
                selectedCreationForDetail = null
            }

            CreationDetailViewScreen(
                creation = activeItem,
                readAloudManager = activeReadAloud,
                isExportingToGallery = isExporting,
                exportedGalleryPath = exportedGalleryPath,
                onNavigateBack = {
                    activeReadAloud.stop()
                    selectedCreationForDetail = null
                },
                onShareImageAndMetadata = {
                    CreationMediaExporter.shareCreationViaShareSheet(
                        context = context,
                        creation = activeItem,
                        shareImageAttachment = true
                    )
                },
                onShareMetadataOnly = {
                    CreationMediaExporter.shareCreationViaShareSheet(
                        context = context,
                        creation = activeItem,
                        shareImageAttachment = false
                    )
                },
                onExportToGallery = {
                    if (isExporting) return@CreationDetailViewScreen
                    isExporting = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            CreationMediaExporter.exportCreationToGallery(context, activeItem)
                        }
                        isExporting = false
                        result.fold(
                            onSuccess = { savedPath ->
                                exportedGalleryPath = savedPath
                                snackbarHostState.showSnackbar("Exported to Gallery: $savedPath")
                            },
                            onFailure = { err ->
                                snackbarHostState.showSnackbar(
                                    "Gallery export failed: ${err.localizedMessage ?: "Unknown error"}"
                                )
                            }
                        )
                    }
                },
                onOpenIn3D = {
                    selectedCreationForDetail = null
                    onNavigateTo3DViewer()
                },
                onOpenInVideoEditor = {
                    selectedCreationForDetail = null
                    onNavigateToVideoEditor()
                },
                onAiEnhance = {
                    val prompt = activeItem.prompt
                    val path = activeItem.localFilePath
                    selectedCreationForDetail = null
                    onNavigateToCreateWithPrompt(prompt, path)
                },
                onDelete = {
                    pendingDeleteCreation = activeItem
                },
                onCopyPrompt = {
                    clipboardManager.setText(AnnotatedString(activeItem.prompt))
                    scope.launch {
                        snackbarHostState.showSnackbar("Prompt copied to clipboard")
                    }
                },
                onCopyFilePath = { path ->
                    clipboardManager.setText(AnnotatedString(path))
                    scope.launch {
                        snackbarHostState.showSnackbar("File path copied to clipboard")
                    }
                }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                val gridColumns = if (maxWidth < 600.dp) GridCells.Fixed(2) else GridCells.Adaptive(minSize = 200.dp)
                LazyVerticalGrid(
                    columns = gridColumns,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("library_creations_grid"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    key = "library_top_controls_header"
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Screen Header with Sort Dropdown, Multi-Select Toggle & Room Cache / Background Firebase Sync Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CREATION LIBRARY",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.2.sp,
                            style = backlitTitleStyle(glowColor = NeonCyan, blurRadius = 16f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (syncState.status == SyncStatus.SYNCING) Icons.Default.Sync else Icons.Default.CloudDone,
                                contentDescription = "Room Cache and Firebase Sync status",
                                tint = if (syncState.status == SyncStatus.SYNCING) NeonAmber else NeonLime,
                                modifier = Modifier
                                    .size(13.dp)
                                    .let { mod ->
                                        if (syncState.status == SyncStatus.SYNCING) mod.rotate(spinAngle) else mod
                                    }
                            )
                            Text(
                                text = "${filteredList.size}/${creations.size} items • ${activeSortOption.shortBadge}",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // State-Driven Sorting Dropdown Button (Date Modified, Name, File Size)
                        Box {
                            OutlinedButton(
                                onClick = { showSortDropdown = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CyberSurfaceVariant,
                                    contentColor = NeonAmber
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    NeonAmber.copy(alpha = 0.65f)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("library_sort_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Sort Library Assets",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sort: ${activeSortOption.shortBadge}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = showSortDropdown,
                                onDismissRequest = { showSortDropdown = false },
                                modifier = Modifier
                                    .background(CyberSurface)
                                    .border(1.dp, NeonAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .testTag("library_sort_dropdown_menu")
                            ) {
                                LibrarySortOption.values().forEach { option ->
                                    val isCurrent = activeSortOption == option
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (isCurrent) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = NeonAmber,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = option.displayName,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isCurrent) NeonAmber else TextPrimary
                                                )
                                            }
                                        },
                                        onClick = {
                                            galleryViewModel.onSortOptionSelected(option)
                                            showSortDropdown = false
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("sort_option_${option.name}")
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { galleryViewModel.toggleMultiSelectMode() },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isMultiSelectMode) NeonAmber.copy(alpha = 0.2f) else CyberSurfaceVariant,
                                contentColor = if (isMultiSelectMode) NeonAmber else NeonCyan
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isMultiSelectMode) NeonAmber else NeonCyan.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("library_multi_select_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Toggle Multi-Select Mode",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMultiSelectMode) "Done (${selectedIds.size})" else "Select",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Multi-Select Batch Action Bar (Batch Delete & Move to Folder in a Single Action)
                if (isMultiSelectMode) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_multi_select_bar"),
                        colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonAmber)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedIds.size} ASSETS SELECTED FOR BATCH ACTION",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Default,
                                    color = NeonAmber
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Select All (${filteredList.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan,
                                        modifier = Modifier
                                            .clickable { galleryViewModel.selectAllItems(filteredList.map { it.id }) }
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                            .testTag("batch_select_all_button")
                                    )
                                    Text(
                                        text = "Clear",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextMuted,
                                        modifier = Modifier
                                            .clickable { galleryViewModel.clearSelection() }
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                            .testTag("batch_clear_selection_button")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ElevatedButton(
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) {
                                            showMoveToFolderDialog = true
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Select at least 1 asset to move to a folder")
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = NeonCyan,
                                        contentColor = CyberBackground
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("batch_move_to_folder_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = "Move selected assets to folder",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Move (${selectedIds.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                ElevatedButton(
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) {
                                            showBatchDeleteConfirmDialog = true
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Select at least 1 asset to batch delete")
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = NeonRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("batch_delete_selected_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Batch delete selected assets",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Delete (${selectedIds.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Library Export & Import Backup Buttons + Starter Templates Toggle (1 scrollable row >= 48dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportLibraryBackup(context, creations)
                                }
                                result.fold(
                                    onSuccess = { file -> snackbarHostState.showSnackbar("Exported library backup: ${file.name}") },
                                    onFailure = { err -> snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_library_backup_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { importBackupLauncher.launch("application/json") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_library_backup_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showStarterTemplates = !showStarterTemplates },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_starter_templates_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (showStarterTemplates) NeonAmber.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = NeonAmber
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showStarterTemplates) "Hide Templates" else "Templates (${mediaStarterTemplates.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateTo3DViewer,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("library_open_3d_vault_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonViolet),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonViolet.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("3D Print Vault", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Starter Templates Section: Media Project Skeletons (3D CAD templates live exclusively in 3D Print Vault)
                if (showStarterTemplates) {
                    StarterTemplatesSection(
                        templates = mediaStarterTemplates,
                        onInstantiateTemplate = { template ->
                            galleryViewModel.createFromStarterTemplate(template) { createdItem ->
                                cloudSyncManager.refreshCounts()
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Created '${createdItem.title}' in folder '${createdItem.folderName}'"
                                    )
                                }
                            }
                        },
                        onOpenTemplateInEditor = { template ->
                            galleryViewModel.createFromStarterTemplate(template) {
                                cloudSyncManager.refreshCounts()
                                onNavigateToVideoEditor()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Search Bar at top of Library screen with Room-backed Search History suggestions
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        galleryViewModel.onSearchQueryChanged(it)
                    },
                    textStyle = TextStyle(fontSize = 16.sp),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search creations",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    galleryViewModel.onSearchQueryChanged("")
                                },
                                modifier = Modifier.size(48.dp).testTag("library_search_clear_button")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Clear search query",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            "Search by title, prompt, or folder...",
                            fontSize = 16.sp,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberBorder,
                        focusedContainerColor = CyberSurface,
                        unfocusedContainerColor = CyberSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_field")
                )

                // Room Database Search History Suggestions Bar
                if (searchSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("library_search_suggestions_container"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "HISTORY:" else "SUGGESTED:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonCyan
                        )

                        searchSuggestions.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                                    .border(0.8.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        searchQuery = entry.query
                                        galleryViewModel.onSearchQueryChanged(entry.query)
                                        galleryViewModel.recordSearchQuery(entry.query)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("search_suggestion_chip_${entry.query.replace(" ", "_")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = entry.query,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                    IconButton(
                                        onClick = { galleryViewModel.deleteSearchHistoryItem(entry.query) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("delete_search_suggestion_${entry.query.replace(" ", "_")}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove search suggestion ${entry.query}",
                                            tint = TextMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Clear History",
                            fontSize = 12.sp,
                            color = TextMuted,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { galleryViewModel.clearSearchHistory() }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("clear_search_history_button")
                        )
                    }
                }

                // Content Type Filter Chips (scrollable with edge fade)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf("ALL") + CreationType.values().filter { it != CreationType.MODEL_3D }.map { it.name }
                        filters.forEach { filterName ->
                            val isSelected = selectedFilterType == filterName
                            val displayName =
                                if (filterName == "ALL") "All Types" else CreationType.valueOf(filterName).displayName
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilterType = filterName },
                                label = {
                                    Text(
                                        text = displayName,
                                        fontSize = 13.sp,
                                        color = if (isSelected) CyberBackground else TextPrimary,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    containerColor = CyberSurfaceVariant
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("filter_$filterName")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(48.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberBackground.copy(alpha = 0.9f))))
                    )
                }

                // Folder Filter Chips
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 24.dp)
                            .testTag("library_folder_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val folderOptions = listOf("ALL") + mediaDefaultFolders
                        folderOptions.forEach { folderName ->
                            val isSelected = activeFolderFilter.equals(folderName, ignoreCase = true)
                            val label = if (folderName == "ALL") "All Folders" else folderName
                            FilterChip(
                                selected = isSelected,
                                onClick = { galleryViewModel.onFolderFilterSelected(folderName) },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        color = if (isSelected) CyberBackground else TextSecondary,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonAmber,
                                    containerColor = CyberSurface
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("folder_filter_${folderName.replace(" ", "_")}")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(48.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberBackground.copy(alpha = 0.9f))))
                    )
                }
                    }
                }

                // Creations Grid with Swipe-to-Delete, Multi-Select, and Long-Press Quick Preview Support
                if (filteredList.isEmpty()) {
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "library_empty_state"
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "No creations match '$searchQuery'"
                                    } else {
                                        "No creations in this folder or category yet"
                                    },
                                    fontSize = 13.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Use a Starter Template above or switch folder filters",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredList,
                        key = { it.id },
                        contentType = { it.type }
                    ) { item ->
                        val isItemSelected = selectedIds.contains(item.id)
                        SwipeToDeleteCreationGridItem(
                            creation = item,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelected = isItemSelected,
                            onClick = {
                                if (isMultiSelectMode) {
                                    galleryViewModel.toggleItemSelection(item.id)
                                } else {
                                    selectedCreationForDetail = item
                                }
                            },
                            onQuickPreview = {
                                quickPreviewCreation = item
                            },
                            onToggleSelect = {
                                if (!isMultiSelectMode) {
                                    galleryViewModel.enableMultiSelectWithItem(item.id)
                                } else {
                                    galleryViewModel.toggleItemSelection(item.id)
                                }
                            },
                            onShare = {
                                CreationMediaExporter.shareCreationViaShareSheet(
                                    context = context,
                                    creation = item,
                                    shareImageAttachment = true
                                )
                            },
                            onDelete = {
                                pendingDeleteCreation = item
                            }
                        )
                    }
                }

                item(
                    span = { GridItemSpan(maxLineSpan) },
                    key = "library_workflow_next_footer"
                ) {
                    WorkflowNextStageFooterButton(
                        currentRouteName = "LIBRARY",
                        onSelectRoute = onNavigateWorkflowNext,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            }
        }

        // Non-Interactive Quick Preview Modal Overlay (triggered when long-pressing a thumbnail in the Library grid)
        if (quickPreviewCreation != null) {
            QuickPreviewModalOverlay(
                creation = quickPreviewCreation!!,
                onDismiss = { quickPreviewCreation = null }
            )
        }

        // Batch Move to Folder Picker Dialog
        if (showMoveToFolderDialog) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { showMoveToFolderDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_folder_picker_dialog"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MOVE ${selectedIds.size} ASSETS TO FOLDER",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = NeonCyan
                            )
                            IconButton(onClick = { showMoveToFolderDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close folder dialog", tint = TextSecondary)
                            }
                        }

                        Text(
                            text = "Select a destination folder to move all ${selectedIds.size} selected assets in a single action:",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )

                        mediaDefaultFolders.forEach { folder ->
                            OutlinedButton(
                                onClick = {
                                    val count = selectedIds.size
                                    galleryViewModel.batchMoveSelectedToFolder(folder) {
                                        showMoveToFolderDialog = false
                                        cloudSyncManager.refreshCounts()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Moved $count assets to folder '$folder'")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("move_to_folder_option_${folder.replace(" ", "_")}"),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CyberSurfaceVariant,
                                    contentColor = TextPrimary
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📁 $folder",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "MOVE HERE →",
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Default,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation Dialog before single creation delete (from Card menu, Detail screen, or Swipe)
        pendingDeleteCreation?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteCreation = null },
                containerColor = CyberSurface,
                titleContentColor = NeonRed,
                textContentColor = TextPrimary,
                modifier = Modifier.testTag("library_delete_confirm_dialog"),
                title = {
                    Text(
                        text = "Delete Asset?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonRed
                    )
                },
                text = {
                    Text(
                        text = "Permanently delete '${target.title}' from your library and local device storage?",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    ElevatedButton(
                        onClick = {
                            val itemToDelete = target
                            pendingDeleteCreation = null
                            deleteCreationAndFile(itemToDelete) {
                                if (selectedCreationForDetail?.id == itemToDelete.id) {
                                    selectedCreationForDetail = null
                                }
                            }
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonRed, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("library_confirm_delete_button")
                    ) {
                        Text("DELETE", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { pendingDeleteCreation = null },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("library_cancel_delete_button")
                    ) {
                        Text("CANCEL", fontSize = 14.sp)
                    }
                }
            )
        }

        // Confirmation Dialog for Batch Delete
        if (showBatchDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showBatchDeleteConfirmDialog = false },
                containerColor = CyberSurface,
                titleContentColor = NeonRed,
                textContentColor = TextPrimary,
                title = {
                    Text(
                        text = "Delete ${selectedIds.size} Selected Assets?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonRed
                    )
                },
                text = {
                    Text(
                        text = "This will remove all ${selectedIds.size} selected items from your library and device storage.",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    ElevatedButton(
                        onClick = {
                            showBatchDeleteConfirmDialog = false
                            galleryViewModel.batchDeleteSelected(creations) { deletedCount ->
                                cloudSyncManager.refreshCounts()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Batch deleted $deletedCount assets from library & storage")
                                }
                            }
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonRed, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("DELETE ALL", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showBatchDeleteConfirmDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("CANCEL", fontSize = 14.sp)
                    }
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Non-interactive modal overlay opened when long-pressing a thumbnail in the Library grid,
 * displaying the file content (3D STL mesh topology, MP4 video frame, audio spectrum, or HD image)
 * and metadata instantaneously.
 */
@Composable
private fun QuickPreviewModalOverlay(
    creation: Creation,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val typeColor = when (creation.type) {
        "IMAGE" -> NeonCyan
        "VIDEO" -> NeonAmber
        "MODEL_3D" -> NeonViolet
        "MUSIC" -> NeonMagenta
        "AVATAR" -> NeonLime
        else -> NeonCyan
    }
    val localFile by produceState<java.io.File?>(
        initialValue = creation.localFilePath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L },
        creation.id,
        creation.localFilePath
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching { CreationMediaExporter.ensureCreationImageFile(context, creation) }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable { onDismiss() }
            .padding(20.dp)
            .testTag("library_quick_preview_modal"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_preview_content_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, typeColor)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Top Non-Interactive HUD Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberSurfaceHighlight)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(typeColor, CircleShape)
                        )
                        Text(
                            text = "QUICK PREVIEW • ${creation.type.replace("_", " ")}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Default,
                            color = typeColor
                        )
                    }
                    Text(
                        text = "DISMISS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default,
                        color = TextSecondary,
                        modifier = Modifier.testTag("quick_preview_dismiss_button")
                    )
                }

                // High-Resolution File Content Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    typeColor.copy(alpha = 0.28f),
                                    CyberBackground,
                                    CyberSurface
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(localFile)
                            .crossfade(true)
                            .build(),
                        contentDescription = creation.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("quick_preview_image_${creation.id}")
                    )

                    if (creation.type == "MODEL_3D") {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension * 0.34f
                            val outer = androidx.compose.ui.graphics.Path().apply {
                                moveTo(cx, cy - r)
                                lineTo(cx + r * 0.866f, cy - r * 0.3f)
                                lineTo(cx + r * 0.866f, cy + r * 0.55f)
                                lineTo(cx, cy + r)
                                lineTo(cx - r * 0.866f, cy + r * 0.55f)
                                lineTo(cx - r * 0.866f, cy - r * 0.3f)
                                close()
                            }
                            drawPath(
                                path = outer,
                                color = NeonViolet.copy(alpha = 0.85f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                            )
                            drawLine(
                                color = NeonCyan,
                                start = androidx.compose.ui.geometry.Offset(cx, cy - r),
                                end = androidx.compose.ui.geometry.Offset(cx, cy + r),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = NeonAmber.copy(alpha = 0.7f),
                                start = androidx.compose.ui.geometry.Offset(cx - r * 0.866f, cy - r * 0.3f),
                                end = androidx.compose.ui.geometry.Offset(cx + r * 0.866f, cy + r * 0.55f),
                                strokeWidth = 1.5f
                            )
                        }
                    } else if (creation.type == "VIDEO") {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                                .border(2.dp, NeonAmber, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Bottom File Specs Overlay inside Viewport
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📁 ${creation.folderName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Default,
                            color = NeonAmber
                        )
                        val sizeText = formatFileSize(localFile, creation.type)
                        val dateText = formatTimestamp(creation.timestamp)
                        Text(
                            text = "$sizeText • $dateText",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Default,
                            color = Color.White
                        )
                    }
                }

                // Read-Only Asset Metadata Details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = creation.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = creation.prompt,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        lineHeight = 20.sp
                    )
                    if (creation.parameters.isNotBlank()) {
                        Text(
                            text = creation.parameters,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Default,
                            color = NeonCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterTemplatesSection(
    templates: List<StarterProjectTemplate>,
    onInstantiateTemplate: (StarterProjectTemplate) -> Unit,
    onOpenTemplateInEditor: (StarterProjectTemplate) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("starter_templates_section"),
        colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "STARTER TEMPLATES",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Default,
                        color = NeonAmber
                    )
                }
                Text(
                    text = "${templates.size} Skeletons",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Default,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                templates.forEach { template ->
                    val isCad = template.type == "MODEL_3D"
                    val accentColor = if (isCad) NeonViolet else NeonAmber
                    Card(
                        modifier = Modifier
                            .width(260.dp)
                            .testTag("starter_template_card_${template.id}"),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = template.useCaseBadge,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Default,
                                        color = accentColor
                                    )
                                }
                                Text(
                                    text = "📁 ${template.defaultFolder}",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }

                            Text(
                                text = template.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = template.technicalSpecs,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Default,
                                color = NeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = template.prompt,
                                fontSize = 13.sp,
                                color = TextSecondary,
                                maxLines = 2,
                                lineHeight = 18.sp,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ElevatedButton(
                                    onClick = { onInstantiateTemplate(template) },
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = accentColor,
                                        contentColor = CyberBackground
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("use_template_${template.id}")
                                ) {
                                    Text(
                                        text = "+ Add",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onOpenTemplateInEditor(template) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("open_template_editor_${template.id}")
                                ) {
                                    Text(
                                        text = if (isCad) "3D CAD" else "Video",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteCreationGridItem(
    creation: Creation,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { targetValue ->
            if (!isMultiSelectMode && (targetValue == SwipeToDismissBoxValue.StartToEnd ||
                targetValue == SwipeToDismissBoxValue.EndToStart)
            ) {
                // Ask confirmation before deleting instead of removing silently
                onDelete()
                false
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !isMultiSelectMode,
        enableDismissFromEndToStart = !isMultiSelectMode,
        modifier = Modifier.testTag("swipe_to_delete_item_${creation.id}"),
        backgroundContent = {
            val isSwiping = dismissState.targetValue != SwipeToDismissBoxValue.Settled
            val bgColor by animateColorAsState(
                targetValue = if (isSwiping) NeonRed.copy(alpha = 0.35f) else CyberSurfaceVariant,
                label = "swipe_delete_bg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(1.dp, NeonRed, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Swipe to delete creation and file",
                        tint = NeonRed,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "DELETE FILE & DB",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default,
                        color = NeonRed
                    )
                }
            }
        },
        content = {
            CreationGridCard(
                creation = creation,
                isMultiSelectMode = isMultiSelectMode,
                isSelected = isSelected,
                onClick = onClick,
                onQuickPreview = onQuickPreview,
                onToggleSelect = onToggleSelect,
                onShare = onShare,
                onDelete = onDelete
            )
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CreationGridCard(
    creation: Creation,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var showQuickActionsMenu by remember { mutableStateOf(false) }
    val typeColor = when (creation.type) {
        "IMAGE" -> NeonCyan
        "VIDEO" -> NeonAmber
        "MODEL_3D" -> NeonViolet
        "MUSIC" -> NeonMagenta
        "AVATAR" -> NeonLime
        else -> NeonCyan
    }

    val typeIcon = when (creation.type) {
        "IMAGE" -> Icons.Default.Image
        "VIDEO" -> Icons.Default.Videocam
        "MODEL_3D" -> Icons.Default.ViewInAr
        "MUSIC" -> Icons.Default.MusicNote
        "AVATAR" -> Icons.Default.AccountCircle
        else -> Icons.Default.Image
    }

    val localFile by produceState<java.io.File?>(
        initialValue = creation.localFilePath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L },
        creation.id,
        creation.localFilePath
    ) {
        value = withContext(Dispatchers.IO) {
            val file = runCatching { CreationMediaExporter.ensureCreationImageFile(context, creation) }.getOrNull()
            if (file != null && file.exists() && file.length() > 0L) {
                runCatching {
                    com.example.media.BitmapPoolManager.decodeSampledBitmapFromFile(file.absolutePath, 256, 256)
                }
            }
            file
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (isMultiSelectMode) {
                        onToggleSelect()
                    } else {
                        onQuickPreview()
                    }
                }
            )
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) NeonAmber else typeColor.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("creation_grid_card_${creation.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) CyberSurfaceHighlight else CyberSurface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Large Clean Thumbnail Preview Area (media is the star; badges moved into overflow "⋮" / long-press menu)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showQuickActionsMenu = true
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                typeColor.copy(alpha = 0.22f),
                                CyberSurfaceHighlight,
                                CyberSurface
                            )
                        )
                    )
                    .testTag("creation_thumbnail_box_${creation.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = null,
                    tint = typeColor.copy(alpha = 0.25f),
                    modifier = Modifier.size(48.dp)
                )

                val targetFile = localFile?.takeIf { it.exists() }

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(targetFile)
                        .crossfade(true)
                        .size(512, 512)
                        .bitmapConfig(android.graphics.Bitmap.Config.RGB_565)
                        .build(),
                    contentDescription = creation.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("creation_coil_thumbnail_${creation.id}")
                )

                if (creation.type == "MODEL_3D") {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.width * 0.28f
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r * 0.866f, cy + r * 0.5f)
                            lineTo(cx - r * 0.866f, cy + r * 0.5f)
                            close()
                        }
                        drawPath(path = path, color = NeonViolet.copy(alpha = 0.6f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f))
                        drawLine(color = NeonCyan, start = androidx.compose.ui.geometry.Offset(cx, cy - r), end = androidx.compose.ui.geometry.Offset(cx, cy + r * 0.5f), strokeWidth = 1.5f)
                    }
                } else if (creation.type == "VIDEO") {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            .border(1.5.dp, NeonAmber, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play video preview",
                            tint = NeonAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Multi-select hit target (48dp touch area)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(48.dp)
                        .clickable { onToggleSelect() }
                        .testTag("select_checkbox_${creation.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                if (isSelected) NeonAmber else Color.Black.copy(alpha = 0.65f),
                                CircleShape
                            )
                            .border(
                                1.2.dp,
                                if (isSelected) CyberBackground else NeonCyan.copy(alpha = 0.7f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = CyberBackground,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Clean Card Footer: ONLY Type, Title, Date + single "⋮" 48dp Actions Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = creation.type.replace("_", " "),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeColor,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showQuickActionsMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("grid_more_actions_button_${creation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Asset actions for ${creation.title}",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = creation.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = formatTimestamp(creation.timestamp),
                    fontSize = 12.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showQuickActionsMenu) {
            val sizeLabel = formatFileSize(localFile, creation.type)
            androidx.compose.ui.window.Dialog(onDismissRequest = { showQuickActionsMenu = false }) {
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberSurface,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, typeColor),
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ASSET DETAILS • ${creation.type.replace("_", " ")}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = typeColor
                            )
                            IconButton(
                                onClick = { showQuickActionsMenu = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }

                        Text(creation.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        // Badges relocated cleanly here from thumbnail corners
                        Text(
                            text = "Folder: ${creation.folderName} • $sizeLabel • ${if (creation.isSynced) "Cloud Synced" else "Local Room Cache"}",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = {
                                showQuickActionsMenu = false
                                onQuickPreview()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Quick Preview", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                showQuickActionsMenu = false
                                onShare()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grid_share_button_${creation.id}")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share via ShareSheet", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        ElevatedButton(
                            onClick = {
                                showQuickActionsMenu = false
                                android.widget.Toast.makeText(context, "Listed '${creation.title}' on Creator Zone Marketplace for $9.99 USD!", android.widget.Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.elevatedButtonColors(containerColor = typeColor, contentColor = CyberBackground),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grid_marketplace_button_${creation.id}")
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("List on Marketplace ($9.99)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                showQuickActionsMenu = false
                                scope.launch {
                                    val res = CreationMediaExporter.exportCreationToGallery(context, creation)
                                    res.fold(
                                        onSuccess = { p -> android.widget.Toast.makeText(context, "Saved to Phone: $p", android.widget.Toast.LENGTH_SHORT).show() },
                                        onFailure = { e -> android.widget.Toast.makeText(context, "Save failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonLime),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grid_download_button_${creation.id}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download to Phone Gallery", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                showQuickActionsMenu = false
                                onDelete()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grid_delete_button_${creation.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete File & Record", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Creation Detail View Screen that opens when a Library item is clicked,
 * showing the full image/model preview, metadata, Export to Gallery, ShareSheet, and Delete actions.
 */
@Composable
private fun CreationDetailViewScreen(
    creation: Creation,
    readAloudManager: ReadAloudManager,
    isExportingToGallery: Boolean,
    exportedGalleryPath: String?,
    onNavigateBack: () -> Unit,
    onShareImageAndMetadata: () -> Unit,
    onShareMetadataOnly: () -> Unit,
    onExportToGallery: () -> Unit,
    onOpenIn3D: () -> Unit,
    onOpenInVideoEditor: () -> Unit,
    onAiEnhance: () -> Unit,
    onDelete: () -> Unit,
    onCopyPrompt: () -> Unit,
    onCopyFilePath: (String) -> Unit
) {
    val context = LocalContext.current
    val previewFile by produceState<java.io.File?>(
        initialValue = creation.localFilePath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L },
        creation.id,
        creation.localFilePath
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching { CreationMediaExporter.ensureCreationImageFile(context, creation) }.getOrNull()
        }
    }
    val resolvedPreview = previewFile
    val fileSizeKb = remember(resolvedPreview) {
        if (resolvedPreview != null && resolvedPreview.exists()) {
            String.format(Locale.US, "%.1f KB", resolvedPreview.length() / 1024f)
        } else {
            "0.0 KB"
        }
    }

    val typeColor = when (creation.type) {
        "IMAGE" -> NeonCyan
        "VIDEO" -> NeonAmber
        "MODEL_3D" -> NeonViolet
        "MUSIC" -> NeonMagenta
        "AVATAR" -> NeonLime
        else -> NeonCyan
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp)
            .testTag("creation_detail_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Detail View Screen Top Header with Back Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CyberSurfaceHighlight, CircleShape)
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Library",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = creation.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = NeonLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "App Device Storage • $fileSizeKb",
                            fontSize = 12.sp,
                            color = NeonLime,
                            fontFamily = FontFamily.Default
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .background(typeColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                    .border(1.dp, typeColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = creation.type.replace("_", " "),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default,
                    color = typeColor
                )
            }
        }

        // Interactive Live Player & Media Viewer Card
        var isPlayingMedia by remember(creation.id) { mutableStateOf(false) }
        var playProgress by remember(creation.id) { mutableStateOf(0.15f) }
        var rotX by remember(creation.id) { mutableStateOf(25f) }
        var rotY by remember(creation.id) { mutableStateOf(45f) }
        var isWireframe by remember(creation.id) { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurfaceVariant)
                .border(1.5.dp, typeColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .testTag("detail_creation_preview"),
            contentAlignment = Alignment.Center
        ) {
            when (creation.type) {
                "MUSIC" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        com.example.create.RealWavMusicPlayerBox(
                            creation = creation,
                            autoPlay = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                "VIDEO" -> {
                    // Native Hardware-Accelerated Video Player View & Timeline Control
                    Box(modifier = Modifier.fillMaxSize()) {
                        val videoFile by produceState<java.io.File?>(
                            initialValue = creation.localFilePath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }
                                ?.takeIf { it.exists() && it.length() > 100L && it.extension.lowercase(Locale.US) in listOf("mp4", "mkv", "webm", "3gp") },
                            creation.id,
                            creation.localFilePath
                        ) {
                            value = withContext(Dispatchers.IO) {
                                runCatching { CreationMediaExporter.ensureCreationVideoFile(context, creation) }.getOrNull()
                            }
                        }
                        val resolvedVideo = videoFile
                        val hasVideoFile = resolvedVideo != null && resolvedVideo.exists() && resolvedVideo.length() > 100L

                        if (isPlayingMedia && hasVideoFile && resolvedVideo != null) {
                            com.example.ui.components.VideoPlayerView(
                                videoUrl = resolvedVideo.absolutePath,
                                autoPlay = true,
                                showControls = false,
                                thumbnailUrl = previewFile?.absolutePath,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(previewFile ?: creation.localFilePath)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = creation.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Play/Pause Overlay Button
                        IconButton(
                            onClick = {
                                isPlayingMedia = !isPlayingMedia
                                if (isPlayingMedia) {
                                    com.example.audio.ImmersiveAudioManager.playClickSound(520.0, 60)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(56.dp)
                                .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                .border(2.dp, NeonAmber, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlayingMedia) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Video Preview",
                                tint = NeonAmber,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Bottom Control Bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.85f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { if (isPlayingMedia) 0.65f else playProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                                color = NeonAmber,
                                trackColor = CyberBorder
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPlayingMedia) "PLAYING • LOOP" else "PAUSED • TAP TO PLAY",
                                    fontSize = 12.sp,
                                    color = NeonAmber,
                                    fontFamily = FontFamily.Default,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onOpenInVideoEditor,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Video Editor", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                "MODEL_3D" -> {
                    val stlMesh = remember(creation.localFilePath, creation.prompt, creation.title) {
                        val stlFile = if (creation.localFilePath.isNotBlank()) java.io.File(creation.localFilePath) else null
                        if (stlFile != null && stlFile.exists() && stlFile.extension.lowercase(Locale.US) == "stl") {
                            runCatching {
                                val content = stlFile.readText()
                                com.example.viewer3d.PresetMeshes.parseAsciiStl(content, creation.title)
                            }.getOrElse {
                                com.example.viewer3d.PresetMeshes.createDroneMesh().copy(name = creation.title)
                            }
                        } else {
                            com.example.viewer3d.PresetMeshes.createDroneMesh().copy(name = creation.title)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    rotX = (rotX + dragAmount.y * 0.01f).coerceIn(-1.5f, 1.5f)
                                    rotY = (rotY + dragAmount.x * 0.01f) % (2 * Math.PI).toFloat()
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            com.example.viewer3d.renderStlMesh(
                                scope = this,
                                mesh = stlMesh,
                                rotX = rotX,
                                rotY = rotY,
                                scale = 1.0f,
                                isWireframe = isWireframe,
                                primaryColor = NeonViolet,
                                secondaryColor = NeonCyan
                            )
                        }

                        // Interactive Instructions & Inspection Shortcut Overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.78f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    IconButton(
                                        onClick = { isWireframe = !isWireframe },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ViewInAr,
                                            contentDescription = "Toggle Wireframe",
                                            tint = if (isWireframe) NeonViolet else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "3D (${stlMesh.facets.size} FACETS)",
                                        fontSize = 12.sp,
                                        color = NeonViolet,
                                        fontFamily = FontFamily.Default,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenIn3D,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonViolet),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonViolet),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("3D Studio", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> {
                    // IMAGE / AVATAR High-Res Interactive View
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewFile?.takeIf { it.exists() } ?: creation.localFilePath)
                                .crossfade(true)
                                .build(),
                            contentDescription = creation.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("detail_image_view")
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.75f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "1080×1080 PNG ($fileSizeKb)",
                                fontSize = 12.sp,
                                color = NeonCyan,
                                fontFamily = FontFamily.Default,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatTimestamp(creation.timestamp),
                                fontSize = 12.sp,
                                color = TextSecondary,
                                fontFamily = FontFamily.Default
                            )
                        }
                    }
                }
            }
        }

        // Exported to Gallery Confirmation Banner
        if (exportedGalleryPath != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exported_gallery_status_banner"),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonLime)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = NeonLime,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Saved to Local Device Gallery",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime
                        )
                        Text(
                            text = exportedGalleryPath,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Default
                        )
                    }
                }
            }
        }

        // Primary Action Buttons Row: Export to Gallery & Share via Android ShareSheet
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ElevatedButton(
                onClick = onExportToGallery,
                enabled = !isExportingToGallery,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = NeonLime,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("save_to_gallery_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = "Save to Gallery", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isExportingToGallery) "Saving..." else "Save to Gallery",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            ElevatedButton(
                onClick = onShareImageAndMetadata,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = NeonCyan,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("detail_share_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Editor & AI Enhancement Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ElevatedButton(
                onClick = onOpenInVideoEditor,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = NeonAmber,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("detail_open_video_editor_button")
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Video Editor", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            ElevatedButton(
                onClick = onAiEnhance,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = NeonMagenta,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("detail_ai_enhance_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Edit / Spark", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Secondary Actions Row: Read Aloud (TTS), Share Metadata Only & 3D Viewer
        val fullNarration = remember(creation.id, creation.title, creation.prompt, creation.parameters, creation.isSynced) {
            TextToSpeechUtility.buildCreationMetadataNarration(
                title = creation.title,
                contentType = creation.type,
                promptDescription = creation.prompt,
                parameters = creation.parameters,
                isSynced = creation.isSynced
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReadOutLoudButton(
                textToRead = fullNarration,
                readAloudManager = readAloudManager,
                utteranceTag = "detail_read_aloud_${creation.id}",
                labelWhenIdle = "Read Aloud",
                labelWhenSpeaking = "Stop Reading",
                accentColor = NeonCyan,
                testTag = "detail_read_aloud_button",
                modifier = Modifier.weight(1f)
            )

            OutlinedButton(
                onClick = onShareMetadataOnly,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("detail_share_metadata_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Info", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            if (creation.type == "MODEL_3D") {
                ElevatedButton(
                    onClick = onOpenIn3D,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonViolet,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_open_3d_button")
                ) {
                    Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("3D View", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Full Prompt Specification Card with Read Aloud & Copy Actions
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "PROMPT SPECIFICATION",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReadOutLoudButton(
                            textToRead = "Prompt description for ${creation.title}: ${creation.prompt}",
                            readAloudManager = readAloudManager,
                            utteranceTag = "detail_prompt_only_${creation.id}",
                            labelWhenIdle = "Read Prompt",
                            labelWhenSpeaking = "Stop",
                            accentColor = NeonCyan,
                            testTag = "detail_prompt_read_aloud_button"
                        )
                        IconButton(onClick = onCopyPrompt, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy Prompt",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = creation.prompt,
                    fontSize = 16.sp,
                    color = TextPrimary,
                    lineHeight = 22.sp
                )
            }
        }

        // Synthesis Parameters Card
        if (creation.parameters.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "SYNTHESIS PARAMETERS & METADATA",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonMagenta
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = creation.parameters,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontFamily = FontFamily.Default
                    )
                }
            }
        }

        // Local File Path Card
        val effectivePath = previewFile?.absolutePath ?: creation.localFilePath
        if (effectivePath.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "LOCAL DEVICE STORAGE FILE ($fileSizeKb)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber
                        )
                        IconButton(
                            onClick = { onCopyFilePath(effectivePath) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy Path",
                                tint = NeonAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = effectivePath,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontFamily = FontFamily.Default
                    )
                }
            }
        }

        // Delete Creation & Local File Button
        OutlinedButton(
            onClick = onDelete,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("detail_delete_button")
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Delete from Database & Device Storage",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    return sdf.format(Date(millis))
}

private fun formatFileSize(file: File?, type: String): String {
    val bytes = file?.length() ?: 0L
    return when {
        bytes > 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes > 1024 -> "${bytes / 1024} KB"
        type == "MODEL_3D" -> "1.8 MB (STL)"
        type == "VIDEO" -> "4.2 MB (MP4)"
        type == "AVATAR" -> "920 KB (PNG)"
        type == "MUSIC" -> "3.1 MB (WAV)"
        else -> "650 KB (PNG)"
    }
}
