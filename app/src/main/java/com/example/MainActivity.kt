package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Environment
import java.io.File
import android.util.Log
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Song
import com.example.ui.LyricLine
import com.example.ui.MainViewModel
import com.example.ui.MetadataEditDialog
import com.example.ui.LibraryAssistantDialog
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    companion object {
        private var isExceptionHandlerRegistered = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Robust exception trapping to log details of any crashes preventing broken input dispatcher channels
        if (!isExceptionHandlerRegistered) {
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val crashFile = java.io.File(applicationContext.filesDir, "crash_trace.txt")
                    crashFile.writeText("Thread: ${thread.name}\nMessage: ${throwable.message}\nStack: ${throwable.stackTraceToString()}")
                } catch (e: Exception) {
                    // Squelched
                }

                android.util.Log.e("LyrPlayer_Crash", "CRITICAL: Uncaught exception in thread ${thread.name}", throwable)
                val isMainThread = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
                try {
                    if (isMainThread) {
                        Toast.makeText(applicationContext, "LyrPlayer system issue logged.", Toast.LENGTH_LONG).show()
                    }
                } catch (t: Throwable) {
                    // Squelch logging-specific side-effects
                }
                if (isMainThread) {
                    // Main thread exception is fatal, must propagate to avoid unresponsive freeze states
                    defaultHandler?.uncaughtException(thread, throwable)
                } else {
                    // Background exception safely trapped/absorbed to safeguard window processes & input channels
                    android.util.Log.w("LyrPlayer_Crash", "Safely absorbed background exception to fully prevent process termination.")
                }
            }
            isExceptionHandlerRegistered = true
        }

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0C0C0E) // Premium deep slate charcoal
                ) {
                    MusicPlayerApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Self-Diagnostic logger tracking on app startup
    var lastCrashTrace by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            val trace = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val crashFile = java.io.File(context.filesDir, "crash_trace.txt")
                if (crashFile.exists()) {
                    val content = crashFile.readText()
                    if (content.isNotEmpty()) content else null
                } else null
            }
            if (trace != null) {
                lastCrashTrace = trace
            }
        } catch (e: Exception) {
            // Squelched
        }
    }
    
    // UI states from ViewModel
    val songList by viewModel.sortedSongs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    val parsedLyrics by viewModel.parsedLyrics.collectAsState()
    val currentLyricIndex by viewModel.currentLyricLineIndex.collectAsState()
    val isLoadingLyrics by viewModel.isLoadingLyrics.collectAsState()
    val lyricsError by viewModel.lyricsError.collectAsState()
    val loadStatus by viewModel.loadingStatus.collectAsState()

    // Library assistant states
    val duplicateArtists by viewModel.duplicateArtists.collectAsState()
    val duplicateSongs by viewModel.duplicateSongs.collectAsState()
    val currentSortOrder by viewModel.currentSortOrder.collectAsState()

    // Interactive custom tagging and editing states
    var isEditMode by remember { mutableStateOf(false) }
    val selectedSongs = remember { mutableStateListOf<Song>() }
    var editDialogSongs by remember { mutableStateOf<List<Song>?>(null) }
    var showLibraryAssistantDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showApkDownloadInstructionDialog by remember { mutableStateOf(false) }

    // Immersive distraction-free mode state
    var isImmersiveMode by remember { mutableStateOf(false) }
    var lyricsDisplayMode by remember { mutableStateOf("flow") } // "flow" or "book" (Zen booklet style)
    var bookFontSizeMultiplier by remember { mutableStateOf(1.0f) } // multiplier for customizable reading text size
    var showDownloadDialog by remember { mutableStateOf(false) }

    // Floating message state
    var notificationMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(notificationMessage) {
        if (notificationMessage != null) {
            kotlinx.coroutines.delay(3000)
            notificationMessage = null
        }
    }

    // Storage permission scanner launcher
    val storagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, storagePermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            viewModel.scanLocalAudioFiles()
            notificationMessage = "Storage access granted! Scanning libraries..."
        } else {
            notificationMessage = "Access denied. Displaying offline synthesizers."
        }
    }

    // System file picker to select multiple audio files and copy them internally
    val fileImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
            notificationMessage = "Importing files..."
        }
    }

    // Synchronize scrolling of lyrics when active lyric changes safely with count binding
    val lyricsListState = rememberLazyListState()
    val currentLyricsCount = parsedLyrics.size
    LaunchedEffect(currentLyricIndex, currentLyricsCount) {
        if (currentLyricIndex >= 0 && currentLyricIndex < currentLyricsCount) {
            try {
                // Animates to center the active lyrics line
                lyricsListState.animateScrollToItem(currentLyricIndex, scrollOffset = -250)
            } catch (e: Throwable) {
                android.util.Log.e("MainActivity", "Error during lyrics scrolling", e)
            }
        }
    }

    // Trigger toast notification when loading is running
    LaunchedEffect(loadStatus) {
        if (loadStatus.isNotEmpty()) {
            try {
                Toast.makeText(context.applicationContext, loadStatus, Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                android.util.Log.e("MainActivity", "Error showing toast", e)
            }
        }
    }

    // Animate background based on active immersion
    val animationTransition = updateTransition(targetState = isImmersiveMode, label = "immersive_mode_transition")
    
    val playerAlpha by animationTransition.animateFloat(
        transitionSpec = { spring(stiffness = Spring.StiffnessLow) },
        label = "player_content_alpha"
    ) { mode -> if (mode) 0.0f else 1.0f }

    val immersiveLyricsScale by animationTransition.animateFloat(
        transitionSpec = { spring(stiffness = Spring.StiffnessLow) },
        label = "lyrics_font_scale"
    ) { mode -> if (mode) 1.2f else 1.0f }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_root_scaffold"),
        containerColor = Color.Transparent, // Flow using luxury dark surface
        topBar = {
            if (!isImmersiveMode) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "LYRPLAYER",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color(0xFF2EE5B3) // Clean bright mint accent
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (hasPermission) {
                                viewModel.scanLocalAudioFiles()
                                notificationMessage = "Scanning storage for audio libraries..."
                            } else {
                                permissionLauncher.launch(storagePermission)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Scan Storage",
                                tint = Color.LightGray
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            fileImportLauncher.launch("audio/*")
                        }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Import Audio Files",
                                tint = Color(0xFF2EE5B3)
                            )
                        }
                        IconButton(onClick = {
                            showApkDownloadInstructionDialog = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.GetApp,
                                contentDescription = "Download APK Instructions",
                                tint = Color(0xFF2EE5B3)
                            )
                        }
                        IconButton(onClick = {
                            notificationMessage = "Pristine lossless gapless playback engine active."
                        }) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Engine Info",
                                tint = Color.LightGray
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color(0xFF0C0C0E)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // MAIN GRID: Normal Mode (Library & Media Panel) vs Immersive Mode (Fully Lyrics)
            if (!isImmersiveMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    // Quick Storage Permission Disclaimer if not granted
                    if (!hasPermission) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161619)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Storage Warn",
                                    tint = Color(0xFFFFB300),
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offline Mode Active",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Grant storage access to scan and play your personal FLAC files dynamically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                                Button(
                                    onClick = { permissionLauncher.launch(storagePermission) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Grant", color = Color(0xFF003828), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Elegant Compact Library Controls Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Library Section Title
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LOCAL AUDIO LIBRARY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                ),
                                color = Color.Gray
                            )
                            
                            // Show a small badge indicator if duplicate artists or duplicate songs exist
                            val totalDups = duplicateArtists.size + duplicateSongs.size
                            if (totalDups > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(8.dp)
                                        .background(Color(0xFF2EE5B3), CircleShape)
                                )
                            }
                        }

                        // Right: Toolbar Actions
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 0. Import Audio Files Button
                            IconButton(
                                onClick = { fileImportLauncher.launch("audio/*") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = "Import Audio Files",
                                    tint = Color(0xFF2EE5B3),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            // 1. Sort Button & Dropdown Menu
                            Box {
                                IconButton(
                                    onClick = { showSortMenu = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "Sort Library",
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    modifier = Modifier.background(Color(0xFF1E1E24))
                                ) {
                                    MainViewModel.SortOrder.values().forEach { order ->
                                        val displayStr = when (order) {
                                            MainViewModel.SortOrder.TITLE_ASC -> "Title (A-Z)"
                                            MainViewModel.SortOrder.TITLE_DESC -> "Title (Z-A)"
                                            MainViewModel.SortOrder.ARTIST_ASC -> "Artist (A-Z)"
                                            MainViewModel.SortOrder.ALBUM_ASC -> "Album (A-Z)"
                                            MainViewModel.SortOrder.YEAR_DESC -> "Year (New-Old)"
                                            MainViewModel.SortOrder.TRACK_NO -> "Track Number"
                                        }
                                        DropdownMenuItem(
                                            text = { Text(displayStr, color = Color.White, fontSize = 13.sp) },
                                            onClick = {
                                                viewModel.updateSortOrder(order)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // 2. Library Assistant Trigger
                            IconButton(
                                onClick = { showLibraryAssistantDialog = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = "Deduplication & Merger Assistant",
                                    tint = if (duplicateArtists.isNotEmpty() || duplicateSongs.isNotEmpty()) Color(0xFF2EE5B3) else Color.LightGray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 3. Edit Mode Toggle
                            TextButton(
                                onClick = {
                                    isEditMode = !isEditMode
                                    selectedSongs.clear()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = if (isEditMode) Color(0xFF2EE5B3) else Color.LightGray
                                )
                            ) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Default.Check else Icons.Default.Edit,
                                    contentDescription = "Edit Mode Toggle",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isEditMode) "Done" else "Edit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Batch Action Bar (Only shows when in Edit Mode and songs are selected)
                    AnimatedVisibility(
                        visible = isEditMode && selectedSongs.isNotEmpty(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2422)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedSongs.size} songs selected",
                                    color = Color(0xFF2EE5B3),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    onClick = {
                                        editDialogSongs = selectedSongs.toList()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Batch Edit",
                                        tint = Color(0xFF003828),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Batch Edit Metadata", color = Color(0xFF003828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Song List
                    if (songList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFF2EE5B3))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Compiling ambient gapless tracks...", color = Color.Gray)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxWidth()
                                .testTag("audio_library_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(songList) { index, song ->
                                val activeMatch = currentSong?.id == song.id
                                val isSelected = selectedSongs.any { it.id == song.id }
                                SongLibraryRow(
                                    song = song,
                                    isActive = activeMatch,
                                    isSelectionMode = isEditMode,
                                    isSelected = isSelected,
                                    onSelectedChange = { checked ->
                                        if (checked) {
                                            selectedSongs.add(song)
                                        } else {
                                            selectedSongs.removeAll { it.id == song.id }
                                        }
                                    },
                                    onEditClick = {
                                        editDialogSongs = listOf(song)
                                    },
                                    onPlayClick = {
                                        if (isEditMode) {
                                            if (isSelected) {
                                                selectedSongs.removeAll { it.id == song.id }
                                            } else {
                                                selectedSongs.add(song)
                                            }
                                        } else {
                                            viewModel.playAll(songList, index)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Media Control View Holder
                    Box(
                        modifier = Modifier
                            .weight(1.8f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(Color(0xFF121215))
                            .padding(16.dp)
                    ) {
                        val song = currentSong
                        if (song == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Select an offline track to start gapless listening.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val activeSong = song
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Cover Metadata Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Animated soundvisualizer block (saves cpu resources - canvas calculated)
                                    VinylCoverIndicator(isPlaying = isPlaying)

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeSong.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeSong.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.Gray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        // Quality attributes bubble
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Color(0xFF1E1E24), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (activeSong.filePath.endsWith(".wav", true)) "LOSSLESS" else "HI-RES",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF2EE5B3)
                                                )
                                            }
                                            Text(
                                                text = "${activeSong.bitRate} kbps / ${activeSong.sampleRate / 1000}kHz",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray
                                            )
                                        }
                                    }

                                    // Distraction free full screen button
                                    IconButton(
                                        onClick = { isImmersiveMode = true },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF1A1A22))
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Launch,
                                            contentDescription = "Enter Immersive View",
                                            tint = Color(0xFF2EE5B3)
                                        )
                                    }
                                }

                                // Interactive Slider Progress
                                val duration = if (activeSong.durationMs > 0) activeSong.durationMs else 1L
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Slider(
                                        value = playbackProgress.toFloat().coerceIn(0f, duration.toFloat()),
                                        onValueChange = { viewModel.seekTo(it.toLong()) },
                                        valueRange = 0f..duration.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color(0xFF2EE5B3),
                                            activeTrackColor = Color(0xFF2EE5B3),
                                            inactiveTrackColor = Color(0xFF2A2A2F)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("playback_seek_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = formatProgressMs(playbackProgress),
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = formatProgressMs(activeSong.durationMs),
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }

                                // Controls Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.previous() },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = "Previous Track",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2EE5B3))
                                            .clickable { viewModel.togglePlayPause() }
                                            .testTag("play_pause_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play Pause",
                                            tint = Color(0xFF003828),
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    IconButton(
                                        onClick = { viewModel.next() },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "Next Track",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // IMMERSIVE DISTRACTION-FREE LYRICS CANVAS
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF08080A)) // Ink-like backdrop
                ) {
                    val activeSong = currentSong
                    if (activeSong == null) {
                        isImmersiveMode = false
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top Bar of distractionless Canvas
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = activeSong.title.uppercase(),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 2.sp,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = activeSong.artist,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.Gray
                                    )
                                }

                                // Interactive controls inside distraction-free corner
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (activeSong.lyrics == null) {
                                        Button(
                                            onClick = { viewModel.fetchLyricsForCurrentSong() },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E24)),
                                            enabled = !isLoadingLyrics,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            if (isLoadingLyrics) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color(0xFF2EE5B3))
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = "Fetch Lyrics",
                                                    tint = Color(0xFF2EE5B3),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Get Lyrics", color = Color.LightGray, fontSize = 11.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }

                                    // Close Full-Screen view
                                    IconButton(
                                        onClick = { isImmersiveMode = false },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF161619))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Exit distraction-free view",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Distraction-Free Formatting & Export Toolbar Action Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left: Flow vs Zen booklet selection
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF101014))
                                        .padding(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (lyricsDisplayMode == "flow") Color(0xFF1E1E24) else Color.Transparent)
                                            .clickable { lyricsDisplayMode = "flow" }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = if (lyricsDisplayMode == "flow") Color(0xFF2EE5B3) else Color.Gray,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Flow",
                                                color = if (lyricsDisplayMode == "flow") Color.White else Color.Gray,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (lyricsDisplayMode == "book") Color(0xFF1E1E24) else Color.Transparent)
                                            .clickable { lyricsDisplayMode = "book" }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.MenuBook,
                                                contentDescription = null,
                                                tint = if (lyricsDisplayMode == "book") Color(0xFF2EE5B3) else Color.Gray,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Booklet",
                                                color = if (lyricsDisplayMode == "book") Color.White else Color.Gray,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Right: Dynamic formatting actions & save hub
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1. Zoom/Text scale adjust multiplier
                                    IconButton(
                                        onClick = {
                                            bookFontSizeMultiplier = when (bookFontSizeMultiplier) {
                                                1.0f -> 1.25f
                                                1.25f -> 1.50f
                                                else -> 1.0f
                                            }
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF101014))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FormatSize,
                                            contentDescription = "Text Size Scale",
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    // 2. Clipboard action
                                    IconButton(
                                        onClick = {
                                            val fullText = parsedLyrics.joinToString("\n") { it.text }
                                            if (fullText.isNotEmpty()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                val clip = android.content.ClipData.newPlainText("Lyrics", fullText)
                                                clipboard.setPrimaryClip(clip)
                                                notificationMessage = "Full lyrics copied to clipboard!"
                                            }
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF101014))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Lyrics Text",
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }

                                    // 3. Download lyrics option
                                    IconButton(
                                        onClick = { showDownloadDialog = true },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF101014))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download Lyrics Booklet",
                                            tint = Color(0xFF2EE5B3),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Scrollable Immersion Scrolling list
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("immersive_lyrics_container")
                            ) {
                                if (parsedLyrics.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = lyricsError ?: "No Lyrics Synced offline.",
                                                color = Color.Gray,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            if (lyricsError == null && !isLoadingLyrics) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Button(
                                                    onClick = { viewModel.fetchLyricsForCurrentSong() },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = "Fetch",
                                                        tint = Color(0xFF003828)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Fetch Synced Lyrics via AI", color = Color(0xFF003828))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    if (lyricsDisplayMode == "flow") {
                                        LazyColumn(
                                            state = lyricsListState,
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(vertical = 120.dp), // centers lists beautifully
                                            verticalArrangement = Arrangement.spacedBy(28.dp)
                                        ) {
                                            itemsIndexed(parsedLyrics) { index, lyricLine ->
                                                val isActiveLine = index == currentLyricIndex
                                                val alphaVal by animateFloatAsState(
                                                    targetValue = if (isActiveLine) 1.0f else 0.28f,
                                                    animationSpec = tween(durationMillis = 350)
                                                )
                                                
                                                // Lyric row spacing
                                                Text(
                                                    text = lyricLine.text,
                                                    fontSize = if (isActiveLine) (24 * immersiveLyricsScale).sp else 19.sp,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        lineHeight = 32.sp,
                                                        fontFamily = FontFamily.SansSerif,
                                                        fontWeight = if (isActiveLine) FontWeight.ExtraBold else FontWeight.Medium
                                                    ),
                                                    color = if (isActiveLine) Color(0xFF2EE5B3) else Color.White,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .graphicsLayer(alpha = alphaVal)
                                                        .clickable { 
                                                            // Tap line to jump to timing instant! Extreme convenience!
                                                            viewModel.seekTo(lyricLine.timeMs)
                                                        }
                                                        .padding(vertical = 4.dp),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    } else {
                                        // ZEN BOOKLET MODE: distraction-free prose reader view with stationary highlighting
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            itemsIndexed(parsedLyrics) { index, lyricLine ->
                                                val isActiveLine = index == currentLyricIndex
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isActiveLine) Color(0xFF101413) else Color.Transparent)
                                                        .clickable { viewModel.seekTo(lyricLine.timeMs) }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Minimalist focus dot indicator
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isActiveLine) Color(0xFF2EE5B3) else Color.Transparent)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = lyricLine.text,
                                                        fontSize = (16 * bookFontSizeMultiplier).sp,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            lineHeight = (24 * bookFontSizeMultiplier).sp,
                                                            fontFamily = FontFamily.SansSerif,
                                                            fontWeight = if (isActiveLine) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = if (isActiveLine) Color(0xFF2EE5B3) else Color.White.copy(alpha = 0.7f),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Subtlest Immersive Foot Controls
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF161619))
                                        .clickable { viewModel.previous() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Prev",
                                        tint = Color.LightGray
                                    )
                                }

                                Spacer(modifier = Modifier.width(28.dp))

                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2EE5B3))
                                        .clickable { viewModel.togglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color(0xFF003828),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(28.dp))

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF161619))
                                        .clickable { viewModel.next() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next",
                                        tint = Color.LightGray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Beautiful Alert Overlay Notification (non blocking, matches slate aesthetic)
            AnimatedVisibility(
                visible = notificationMessage != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            ) {
                Card(
                    colors = CardColors(
                        containerColor = Color(0xFF1E1E24),
                        contentColor = Color.White,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflineBolt,
                            contentDescription = "Offline Flash icon",
                            tint = Color(0xFF2EE5B3),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = notificationMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Metadata overlay dialogs
            editDialogSongs?.let { songs ->
                com.example.ui.MetadataEditDialog(
                    songsToEdit = songs,
                    onDismiss = {
                        editDialogSongs = null
                        selectedSongs.clear()
                        isEditMode = false
                    },
                    onSaveSingle = { song, t, a, al, tn, y, g, l ->
                        viewModel.updateSongMetadata(song, t, a, al, tn, y, g, l)
                        notificationMessage = "Successfully saved single song metadata to file."
                    },
                    onSaveBatch = { list, a, al, y, g ->
                        viewModel.batchUpdateSongMetadata(list, a, al, y, g)
                        notificationMessage = "Successfully updated batch files metadata tags."
                    }
                )
            }

            if (showLibraryAssistantDialog) {
                com.example.ui.LibraryAssistantDialog(
                    duplicateArtists = duplicateArtists,
                    duplicateSongs = duplicateSongs,
                    onDismiss = { showLibraryAssistantDialog = false },
                    onMergeArtists = { variations, canonical ->
                        viewModel.mergeArtists(variations, canonical)
                        notificationMessage = "Successfully merged selected artist variations!"
                    },
                    onMergeDuplicateSongs = { list, keep ->
                        viewModel.mergeDuplicateSongs(list, keep)
                        notificationMessage = "Successfully resolved duplicates. Library consolidated."
                    }
                )
            }

            if (showApkDownloadInstructionDialog) {
                AlertDialog(
                    onDismissRequest = { showApkDownloadInstructionDialog = false },
                    containerColor = Color(0xFF121215),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GetApp,
                                contentDescription = "Download APK",
                                tint = Color(0xFF2EE5B3),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Get Android APK",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "To run LyrPlayer as a fully standalone app on your real Android mobile phone or tablet, you can generate and download the installer (.apk) directly from AI Studio:",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                            
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("1️⃣  Open the project tools menu in the upper-right corner of Google AI Studio.", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("2️⃣  Select the \"Generate APK\" or \"Export ZIP\" action.", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("3️⃣  Once compiled, download the installer directly or share the package with your device.", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            
                            Text(
                                text = "LyrPlayer is ultra-lightweight (no internet or cloud servers required) and will run immediately as a high-fidelity offline system on any Android device.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                            onClick = { showApkDownloadInstructionDialog = false }
                        ) {
                            Text("Done", color = Color(0xFF003828), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Lyrics Download & Sharing Hub Dialog
            if (showDownloadDialog && currentSong != null) {
                val song = currentSong!!
                AlertDialog(
                    onDismissRequest = { showDownloadDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color(0xFF2EE5B3),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Lyrics Download Hub",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Download the high-fidelity lyrics booklet for \"${song.title}\" directly to your device storage or share it.",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            // Option 1: TXT format (Plain copy, clean verses)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showDownloadDialog = false
                                        downloadAndExportLyrics(
                                            context = context,
                                            song = song,
                                            exportType = "TXT",
                                            onSuccess = { msg -> notificationMessage = msg },
                                            onFailure = { err -> notificationMessage = err }
                                        )
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141416)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = Color(0xFF2EE5B3),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Plain Text Booklet (.TXT)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Ideal for offline reading or printing without timestamps.",
                                            color = Color.Gray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            // Option 2: LRC Format (Synchronized Timecodes)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showDownloadDialog = false
                                        downloadAndExportLyrics(
                                            context = context,
                                            song = song,
                                            exportType = "LRC",
                                            onSuccess = { msg -> notificationMessage = msg },
                                            onFailure = { err -> notificationMessage = err }
                                        )
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141416)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = Color(0xFF2EE5B3),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Synced Timestamps (.LRC)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Includes synchronized clock tags for standard audio players.",
                                            color = Color.Gray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showDownloadDialog = false }) {
                            Text("Cancel", color = Color(0xFF2EE5B3), fontWeight = FontWeight.Bold)
                        }
                    },
                    containerColor = Color(0xFF121215),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            lastCrashTrace?.let { trace ->
                AlertDialog(
                    onDismissRequest = { lastCrashTrace = null },
                    containerColor = Color(0xFF121215),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = "Crash Diagnostic",
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Uncaught Exception Detected",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "LyrPlayer caught a critical exception during your last session. View trace logs below to optimize execution stability:",
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .background(Color(0xFF1E1E24), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                LazyColumn {
                                    item {
                                        Text(
                                            text = trace,
                                            color = Color(0xFFFF5252),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                            onClick = {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    try {
                                        val crashFile = java.io.File(context.filesDir, "crash_trace.txt")
                                        if (crashFile.exists()) {
                                            crashFile.delete()
                                        }
                                    } catch (e: Exception) {
                                        // Squelched
                                    }
                                }
                                lastCrashTrace = null
                            }
                        ) {
                            Text("Clear & Close", color = Color(0xFF003828), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { lastCrashTrace = null }
                        ) {
                            Text("Dismiss", color = Color.LightGray)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SongLibraryRow(
    song: Song,
    isActive: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectedChange: (Boolean) -> Unit = {},
    onEditClick: () -> Unit = {},
    onPlayClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlayClick() }
            .testTag("song_row_${song.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF1E2824) else Color(0xFF121215)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Optional Selection Checkbox when in bulk select / edit mode
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = onSelectedChange,
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2EE5B3)),
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            // Circle Music Icon Indicator
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isActive) Color(0xFF2EE5B3) else Color(0xFF222227)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Default.PlayArrow else Icons.Default.MusicNote,
                    contentDescription = "Song Status",
                    tint = if (isActive) Color(0xFF003828) else Color.LightGray
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isActive) Color(0xFF2EE5B3) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Build robust display containing Artist, Album, Year and Track No.
                val metaDetails = buildString {
                    append(song.artist)
                    if (!song.album.isNullOrEmpty()) {
                        append(" • ")
                        append(song.album)
                    }
                    if (!song.year.isNullOrEmpty()) {
                        append(" (")
                        append(song.year)
                        append(")")
                    }
                    if (!song.trackNumber.isNullOrEmpty()) {
                        append(" [#")
                        append(song.trackNumber)
                        append("]")
                    }
                }
                Text(
                    text = metaDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Single Metadata custom tagging trigger (Only show when NOT in bulk edit mode to maintain clean spacing)
            if (!isSelectionMode) {
                IconButton(
                    onClick = { onEditClick() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Metadata tag",
                        tint = Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatProgressMs(song.durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
                Text(
                    text = if (song.filePath.endsWith(".wav", true)) "WAV" else "FLAC",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun VinylCoverIndicator(isPlaying: Boolean) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E1E24)),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying) {
            AnimatingVisualizer()
        } else {
            Icon(
                imageVector = Icons.Default.MusicVideo,
                contentDescription = "Idle Cover",
                tint = Color.Gray,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun AnimatingVisualizer() {
    val infiniteTransition = rememberInfiniteTransition(label = "music_visualizer")
    
    // Pulse animation runs ONLY when active
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
    ) {
        val barCount = 4
        val barWidth = 4.dp.toPx()
        val gap = 4.dp.toPx()
        val totalWidth = (barCount * barWidth) + ((barCount - 1) * gap)
        val startX = (size.width - totalWidth) / 2

        for (i in 0 until barCount) {
            val progressMod = (System.currentTimeMillis() + i * 200) % 800
            val factor = sin((progressMod / 800f) * Math.PI).toFloat()
            val barHeight = (size.height * 0.5f) * factor + 5.dp.toPx()
            
            val x = startX + i * (barWidth + gap)
            val y = size.height - barHeight - (size.height * 0.25f)
            
            drawRect(
                color = Color(0xFF2EE5B3),
                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
            )
        }
    }
}

/**
 * Format milliseconds into standard music format like "00:08"
 */
fun formatProgressMs(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}

/**
 * Re-formats, compiles, saves and triggers external sharing options for lyrics seamlessly.
 */
fun downloadAndExportLyrics(
    context: Context,
    song: Song,
    exportType: String,
    onSuccess: (String) -> Unit,
    onFailure: (String) -> Unit
) {
    try {
        val extension = when (exportType) {
            "LRC" -> "lrc"
            else -> "txt"
        }
        val fileContent = if (exportType == "LRC") {
            song.lyrics ?: ""
        } else {
            val raw = song.lyrics ?: ""
            val lines = raw.split("\n")
            val regex = Regex("\\[\\d{2}:\\d{2}\\.\\d{2}](.*)")
            lines.map { line ->
                val match = regex.find(line)
                if (match != null) match.groupValues[1].trim() else line.trim()
            }.filter { it.isNotEmpty() }.joinToString("\n")
        }

        val safeTitle = song.title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val safeArtist = song.artist.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val fileName = "$safeTitle - $safeArtist Lyrics.$extension"

        // 1. Write file to device's public Downloads directory
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        var isSaved = false
        var statusMsg = ""
        
        if (downloadsDir != null) {
            try {
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                val targetFile = File(downloadsDir, fileName)
                targetFile.writeText(fileContent)
                isSaved = true
                statusMsg = "Lyrics saved to device Downloads directory!"
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed writing to public Downloads folder", e)
            }
        }

        if (!isSaved) {
            val appDownloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val backupFile = File(appDownloadsDir, fileName)
            backupFile.writeText(fileContent)
            statusMsg = "Saved to application external downloads: ${backupFile.name}"
        }

        // 2. Launch universal Android Share Sheet
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$safeTitle - $safeArtist Lyrics")
            putExtra(Intent.EXTRA_TEXT, fileContent)
        }
        val chooser = Intent.createChooser(sendIntent, "Export & Share Lyrics Booklet")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)

        onSuccess(statusMsg)
    } catch (e: Exception) {
        Log.e("MainActivity", "Lyric exporting crashed", e)
        onFailure("Failed downloading: ${e.localizedMessage}")
    }
}
