package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Lightweight Android MediaRecorder/MediaPlayer controller for real voice messages.
 * Gracefully handles emulators/devices where microphone hardware may be unavailable.
 */
class VoiceNoteController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var startMs: Long = 0L
    private var currentFilePath: String? = null

    fun startRecording(): Boolean {
        return try {
            stopPlayback()
            val file = File(context.cacheDir, "ticha_voice_${System.currentTimeMillis()}.m4a")
            currentFilePath = file.absolutePath
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            startMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.w("VoiceNote", "Unable to start MediaRecorder: ${e.message}")
            recorder = null
            false
        }
    }

    fun stopRecording(): Pair<String?, Long> {
        val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(1L)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            currentFilePath to elapsedSec
        } catch (e: Exception) {
            Log.w("VoiceNote", "Error stopping MediaRecorder: ${e.message}")
            recorder?.release()
            recorder = null
            null to elapsedSec
        }
    }

    fun playVoiceNote(path: String, onComplete: () -> Unit = {}) {
        stopPlayback()
        if (path.isBlank() || !File(path).exists()) {
            onComplete()
            return
        }
        try {
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                start()
            }
        } catch (e: Exception) {
            Log.w("VoiceNote", "Unable to play voice note: ${e.message}")
            onComplete()
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    fun release() {
        stopPlayback()
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}
