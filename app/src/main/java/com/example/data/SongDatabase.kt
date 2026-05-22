package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val filePath: String,
    val durationMs: Long,
    val bitRate: Int,            // in kbps, e.g., 1411 for wav/lossless, 800 for compressed flac
    val bitDepth: Int = 16,      // 16-bit
    val sampleRate: Int = 44100, // 44.1 kHz
    val isDemo: Boolean = false,
    val lyrics: String? = null,
    val trackNumber: String? = null,
    val year: String? = null,
    val genre: String? = null
)

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY id ASC")
    fun getAllSongs(): Flow<List<Song>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: Song)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<Song>)

    @Update
    suspend fun updateSong(song: Song)

    @Delete
    suspend fun deleteSong(song: Song)

    @Query("DELETE FROM songs WHERE isDemo = 1")
    suspend fun deleteDemoSongs()

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSongById(id: Long): Song?

    @Query("SELECT COUNT(*) FROM songs")
    suspend fun getSongCount(): Int
}

@Database(entities = [Song::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
}
