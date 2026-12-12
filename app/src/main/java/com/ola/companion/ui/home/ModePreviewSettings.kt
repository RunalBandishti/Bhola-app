package com.ola.companion.ui.home

import android.content.Context
import com.ola.companion.ui.theme.DriveMode

/**
 * Remembers which drive mode the user is previewing for the range comparison.
 * This is cosmetic: it only chooses which mode's estimated range the app shows,
 * and never touches the scooter (the active mode is set on the scooter itself).
 */
internal class ModePreviewSettings(context: Context) {
    private val prefs = context.getSharedPreferences("mode_preview", Context.MODE_PRIVATE)

    val mode: DriveMode?
        get() = prefs.getString(MODE, null)?.let { DriveMode.from(it) }

    fun select(mode: DriveMode) = prefs.edit().putString(MODE, mode.name).apply()

    private companion object {
        const val MODE = "mode"
    }
}
