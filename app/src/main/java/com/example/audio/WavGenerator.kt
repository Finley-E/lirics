package com.example.audio

import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin
import kotlin.math.PI

object WavGenerator {

    /**
     * Synthesizes a high-fidelity CD quality (44.1kHz, 16-bit, stereo) WAV file locally.
     * Incorporates linear fades at boundary crossings to safeguard a pristine "gapless transition" without clicks or pops.
     */
    fun generateSynthesizedWav(outputFile: File, frequencyLeft: Double, frequencyRight: Double, durationSeconds: Double): Boolean {
        try {
            val sampleRate = 44100
            val bitsPerSample = 16
            val numChannels = 2 // Stereo
            
            val totalSamples = (sampleRate * durationSeconds).toInt()
            val rawDataSize = totalSamples * numChannels * (bitsPerSample / 8)
            val totalFileSize = 36 + rawDataSize
            
            val byteRate = sampleRate * numChannels * (bitsPerSample / 8)
            val blockAlign = numChannels * (bitsPerSample / 8)
            
            val header = ByteArray(44)
            
            // RIFF Header
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            
            header[4] = (totalFileSize and 0xff).toByte()
            header[5] = ((totalFileSize shr 8) and 0xff).toByte()
            header[6] = ((totalFileSize shr 16) and 0xff).toByte()
            header[7] = ((totalFileSize shr 24) and 0xff).toByte()
            
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            
            // "fmt " Subchunk
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            
            header[16] = 16 // Header size of the fmt chunk (PCM)
            header[17] = 0
            header[18] = 0
            header[19] = 0
            
            header[20] = 1 // Format 1 = uncompressed PCM
            header[21] = 0
            
            header[22] = numChannels.toByte()
            header[23] = 0
            
            header[24] = (sampleRate and 0xff).toByte()
            header[25] = ((sampleRate shr 8) and 0xff).toByte()
            header[26] = ((sampleRate shr 16) and 0xff).toByte()
            header[27] = ((sampleRate shr 24) and 0xff).toByte()
            
            header[28] = (byteRate and 0xff).toByte()
            header[29] = ((byteRate shr 8) and 0xff).toByte()
            header[30] = ((byteRate shr 16) and 0xff).toByte()
            header[31] = ((byteRate shr 24) and 0xff).toByte()
            
            header[32] = blockAlign.toByte()
            header[33] = 0
            
            header[34] = bitsPerSample.toByte()
            header[35] = 0
            
            // "data" Subchunk
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            
            header[40] = (rawDataSize and 0xff).toByte()
            header[41] = ((rawDataSize shr 8) and 0xff).toByte()
            header[42] = ((rawDataSize shr 16) and 0xff).toByte()
            header[43] = ((rawDataSize shr 24) and 0xff).toByte()
            
            FileOutputStream(outputFile).use { fos ->
                fos.write(header)
                
                val bufferSize = 8192
                val pcmBuffer = ByteArray(bufferSize)
                var bufferIndex = 0
                
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    
                    // Gentle linear 0.2-second fade-in and 0.2-second fade-out to prevent transient click pops
                    val fadeFactor = when {
                        t < 0.2 -> t / 0.2
                        t > (durationSeconds - 0.2) -> (durationSeconds - t) / 0.2
                        else -> 1.0
                    }
                    
                    // Polyphonic sine formula representing ambient synthesizer keys (root + major/minor fifth spacing)
                    val leftValue = (sin(2 * PI * frequencyLeft * t) * 0.35 + sin(2 * PI * (frequencyLeft * 1.5) * t) * 0.15) * 32767 * fadeFactor
                    val rightValue = (sin(2 * PI * frequencyRight * t) * 0.35 + sin(2 * PI * (frequencyRight * 1.25) * t) * 0.15) * 32767 * fadeFactor
                    
                    val leftSample = leftValue.toInt().coerceIn(-32768, 32767)
                    val rightSample = rightValue.toInt().coerceIn(-32768, 32767)
                    
                    // Store stereo bytes in buffer
                    pcmBuffer[bufferIndex++] = (leftSample and 0xff).toByte()
                    pcmBuffer[bufferIndex++] = ((leftSample shr 8) and 0xff).toByte()
                    
                    pcmBuffer[bufferIndex++] = (rightSample and 0xff).toByte()
                    pcmBuffer[bufferIndex++] = ((rightSample shr 8) and 0xff).toByte()
                    
                    if (bufferIndex >= bufferSize) {
                        fos.write(pcmBuffer, 0, bufferIndex)
                        bufferIndex = 0
                    }
                }
                
                if (bufferIndex > 0) {
                    fos.write(pcmBuffer, 0, bufferIndex)
                }
            }
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
}
