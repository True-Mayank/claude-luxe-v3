package com.luxe.music.ui

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import android.webkit.JavascriptInterface
import com.luxe.music.data.model.AudioEffectParams
import com.luxe.music.data.model.QueueItem
import com.luxe.music.player.LuxeMediaController
import com.luxe.music.util.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import javax.inject.Inject

class JavaScriptBridge @Inject constructor(
    private val context: Context,
    private val mediaController: LuxeMediaController,
    private val scope: CoroutineScope
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val contentResolver: ContentResolver = context.contentResolver
    private val audioUriMap = java.util.concurrent.ConcurrentHashMap<String, Uri>()

    // Folder Management
    @JavascriptInterface
    @SuppressLint("JavascriptInterface")
    fun pickMusicFolder() {
        (context as MainActivity).requestFolderPick()
    }

    @JavascriptInterface
    fun rescanMusicFolder() {
        // Trigger rescan via MainActivity
    }

    @JavascriptInterface
    fun forgetMusicFolder() {
        // Clear folder permission
    }

    // Playback Control
    @JavascriptInterface
    fun nativePlayQueue(queueJson: String, index: Int, repeatMode: Boolean) {
        scope.launch(Dispatchers.Main) {
            val queue = json.decodeFromString<List<QueueItem>>(queueJson)
            mediaController.playQueue(queue, index)
        }
    }

    @JavascriptInterface
    fun nativePlay() {
        scope.launch(Dispatchers.Main) { mediaController.togglePlayPause() }
    }

    @JavascriptInterface
    fun nativePause() {
        scope.launch(Dispatchers.Main) { mediaController.togglePlayPause() }
    }

    @JavascriptInterface
    fun nativeNext() {
        scope.launch(Dispatchers.Main) { mediaController.playNext() }
    }

    @JavascriptInterface
    fun nativePrevious() {
        scope.launch(Dispatchers.Main) { mediaController.playPrevious() }
    }

    @JavascriptInterface
    fun nativeStop() {
        scope.launch(Dispatchers.Main) { mediaController.stop() }
    }

    @JavascriptInterface
    fun nativeSeek(positionMs: Long) {
        scope.launch(Dispatchers.Main) { mediaController.seekTo(positionMs) }
    }

    @JavascriptInterface
    fun nativeSetRepeat(repeat: Boolean) {
        scope.launch(Dispatchers.Main) { mediaController.setRepeatMode(if (repeat) 1 else 0) }
    }

    @JavascriptInterface
    fun nativeSetShuffle(shuffle: Boolean) {
        scope.launch(Dispatchers.Main) { mediaController.setShuffleMode(shuffle) }
    }

    // Audio Effects
    @JavascriptInterface
    fun nativeSetEffects(jsonStr: String) {
        scope.launch(Dispatchers.Main) {
            val params = json.decodeFromString<AudioEffectParams>(jsonStr)
            mediaController.setAudioEffects(params)
        }
    }

    @JavascriptInterface
    fun nativeUpdateQueue(queueJson: String, index: Int) {
        scope.launch(Dispatchers.Main) {
            val queue = json.decodeFromString<List<QueueItem>>(queueJson)
            mediaController.updateQueue(queue, index)
        }
    }

    // Visualizer
    @JavascriptInterface
    fun setVisualizer(enabled: Boolean) {
        // Handled by VisualizerManager
    }

    @JavascriptInterface
    fun hasAudioPermission(): Boolean {
        // Check RECORD_AUDIO permission
        return true
    }

    @JavascriptInterface
    fun requestAudioPermission() {
        // Request permission
    }

    // Screen/Volume
    @JavascriptInterface
    fun keepScreenOn(enabled: Boolean) {
        // Set FLAG_KEEP_SCREEN_ON
    }

    @JavascriptInterface
    fun getSystemVolume(): Double {
        // Return system volume
        return 0.5
    }

    @JavascriptInterface
    fun setSystemVolume(value: Double) {
        scope.launch(Dispatchers.Main) { mediaController.setVolume(value.toFloat()) }
    }

    @JavascriptInterface
    fun getScreenBrightness(): Double {
        // Return screen brightness
        return 0.5
    }

    @JavascriptInterface
    fun setScreenBrightness(value: Double) {
        // Set screen brightness
    }

    // Haptic
    @JavascriptInterface
    fun haptic(kind: Int) {
        // Trigger haptic feedback
    }

    // File Operations
    @JavascriptInterface
    fun renameSong(id: String, newBaseName: String) {
        scope.launch(Dispatchers.Main) {
            // Rename via DocumentsContract
        }
    }

    @JavascriptInterface
    fun deleteSongs(idsJson: String) {
        scope.launch(Dispatchers.Main) {
            val ids = json.decodeFromString<List<String>>(idsJson)
            // Delete via DocumentsContract
        }
    }
}