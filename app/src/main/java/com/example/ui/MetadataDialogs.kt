package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Song

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MetadataEditDialog(
    songsToEdit: List<Song>,
    onDismiss: () -> Unit,
    onSaveSingle: (Song, String, String, String, String?, String?, String?, String?) -> Unit,
    onSaveBatch: (List<Song>, String?, String?, String?, String?) -> Unit
) {
    val isBatch = songsToEdit.size > 1
    val singleSong = songsToEdit.firstOrNull()

    // Title / Core tags fields
    var title by remember { mutableStateOf(singleSong?.title ?: "") }
    var artist by remember { mutableStateOf(if (isBatch) "" else (singleSong?.artist ?: "")) }
    var album by remember { mutableStateOf(if (isBatch) "" else (singleSong?.album ?: "")) }
    var trackNumber by remember { mutableStateOf(if (isBatch) "" else (singleSong?.trackNumber ?: "")) }
    var year by remember { mutableStateOf(if (isBatch) "" else (singleSong?.year ?: "")) }
    var genre by remember { mutableStateOf(if (isBatch) "" else (singleSong?.genre ?: "")) }
    var lyrics by remember { mutableStateOf(if (isBatch) "" else (singleSong?.lyrics ?: "")) }

    // Batch field locks to ensure users can select exactly which fields are applied in bulk!
    var bArtistCheck by remember { mutableStateOf(false) }
    var bAlbumCheck by remember { mutableStateOf(false) }
    var bYearCheck by remember { mutableStateOf(false) }
    var bGenreCheck by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121215)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Tags",
                        tint = Color(0xFF2EE5B3),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = if (isBatch) "Batch Edit Songs (${songsToEdit.size})" else "Edit Song Metadata",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (isBatch) {
                    Text(
                        text = "Use the checkboxes to apply only selected tags to all ${songsToEdit.size} music files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }

                // Title (Single Editable Only)
                if (!isBatch) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedBorderColor = Color(0xFF2EE5B3),
                            unfocusedBorderColor = Color.DarkGray
                        )
                    )
                }

                // Artist
                Column {
                    if (isBatch) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bArtistCheck,
                                onCheckedChange = { bArtistCheck = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2EE5B3))
                            )
                            Text("Update Artist name in bulk", color = Color.White, fontSize = 13.sp)
                        }
                    }
                    if (!isBatch || bArtistCheck) {
                        OutlinedTextField(
                            value = artist,
                            onValueChange = { artist = it },
                            label = { Text("Artist", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedBorderColor = Color(0xFF2EE5B3),
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }
                }

                // Album
                Column {
                    if (isBatch) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bAlbumCheck,
                                onCheckedChange = { bAlbumCheck = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2EE5B3))
                            )
                            Text("Update Album in bulk", color = Color.White, fontSize = 13.sp)
                        }
                    }
                    if (!isBatch || bAlbumCheck) {
                        OutlinedTextField(
                            value = album,
                            onValueChange = { album = it },
                            label = { Text("Album", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedBorderColor = Color(0xFF2EE5B3),
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }
                }

                // Track Number (Single Only)
                if (!isBatch) {
                    OutlinedTextField(
                        value = trackNumber,
                        onValueChange = { trackNumber = it },
                        label = { Text("Track Number", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedBorderColor = Color(0xFF2EE5B3),
                            unfocusedBorderColor = Color.DarkGray
                        )
                    )
                }

                // Year
                Column {
                    if (isBatch) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bYearCheck,
                                onCheckedChange = { bYearCheck = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2EE5B3))
                            )
                            Text("Update Year in bulk", color = Color.White, fontSize = 13.sp)
                        }
                    }
                    if (!isBatch || bYearCheck) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it },
                            label = { Text("Year (e.g., 2026)", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedBorderColor = Color(0xFF2EE5B3),
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }
                }

                // Genre
                Column {
                    if (isBatch) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bGenreCheck,
                                onCheckedChange = { bGenreCheck = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2EE5B3))
                            )
                            Text("Update Genre in bulk", color = Color.White, fontSize = 13.sp)
                        }
                    }
                    if (!isBatch || bGenreCheck) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedBorderColor = Color(0xFF2EE5B3),
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }
                }

                // Lyrics (Single Option Only)
                if (!isBatch) {
                    OutlinedTextField(
                        value = lyrics,
                        onValueChange = { lyrics = it },
                        label = { Text("Lyrics (Plain lyrics or LRC tags)", color = Color.Gray) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedBorderColor = Color(0xFF2EE5B3),
                            unfocusedBorderColor = Color.DarkGray
                        ),
                        maxLines = 10
                    )
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.LightGray)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                        onClick = {
                            if (isBatch) {
                                onSaveBatch(
                                    songsToEdit,
                                    if (bArtistCheck) artist else null,
                                    if (bAlbumCheck) album else null,
                                    if (bYearCheck) year else null,
                                    if (bGenreCheck) genre else null
                                )
                            } else {
                                if (singleSong != null) {
                                    onSaveSingle(
                                        singleSong,
                                        title,
                                        artist,
                                        album,
                                        trackNumber.takeIf { it.isNotEmpty() },
                                        year.takeIf { it.isNotEmpty() },
                                        genre.takeIf { it.isNotEmpty() },
                                        lyrics.takeIf { it.isNotEmpty() }
                                    )
                                }
                            }
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = "Save Direct to File",
                            color = Color(0xFF003828),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryAssistantDialog(
    duplicateArtists: List<com.example.ui.MainViewModel.ArtistGroup>,
    duplicateSongs: List<com.example.ui.MainViewModel.SongDuplicateGroup>,
    onDismiss: () -> Unit,
    onMergeArtists: (List<String>, String) -> Unit,
    onMergeDuplicateSongs: (List<Song>, Song) -> Unit
) {
    var activeTab by remember { mutableStateOf(0) }
    
    // Merge targets
    var confirmMergeArtistGroup by remember { mutableStateOf<com.example.ui.MainViewModel.ArtistGroup?>(null) }
    var confirmMergeSongGroup by remember { mutableStateOf<com.example.ui.MainViewModel.SongDuplicateGroup?>(null) }
    var targetArtistSelected by remember { mutableStateOf("") }
    var targetSongSelected by remember { mutableStateOf<Song?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(550.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C0C0E)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Assistant",
                        tint = Color(0xFF2EE5B3),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "Library Deduplication Assistant",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Tab Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF161619))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (activeTab == 0) Color(0xFF27272F) else Color.Transparent)
                            .clickable { activeTab = 0 }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Duplicate Artists (${duplicateArtists.size})",
                            color = if (activeTab == 0) Color(0xFF2EE5B3) else Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (activeTab == 1) Color(0xFF27272F) else Color.Transparent)
                            .clickable { activeTab = 1 }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Duplicate Songs (${duplicateSongs.size})",
                            color = if (activeTab == 1) Color(0xFF2EE5B3) else Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (activeTab == 0) {
                        // Duplicate Artists
                        if (duplicateArtists.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CloudDone, contentDescription = "Clean", tint = Color.Gray, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No duplicate artist variations found!", color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(duplicateArtists) { group ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161619)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Canonical: ${group.canonicalName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Variations: ${group.variations.joinToString(", ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${group.songs.size} songs affected",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF2EE5B3)
                                                )
                                                Button(
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272F)),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                    onClick = {
                                                        confirmMergeArtistGroup = group
                                                        targetArtistSelected = group.canonicalName
                                                    }
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = "Merge", tint = Color(0xFF2EE5B3), modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Merge...", color = Color.White, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Duplicate Songs
                        if (duplicateSongs.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CloudDone, contentDescription = "Clean", tint = Color.Gray, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No duplicate active songs detected!", color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(duplicateSongs) { group ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161619)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Title: ${group.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Found ${group.songs.size} total copies across paths",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                Button(
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272F)),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                    onClick = {
                                                        confirmMergeSongGroup = group
                                                        targetSongSelected = group.songs.firstOrNull()
                                                    }
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = "Merge Copies", tint = Color(0xFF2EE5B3), modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Deduplicate...", color = Color.White, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Footer Cancel
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss", color = Color.LightGray)
                    }
                }
            }
        }
    }

    // Confirmation overlays for Artist Merge
    confirmMergeArtistGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { confirmMergeArtistGroup = null },
            containerColor = Color(0xFF1E1E24),
            title = {
                Text("Confirm Artist Merge", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "This will merge all variations below into selected target. All files' embedded tag metadata will be physically rewritten directly.",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select canonical name:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    group.variations.forEach { variant ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { targetArtistSelected = variant }
                                .padding(vertical = 6.dp)
                        ) {
                            RadioButton(
                                selected = targetArtistSelected == variant,
                                onClick = { targetArtistSelected = variant },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2EE5B3))
                            )
                            Text(variant, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EE5B3)),
                    onClick = {
                        onMergeArtists(group.variations, targetArtistSelected)
                        confirmMergeArtistGroup = null
                    }
                ) {
                    Text("Merge Now", color = Color(0xFF003828), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmMergeArtistGroup = null }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }

    // Confirmation overlays for Song Deduplicate
    confirmMergeSongGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { confirmMergeSongGroup = null },
            containerColor = Color(0xFF1E1E24),
            title = {
                Text("Deduplicate Music Catalog", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "Multiple records for \"${group.title}\" will be resolved. Select the primary song definition you wish to keep in your library repository. Extra entries will be cleaned.",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select copy to preserve:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    group.songs.forEach { song ->
                        val isWav = song.filePath.endsWith(".wav", true)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { targetSongSelected = song }
                                .padding(vertical = 6.dp)
                        ) {
                            RadioButton(
                                selected = targetSongSelected?.id == song.id,
                                onClick = { targetSongSelected = song },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2EE5B3))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${song.artist} - ${song.album}", color = Color.White, fontSize = 13.sp)
                                Text(
                                    text = "${if (isWav) "WAV" else "FLAC"} • ${song.filePath.substringAfterLast("/")}",
                                    color = Color.Gray,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                        val toKeep = targetSongSelected
                        if (toKeep != null) {
                            onMergeDuplicateSongs(group.songs, toKeep)
                        }
                        confirmMergeSongGroup = null
                    }
                ) {
                    Text("Clean Duplicate", color = Color(0xFF003828), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmMergeSongGroup = null }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }
}
