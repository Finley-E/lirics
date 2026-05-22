package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class PlaybackManager(private val context: Context) {

    private var exoPlayer: ExoPlayer? = null
    
    // Playback state flows
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong = _currentSong.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()
    
    private val _playbackProgress = MutableStateFlow(0L)
    val playbackProgress = _playbackProgress.asStateFlow()
    
    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue = _queue.asStateFlow()

    private val _currentSongIndex = MutableStateFlow(-1)
    val currentSongIndex = _currentSongIndex.asStateFlow()

    private var progressJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    init {
        initPlayer()
    }

    private fun initPlayer() {
        if (exoPlayer == null) {
            try {
                exoPlayer = ExoPlayer.Builder(context.applicationContext).build().apply {
                    // Keep repeat mode off by default
                    repeatMode = Player.REPEAT_MODE_OFF
                    
                    addListener(object : Player.Listener {
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            try {
                                super.onMediaItemTransition(mediaItem, reason)
                                val index = currentMediaItemIndex
                                _currentSongIndex.value = index
                                val currentQueue = _queue.value
                                if (index in currentQueue.indices) {
                                    _currentSong.value = currentQueue[index]
                                } else {
                                    _currentSong.value = null
                                }
                            } catch (e: Throwable) {
                                android.util.Log.e("PlaybackManager", "Error in onMediaItemTransition", e)
                            }
                        }

                        override fun onIsPlayingChanged(playing: Boolean) {
                            try {
                                super.onIsPlayingChanged(playing)
                                _isPlaying.value = playing
                                if (playing) {
                                    startProgressTicker()
                                } else {
                                    stopProgressTicker()
                                }
                            } catch (e: Throwable) {
                                android.util.Log.e("PlaybackManager", "Error in onIsPlayingChanged", e)
                            }
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            try {
                                super.onPlaybackStateChanged(playbackState)
                                if (playbackState == Player.STATE_ENDED) {
                                    _isPlaying.value = false
                                    stopProgressTicker()
                                }
                            } catch (e: Throwable) {
                                android.util.Log.e("PlaybackManager", "Error in onPlaybackStateChanged", e)
                            }
                        }

                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            try {
                                super.onPlayerError(error)
                                android.util.Log.e("PlaybackManager", "ExoPlayer error occurred during playback", error)
                                _isPlaying.value = false
                                stopProgressTicker()
                            } catch (e: Throwable) {
                                android.util.Log.e("PlaybackManager", "Error in onPlayerError handler", e)
                            }
                        }
                    })
                }
            } catch (e: Throwable) {
                android.util.Log.e("PlaybackManager", "ExoPlayer builder caught init exception in environment", e)
                exoPlayer = null
            }
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        
        val safeStartIndex = if (startIndex in songs.indices) startIndex else 0
        _queue.value = songs
        _currentSongIndex.value = safeStartIndex
        _currentSong.value = songs[safeStartIndex]
        
        try {
            exoPlayer?.let { player ->
                player.stop()
                player.clearMediaItems()
                
                val mediaItems = songs.map { song ->
                    MediaItem.Builder()
                        .setUri(Uri.fromFile(File(song.filePath)))
                        .setMediaId(song.id.toString())
                        .build()
                }
                player.setMediaItems(mediaItems, safeStartIndex, 0L)
                player.prepare()
                player.play()
            }
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error playing queue nicely", e)
        }
    }

    fun play() {
        try {
            exoPlayer?.play()
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in play", e)
        }
    }

    fun pause() {
        try {
            exoPlayer?.pause()
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in pause", e)
        }
    }

    fun togglePlayPause() {
        try {
            if (_isPlaying.value) {
                pause()
            } else {
                play()
            }
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in togglePlayPause", e)
        }
    }

    fun next() {
        try {
            exoPlayer?.let { player ->
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                }
            }
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in next", e)
        }
    }

    fun previous() {
        try {
            exoPlayer?.let { player ->
                if (player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                } else {
                    player.seekTo(0L)
                }
            }
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in previous", e)
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            exoPlayer?.seekTo(positionMs)
            _playbackProgress.value = positionMs
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error in seekTo", e)
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                try {
                    exoPlayer?.let { player ->
                        _playbackProgress.value = player.currentPosition
                    }
                } catch (e: Throwable) {
                    android.util.Log.e("PlaybackManager", "Error reading player position", e)
                }
                delay(100)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTicker()
        scope.cancel()
        try {
            exoPlayer?.let { player ->
                player.stop()
                player.release()
            }
        } catch (e: Throwable) {
            android.util.Log.e("PlaybackManager", "Error releasing ExoPlayer", e)
        }
        exoPlayer = null
    }
}
