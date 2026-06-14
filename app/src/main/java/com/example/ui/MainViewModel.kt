package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.api.LyricsService
import com.example.audio.PlaybackManager
import com.example.audio.WavGenerator
import com.example.data.AppDatabase
import com.example.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class LyricLine(val timeMs: Long, val text: String)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "MainViewModel"

    // Initialize Room Database
    private val db = Room.databaseBuilder(
        application.applicationContext,
        AppDatabase::class.java, "lyrplayer-database"
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    private val songDao = db.songDao()

    // Initialize Playback Manager
    val playbackManager = PlaybackManager(application.applicationContext)

    // Exposed lists and status flows
    val allSongs: StateFlow<List<Song>> = songDao.getAllSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentSong: StateFlow<Song?> = playbackManager.currentSong
    val isPlaying: StateFlow<Boolean> = playbackManager.isPlaying
    val playbackProgress: StateFlow<Long> = playbackManager.playbackProgress

    private val _parsedLyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val parsedLyrics = _parsedLyrics.asStateFlow()

    private val _currentLyricLineIndex = MutableStateFlow(-1)
    val currentLyricLineIndex = _currentLyricLineIndex.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics = _isLoadingLyrics.asStateFlow()

    private val _lyricsError = MutableStateFlow<String?>(null)
    val lyricsError = _lyricsError.asStateFlow()

    private val _loadingStatus = MutableStateFlow("")
    val loadingStatus = _loadingStatus.asStateFlow()

    init {
        // Automatically check/seed high-resolution demo tracks on first launch
        viewModelScope.launch {
            seedDemoTracksIfEmpty()
        }

        // Keep lyrics sync up to date when the active song or playback progress changes
        viewModelScope.launch {
            combine(currentSong, playbackProgress) { song, progress ->
                Pair(song, progress)
            }.collect { (song, progress) ->
                updateActiveLyricIndex(progress)
            }
        }

        // Fast re-parse lyrics when the active song changes
        viewModelScope.launch {
            currentSong.collect { song ->
                if (song != null) {
                    _lyricsError.value = null
                    if (song.lyrics != null) {
                        _parsedLyrics.value = parseLyricsText(song.lyrics)
                    } else {
                        // Standard preloaded demo tracks have embedded lyrics
                        _parsedLyrics.value = emptyList()
                    }
                } else {
                    _parsedLyrics.value = emptyList()
                    _currentLyricLineIndex.value = -1
                }
            }
        }
    }

    /**
     * Seeds pristine local wav songs to ensure gapless playback and library managers work immediately offline.
     */
    private suspend fun seedDemoTracksIfEmpty() = withContext(Dispatchers.IO) {
        val songCount = songDao.getSongCount()
        if (songCount > 0) return@withContext // Library already populated

        _loadingStatus.value = "Seeding high-res lossless demo library..."
        try {
            val musicDir = File(getApplication<Application>().filesDir, "Music").apply { mkdirs() }
            
            val demoSongs = listOf(
                Triple("Luna Breeze", "Astraea", "Space Ambient I"),
                Triple("Zen Echo", "Yuki", "Mindfulness Zen VII"),
                Triple("Solitude", "Nero", "Midnight Melancholia")
            )

            val parsedDemoTracks = mutableListOf<Song>()
            
            // Generate tracks with distinct wave tones
            demoSongs.forEachIndexed { index, (title, artist, album) ->
                val songFile = File(musicDir, "${title.lowercase().replace(" ", "_")}.wav")
                
                // Synthesize file (8 seconds duration for snappy, obvious proof of gapless playback transitions!)
                val success = when (index) {
                    0 -> WavGenerator.generateSynthesizedWav(songFile, 293.66, 329.63, 8.0) // D4 + E4 chords
                    1 -> WavGenerator.generateSynthesizedWav(songFile, 392.00, 440.00, 8.0) // G4 + A4 chords
                    else -> WavGenerator.generateSynthesizedWav(songFile, 196.00, 220.00, 8.0) // G3 + A3 chords
                }

                if (success) {
                    val embeddedLyrics = when (index) {
                        0 -> """
                            [00:00.00] In the quiet of the night,
                            [00:02.00] Luna breeze is holding tight...
                            [00:04.00] Echoes of a distant star,
                            [00:06.00] Safe and peaceful where we are.
                        """.trimIndent()
                        1 -> """
                            [00:00.00] Breathe in light, let it go,
                            [00:02.00] Feel the silent inner glow...
                            [00:04.00] Zen is speaking soft and clear,
                            [00:06.00] Joy is present, calm is here.
                        """.trimIndent()
                        else -> """
                            [00:00.00] Shadows dance upon the wall,
                            [00:02.00] Peace is gathered in the fall...
                            [00:04.00] Lost inside this cozy state,
                            [00:06.00] Solitude will navigate.
                        """.trimIndent()
                    }

                    val trackNum = (index + 1).toString()
                    val yr = "2026"
                    val gen = "Ambient"

                    // Physically write tags inside file first!
                    com.example.audio.AudioFileTagger.writeTags(
                        file = songFile,
                        title = title,
                        artist = artist,
                        album = album,
                        trackNumber = trackNum,
                        year = yr,
                        genre = gen,
                        lyrics = embeddedLyrics
                    )

                    parsedDemoTracks.add(
                        Song(
                            title = title,
                            artist = artist,
                            album = album,
                            filePath = songFile.absolutePath,
                            durationMs = 8000,
                            bitRate = 1411, // Standard CD Quality Red Book kbps
                            isDemo = true,
                            lyrics = embeddedLyrics,
                            trackNumber = trackNum,
                            year = yr,
                            genre = gen
                        )
                    )
                }
            }

            if (parsedDemoTracks.isNotEmpty()) {
                songDao.insertSongs(parsedDemoTracks)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed seeding demo library", e)
        } finally {
            _loadingStatus.value = ""
        }
    }

    /**
     * Scans local files inside standard external and internal directories to build library database.
     */
    fun scanLocalAudioFiles() {
        viewModelScope.launch {
            _loadingStatus.value = "Scanning storage for local music..."
            withContext(Dispatchers.IO) {
                try {
                    val scannableFolders = mutableListOf<File>()
                    
                    // Internal Files Music Directory
                    scannableFolders.add(File(getApplication<Application>().filesDir, "Music"))
                    
                    // Public Music Directory (Device Storage)
                    val publicMusic = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                    if (publicMusic != null && publicMusic.exists()) {
                        scannableFolders.add(publicMusic)
                    }
                    
                    val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (publicDownloads != null && publicDownloads.exists()) {
                        scannableFolders.add(publicDownloads)
                    }

                    val foundSongs = mutableListOf<Song>()
                    
                    scannableFolders.forEach { folder ->
                        folder.walkTopDown().forEach { file ->
                            if (file.isFile && (file.extension.equals("flac", true) || 
                                                file.extension.equals("wav", true) || 
                                                file.extension.equals("mp3", true))) {
                                
                                // Check if this file already exists in database
                                // Simple path check suffices
                                val matches = foundSongs.any { it.filePath == file.absolutePath }
                                if (!matches) {
                                    // Try extracting physically embedded custom tag metadata first
                                    val embeddedTags = com.example.audio.AudioFileTagger.readTags(file)
                                    
                                    val title = embeddedTags?.title ?: (file.nameWithoutExtension.split("-").lastOrNull()?.trim() ?: file.nameWithoutExtension)
                                    val artist = embeddedTags?.artist ?: (file.nameWithoutExtension.split("-").firstOrNull()?.trim() ?: "Unknown Artist")
                                    val album = embeddedTags?.album ?: "Local Library"
                                    val trackNumber = embeddedTags?.trackNumber
                                    val year = embeddedTags?.year
                                    val genre = embeddedTags?.genre
                                    val lyrics = embeddedTags?.lyrics
                                    
                                    foundSongs.add(
                                        Song(
                                            title = title,
                                            artist = artist,
                                            album = album,
                                            filePath = file.absolutePath,
                                            durationMs = 180000, // 3 mins estimated if audio player handles timeline dynamically
                                            bitRate = if (file.extension.equals("flac", true)) 850 else 1411,
                                            isDemo = false,
                                            lyrics = lyrics,
                                            trackNumber = trackNumber,
                                            year = year,
                                            genre = genre
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (foundSongs.isNotEmpty()) {
                        songDao.insertSongs(foundSongs)
                    }

                } catch (e: Exception) {
                    Log.e(TAG, "Storage scan error", e)
                }
            }
            _loadingStatus.value = ""
        }
    }

    /**
     * Fetches, formats and stores synchronized lyrics dynamically using Gemini 3.5 Flash API!
     */
    fun fetchLyricsForCurrentSong() {
        val song = currentSong.value ?: return
        _isLoadingLyrics.value = true
        _lyricsError.value = null
        
        viewModelScope.launch {
            val result = LyricsService.fetchAndFormatLyrics(song.title, song.artist)
            _isLoadingLyrics.value = false
            
            result.fold(
                onSuccess = { lyricText ->
                    val updatedSong = song.copy(lyrics = lyricText)
                    withContext(Dispatchers.IO) {
                        songDao.updateSong(updatedSong)
                    }
                    _parsedLyrics.value = parseLyricsText(lyricText)
                },
                onFailure = { error ->
                    _lyricsError.value = error.message ?: "Failed retrieving lyrics from Gemini."
                }
            )
        }
    }

    /**
     * Updates the highlighted lyric line index based on playback progress.
     */
    private fun updateActiveLyricIndex(progressMs: Long) {
        val lines = _parsedLyrics.value
        if (lines.isEmpty()) {
            _currentLyricLineIndex.value = -1
            return
        }

        var activeIndex = -1
        for (i in lines.indices) {
            if (progressMs >= lines[i].timeMs) {
                activeIndex = i
            } else {
                break
            }
        }
        _currentLyricLineIndex.value = activeIndex
    }

    /**
     * Helper to parse LRC timestamp definitions `[mm:ss.xx] Lyrics text` into parsed lists.
     */
    private fun parseLyricsText(lyricsText: String): List<LyricLine> {
        val parsed = mutableListOf<LyricLine>()
        try {
            val lines = lyricsText.split("\n")
            val regex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2})](.*)")

            lines.forEach { line ->
                val match = regex.find(line)
                if (match != null) {
                    val min = match.groupValues[1].toLongOrNull() ?: 0
                    val sec = match.groupValues[2].toLongOrNull() ?: 0
                    val cent = match.groupValues[3].toLongOrNull() ?: 0
                    val text = match.groupValues[4].trim()
                    
                    val timeMs = (min * 60 + sec) * 1000 + (cent * 10)
                    parsed.add(LyricLine(timeMs, text))
                }
            }

            if (parsed.isEmpty()) {
                // Provide automatic spacing fallback if text is normal plain-text lyrics lines
                var currentMs = 0L
                lines.forEach { line ->
                    val text = line.trim()
                    if (text.isNotEmpty() && !text.startsWith("[")) {
                        parsed.add(LyricLine(currentMs, text))
                        currentMs += 6000 // default scrolling line separation of 6 seconds
                    }
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Error parsing lyrics text", e)
        }

        return parsed.sortedBy { it.timeMs }
    }

    fun playAll(songList: List<Song>, startIndex: Int = 0) {
        playbackManager.playQueue(songList, startIndex)
    }

    fun togglePlayPause() {
        playbackManager.togglePlayPause()
    }

    fun next() {
        playbackManager.next()
    }

    fun previous() {
        playbackManager.previous()
    }

    fun seekTo(positionMs: Long) {
        playbackManager.seekTo(positionMs)
    }

    enum class SortOrder {
        TITLE_ASC, TITLE_DESC, ARTIST_ASC, ALBUM_ASC, YEAR_DESC, TRACK_NO
    }

    val currentSortOrder = MutableStateFlow(SortOrder.TITLE_ASC)
    
    val sortedSongs: StateFlow<List<Song>> = combine(allSongs, currentSortOrder) { songs, order ->
        when (order) {
            SortOrder.TITLE_ASC -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SortOrder.TITLE_DESC -> songs.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
            SortOrder.ARTIST_ASC -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SortOrder.ALBUM_ASC -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
            SortOrder.YEAR_DESC -> songs.sortedByDescending { it.year ?: "" }
            SortOrder.TRACK_NO -> songs.sortedBy { it.trackNumber?.toIntOrNull() ?: 999 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    data class ArtistGroup(val canonicalName: String, val variations: List<String>, val songs: List<Song>)
    data class SongDuplicateGroup(val title: String, val songs: List<Song>)

    // Derived states for Artist Merging and Songs duplicates
    val duplicateArtists: StateFlow<List<ArtistGroup>> = allSongs.map { songs ->
        val grouped = songs.groupBy { it.artist.trim().lowercase() }
        grouped.filter { it.value.map { s -> s.artist }.distinct().size > 1 }
            .map { (lowerName, artistSongs) ->
                val variations = artistSongs.map { it.artist }.distinct()
                val canonical = variations.maxByOrNull { it.length } ?: lowerName
                ArtistGroup(canonical, variations, artistSongs)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val duplicateSongs: StateFlow<List<SongDuplicateGroup>> = allSongs.map { songs ->
        val grouped = songs.groupBy { it.title.trim().lowercase() }
        grouped.filter { it.value.size > 1 }.map { (lowerTitle, titleSongs) ->
            val canonical = titleSongs.first().title
            SongDuplicateGroup(canonical, titleSongs)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSortOrder(order: SortOrder) {
        currentSortOrder.value = order
    }

    /**
     * Updates metadata tags for a single song and writes directly to file
     */
    fun updateSongMetadata(
        song: Song,
        title: String,
        artist: String,
        album: String,
        trackNumber: String?,
        year: String?,
        genre: String?,
        lyrics: String?
    ) {
        viewModelScope.launch {
            _loadingStatus.value = "Updating file metadata..."
            withContext(Dispatchers.IO) {
                try {
                    val file = File(song.filePath)
                    if (file.exists()) {
                        com.example.audio.AudioFileTagger.writeTags(
                            file = file,
                            title = title,
                            artist = artist,
                            album = album,
                            trackNumber = trackNumber,
                            year = year,
                            genre = genre,
                            lyrics = lyrics
                        )
                    }
                    val updatedSong = song.copy(
                        title = title,
                        artist = artist,
                        album = album,
                        trackNumber = trackNumber,
                        year = year,
                        genre = genre,
                        lyrics = lyrics
                    )
                    songDao.updateSong(updatedSong)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to update metadata for song ${song.title}", e)
                }
            }
            _loadingStatus.value = ""
        }
    }

    /**
     * Batch updates metadata tags for multiple songs and writes directly to physical files
     */
    fun batchUpdateSongMetadata(
        songs: List<Song>,
        artist: String?,
        album: String?,
        year: String?,
        genre: String?
    ) {
        viewModelScope.launch {
            _loadingStatus.value = "Batch updating files metadata..."
            withContext(Dispatchers.IO) {
                songs.forEach { song ->
                    try {
                        val file = File(song.filePath)
                        val newArtist = artist ?: song.artist
                        val newAlbum = album ?: song.album
                        val newYear = year ?: song.year
                        val newGenre = genre ?: song.genre
                        
                        if (file.exists()) {
                            com.example.audio.AudioFileTagger.writeTags(
                                file = file,
                                title = song.title,
                                artist = newArtist,
                                album = newAlbum,
                                trackNumber = song.trackNumber,
                                year = newYear,
                                genre = newGenre,
                                lyrics = song.lyrics
                            )
                        }
                        val updatedSong = song.copy(
                            artist = newArtist,
                            album = newAlbum,
                            year = newYear,
                            genre = newGenre
                        )
                        songDao.updateSong(updatedSong)
                    } catch (e: Exception) {
                        Log.e(TAG, "Batch edit error on song ${song.title}", e)
                    }
                }
            }
            _loadingStatus.value = ""
        }
    }

    /**
     * Merges variation artists into target canonical artist across all matching files and DB.
     */
    fun mergeArtists(variations: List<String>, targetArtist: String) {
        viewModelScope.launch {
            _loadingStatus.value = "Merging artists and rewriting metadata..."
            withContext(Dispatchers.IO) {
                try {
                    val songsToUpdate = allSongs.value.filter { it.artist in variations }
                    songsToUpdate.forEach { song ->
                        val file = File(song.filePath)
                        if (file.exists()) {
                            com.example.audio.AudioFileTagger.writeTags(
                                file = file,
                                title = song.title,
                                artist = targetArtist,
                                album = song.album,
                                trackNumber = song.trackNumber,
                                year = song.year,
                                genre = song.genre,
                                lyrics = song.lyrics
                            )
                        }
                        songDao.updateSong(song.copy(artist = targetArtist))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed merging duplicate artists to $targetArtist", e)
                }
            }
            _loadingStatus.value = ""
        }
    }

    /**
     * Resolves song duplication by keeping just one active database copy.
     */
    fun mergeDuplicateSongs(songsToMerge: List<Song>, songToKeep: Song) {
        viewModelScope.launch {
            _loadingStatus.value = "Merging duplicate song copies..."
            withContext(Dispatchers.IO) {
                try {
                    songsToMerge.forEach { song ->
                        if (song.id != songToKeep.id) {
                            // Delete duplicate copy from local DB
                            songDao.deleteSong(song)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed on merging duplicate songs", e)
                }
            }
            _loadingStatus.value = ""
        }
    }

    /**
     * Imports standard MP3/WAV/FLAC files via SAF (System File Picker / Document Provider URI)
     * and copies them into the internal files 'Music' folder to scan their tags.
     */
    fun importAudioFiles(uris: List<Uri>) {
        viewModelScope.launch {
            _loadingStatus.value = "Importing selected audio files..."
            val addedCount = withContext(Dispatchers.IO) {
                val context = getApplication<Application>().applicationContext
                val musicDir = File(context.filesDir, "Music").apply { mkdirs() }
                val importedSongs = mutableListOf<Song>()

                uris.forEach { uri ->
                    try {
                        var fileName = "imported_${System.currentTimeMillis()}"
                        // Query the cursor to resolve original file name
                        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIndex != -1 && cursor.moveToFirst()) {
                                val name = cursor.getString(nameIndex)
                                if (!name.isNullOrEmpty()) {
                                    fileName = name
                                }
                            }
                        }

                        val targetFile = File(musicDir, fileName)
                        
                        // Copy the input stream to internal storage
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            targetFile.outputStream().use { outputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }

                        // Read metadata tags
                        val embeddedTags = com.example.audio.AudioFileTagger.readTags(targetFile)
                        val title = embeddedTags?.title ?: (targetFile.nameWithoutExtension.split("-").lastOrNull()?.trim() ?: targetFile.nameWithoutExtension)
                        val artist = embeddedTags?.artist ?: (targetFile.nameWithoutExtension.split("-").firstOrNull()?.trim() ?: "Unknown Artist")
                        val album = embeddedTags?.album ?: "Imported Tracks"
                        val trackNumber = embeddedTags?.trackNumber
                        val year = embeddedTags?.year
                        val genre = embeddedTags?.genre
                        val lyrics = embeddedTags?.lyrics

                        importedSongs.add(
                            Song(
                                title = title,
                                artist = artist,
                                album = album,
                                filePath = targetFile.absolutePath,
                                durationMs = 180000, // standard duration placeholder
                                bitRate = if (targetFile.extension.equals("flac", true)) 850 else 1411,
                                isDemo = false,
                                lyrics = lyrics,
                                trackNumber = trackNumber,
                                year = year,
                                genre = genre
                            )
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed importing file from URI: $uri", e)
                    }
                }

                if (importedSongs.isNotEmpty()) {
                    songDao.insertSongs(importedSongs)
                }
                importedSongs.size
            }
            if (addedCount > 0) {
                _loadingStatus.value = "Import complete! $addedCount track(s) added."
            } else {
                _loadingStatus.value = "No valid audio files were imported."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackManager.release()
        try {
            db.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing database safely", e)
        }
    }
}
