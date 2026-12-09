package com.example.system

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ActionResult {
    data class Success(val message: String) : ActionResult
    data class Failure(val message: String) : ActionResult
}

class DeviceControlManager(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == findFlashCameraId()) {
                _isTorchOn.value = enabled
            }
        }
    }

    init {
        try {
            cameraManager.registerTorchCallback(torchCallback, null)
        } catch (_: Exception) {
        }
    }

    private fun findFlashCameraId(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setTorch(enable: Boolean): ActionResult {
        val camId = findFlashCameraId()
            ?: return ActionResult.Failure("इस डिवाइस में फ्लैशलाइट उपलब्ध नहीं है।")
        return try {
            cameraManager.setTorchMode(camId, enable)
            _isTorchOn.value = enable
            ActionResult.Success(if (enable) "टॉर्च चालू कर दी गई है।" else "टॉर्च बंद कर दी गई है।")
        } catch (e: Exception) {
            ActionResult.Failure("टॉर्च कंट्रोल करने में त्रुटि हुई: ${e.localizedMessage}")
        }
    }

    fun adjustVolumeUp(): Int {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
        )
        return getMusicVolumePercent()
    }

    fun adjustVolumeDown(): Int {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return getMusicVolumePercent()
    }

    fun setMute(mute: Boolean): Int {
        val dir = if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
        return getMusicVolumePercent()
    }

    fun setVolumePercent(percent: Int): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return getMusicVolumePercent()
    }

    fun getMusicVolumePercent(): Int {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (current * 100) / max
    }

    fun openBluetoothSettings(): Boolean = startSafeActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

    fun openWifiSettings(): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return startSafeActivity(intent) || startSafeActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openSystemSettings(): Boolean = startSafeActivity(Intent(Settings.ACTION_SETTINGS))

    fun openAccessibilitySettings(): Boolean =
        startSafeActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun openNotificationListenerSettings(): Boolean =
        startSafeActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openCameraApp(): Boolean =
        startSafeActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun openWebSearch(query: String): Boolean {
        val webSearch = Intent(android.app.SearchManager.QUERY).apply {
            action = Intent.ACTION_WEB_SEARCH
            putExtra(android.app.SearchManager.QUERY, query)
        }
        if (startSafeActivity(webSearch)) return true
        val browserUri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        return startSafeActivity(Intent(Intent.ACTION_VIEW, browserUri))
    }

    private fun startSafeActivity(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun release() {
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
    }
}
