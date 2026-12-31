package com.imayx.reelx

import android.content.Context
import androidx.core.content.edit

/**
 * Persists minimal local-only ReelX preferences without accounts or analytics.
 */
class SettingsManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var cleanModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_CLEAN_MODE, true)
        set(value) = prefs.edit { putBoolean(KEY_CLEAN_MODE, value) }

    var privateModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_PRIVATE_MODE, false)
        set(value) = prefs.edit { putBoolean(KEY_PRIVATE_MODE, value) }

    var lastSourceId: String
        get() = prefs.getString(KEY_LAST_SOURCE, SourceManager.ID_TIK_PORN) ?: SourceManager.ID_TIK_PORN
        set(value) = prefs.edit { putString(KEY_LAST_SOURCE, value) }

    var privacyNoticeAccepted: Boolean
        get() = prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false)
        set(value) = prefs.edit { putBoolean(KEY_PRIVACY_ACCEPTED, value) }

    companion object {
        private const val PREFS_NAME = "reelx_prefs"
        private const val KEY_CLEAN_MODE = "clean_mode_enabled"
        private const val KEY_PRIVATE_MODE = "private_mode_enabled"
        private const val KEY_LAST_SOURCE = "last_source_id"
        private const val KEY_PRIVACY_ACCEPTED = "privacy_notice_accepted"
    }
}
