package com.imayx.reelx

import android.content.Context
import androidx.core.content.edit
import com.imayx.reelx.data.SettingsDao
import com.imayx.reelx.data.SettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Dual-backed settings store: synchronous SharedPreferences for instant startup
 * theme/UI application, mirrored asynchronously into Room [SettingsEntity].
 */
class SettingsManager(context: Context, private val settingsDao: SettingsDao? = null) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun putBool(key: String, value: Boolean) {
        prefs.edit { putBoolean(key, value) }
        settingsDao?.let { dao -> io.launch { dao.setValue(SettingsEntity(key, value.toString())) } }
    }

    private fun putStr(key: String, value: String) {
        prefs.edit { putString(key, value) }
        settingsDao?.let { dao -> io.launch { dao.setValue(SettingsEntity(key, value)) } }
    }

    private fun putInt(key: String, value: Int) {
        prefs.edit { putInt(key, value) }
        settingsDao?.let { dao -> io.launch { dao.setValue(SettingsEntity(key, value.toString())) } }
    }

    // General
    var defaultSourceId: String get() = prefs.getString("default_source", "porntok") ?: "porntok"; set(v) = putStr("default_source", v)
    var lastSourceId: String get() = prefs.getString("last_source", defaultSourceId) ?: defaultSourceId; set(v) = putStr("last_source", v)
    var autoStartLastSource: Boolean get() = prefs.getBoolean("auto_start_last", true); set(v) = putBool("auto_start_last", v)
    var rememberLastPosition: Boolean get() = prefs.getBoolean("remember_pos", true); set(v) = putBool("remember_pos", v)
    var autoPlay: Boolean get() = prefs.getBoolean("auto_play", true); set(v) = putBool("auto_play", v)
    var autoPause: Boolean get() = prefs.getBoolean("auto_pause", true); set(v) = putBool("auto_pause", v)
    var compactHeader: Boolean get() = prefs.getBoolean("compact_header", false); set(v) = putBool("compact_header", v)
    var showSourceName: Boolean get() = prefs.getBoolean("show_source_name", true); set(v) = putBool("show_source_name", v)
    var fullscreenPreference: Boolean get() = prefs.getBoolean("fullscreen_pref", false); set(v) = putBool("fullscreen_pref", v)
    var videoOrientation: String get() = prefs.getString("video_orientation", "auto") ?: "auto"; set(v) = putStr("video_orientation", v)

    // Appearance
    var themeMode: String get() = prefs.getString("theme_mode", "amoled") ?: "amoled"; set(v) = putStr("theme_mode", v)
    var accentColor: String get() = prefs.getString("accent_color", "rose") ?: "rose"; set(v) = putStr("accent_color", v)
    var cardCornerRadiusDp: Int get() = prefs.getInt("card_radius_dp", 18); set(v) = putInt("card_radius_dp", v)
    var compactCards: Boolean get() = prefs.getBoolean("compact_cards", false); set(v) = putBool("compact_cards", v)
    var animationSpeed: String get() = prefs.getString("anim_speed", "normal") ?: "normal"; set(v) = putStr("anim_speed", v)
    var overlayVisible: Boolean get() = prefs.getBoolean("overlay_visible", true); set(v) = putBool("overlay_visible", v)
    var headerVisible: Boolean get() = prefs.getBoolean("header_visible", true); set(v) = putBool("header_visible", v)

    // Video & Clean Mode
    var cleanModeEnabled: Boolean get() = prefs.getBoolean("clean_mode", true); set(v) = putBool("clean_mode", v)
    var preferredQuality: String get() = prefs.getString("preferred_quality", "auto") ?: "auto"; set(v) = putStr("preferred_quality", v)
    var dataSaver: Boolean get() = prefs.getBoolean("data_saver", false); set(v) = putBool("data_saver", v)
    var rememberMute: Boolean get() = prefs.getBoolean("remember_mute", true); set(v) = putBool("remember_mute", v)
    var mutedByDefault: Boolean get() = prefs.getBoolean("muted_default", true); set(v) = putBool("muted_default", v)
    var hardwareAcceleration: Boolean get() = prefs.getBoolean("hw_accel", true); set(v) = putBool("hw_accel", v)
    var playbackSpeed: String get() = prefs.getString("playback_speed", "1.0x") ?: "1.0x"; set(v) = putStr("playback_speed", v)

    // Privacy & Downloads
    var privateModeEnabled: Boolean get() = prefs.getBoolean("private_mode", false); set(v) = putBool("private_mode", v)
    var privacyNoticeAccepted: Boolean get() = prefs.getBoolean("privacy_accepted", false); set(v) = putBool("privacy_accepted", v)
    var wifiOnlyDownloads: Boolean get() = prefs.getBoolean("wifi_only_dl", false); set(v) = putBool("wifi_only_dl", v)
    var downloadNotifications: Boolean get() = prefs.getBoolean("dl_notifications", true); set(v) = putBool("dl_notifications", v)

    fun accentHex(): Int = when (accentColor) {
        "violet" -> 0xFF8B5CF6.toInt()
        "cyan" -> 0xFF06B6D4.toInt()
        "emerald" -> 0xFF10B981.toInt()
        else -> 0xFFFF2E5B.toInt()
    }

    companion object {
        private const val PREFS = "reelx_prefs_v3"
    }
}
