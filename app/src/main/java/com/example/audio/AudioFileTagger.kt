package com.example.audio

import android.util.Log
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile

data class CustomTags(
    val title: String,
    val artist: String,
    val album: String,
    val trackNumber: String?,
    val year: String?,
    val genre: String?,
    val lyrics: String?
)

object AudioFileTagger {
    private const val TAG = "AudioFileTagger"
    private const val START_TAG = "[LYRPLAYER_METADATA_START]"
    private const val END_TAG = "[LYRPLAYER_METADATA_END]"

    /**
     * Reads custom metadata tags directly from the file footer.
     */
    fun readTags(file: File): CustomTags? {
        if (!file.exists() || !file.canRead()) return null
        try {
            val fileLength = file.length()
            if (fileLength < 100) return null

            RandomAccessFile(file, "r").use { raf ->
                // To be safe and fast, examine the last 65536 bytes of the file for the metadata block
                val searchSize = minOf(fileLength, 65536L).toInt()
                val buffer = ByteArray(searchSize)
                raf.seek(fileLength - searchSize)
                raf.readFully(buffer)

                val fileContentStr = String(buffer, Charsets.UTF_8)
                val startIndex = fileContentStr.lastIndexOf(START_TAG)
                val endIndex = fileContentStr.lastIndexOf(END_TAG)

                if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                    val jsonStr = fileContentStr.substring(startIndex + START_TAG.length, endIndex).trim()
                    val json = JSONObject(jsonStr)
                    return CustomTags(
                        title = json.optString("title", ""),
                        artist = json.optString("artist", ""),
                        album = json.optString("album", ""),
                        trackNumber = json.optString("trackNumber", "").takeIf { it.isNotEmpty() },
                        year = json.optString("year", "").takeIf { it.isNotEmpty() },
                        genre = json.optString("genre", "").takeIf { it.isNotEmpty() },
                        lyrics = json.optString("lyrics", "").takeIf { it.isNotEmpty() }
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading metadata tags from file: ${file.absolutePath}", e)
        }
        return null
    }

    /**
     * Writes metadata tags directly into the file's footer.
     * Extracts existing raw audio data (truncating any old tag blocks) and appends the new block.
     */
    fun writeTags(
        file: File,
        title: String,
        artist: String,
        album: String,
        trackNumber: String?,
        year: String?,
        genre: String?,
        lyrics: String?
    ): Boolean {
        if (!file.exists() || !file.canWrite()) return false
        try {
            val fileLength = file.length()
            var rawAudioLength = fileLength

            // First, check if there is an existing tag block in the file so we can strip it out
            RandomAccessFile(file, "r").use { raf ->
                val searchSize = minOf(fileLength, 65536L).toInt()
                val buffer = ByteArray(searchSize)
                raf.seek(fileLength - searchSize)
                raf.readFully(buffer)

                val fileContentStr = String(buffer, Charsets.UTF_8)
                val startIndex = fileContentStr.lastIndexOf(START_TAG)
                if (startIndex != -1) {
                    // Start index within buffer -> convert to absolute file pointer
                    val relativeOffset = searchSize - startIndex
                    rawAudioLength = fileLength - relativeOffset
                }
            }

            // Create JSON content
            val json = JSONObject().apply {
                put("title", title)
                put("artist", artist)
                put("album", album)
                put("trackNumber", trackNumber ?: "")
                put("year", year ?: "")
                put("genre", genre ?: "")
                put("lyrics", lyrics ?: "")
            }

            val tagPayload = "\n$START_TAG\n${json.toString(2)}\n$END_TAG"
            val tagBytes = tagPayload.toByteArray(Charsets.UTF_8)

            // Truncate to clean raw audio length and append tags
            RandomAccessFile(file, "rw").use { raf ->
                raf.setLength(rawAudioLength) // Strip old tag block if present
                raf.seek(rawAudioLength)      // Seek to the end of raw audio data
                raf.write(tagBytes)           // Write new tag block
            }
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error writing metadata tags to file: ${file.absolutePath}", e)
            return false
        }
    }
}
