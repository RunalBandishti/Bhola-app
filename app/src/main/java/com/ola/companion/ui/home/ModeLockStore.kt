package com.ola.companion.ui.home

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The app-side password that guards changes to the scooter's ride-mode limits.
 *
 * It is local only: it protects changes made through THIS app. The official Ola
 * app, or the account owner on another device, can still change the restriction,
 * because the server has no such password. Verifier hashing reuses the sound
 * PBKDF2 helper [ModePreviewPassword].
 */
internal class ModeLockStore(context: Context) {
    private val prefs = context.getSharedPreferences("mode_lock", Context.MODE_PRIVATE)

    val hasPassword: Boolean get() = prefs.contains(VERIFIER)

    /** Creates the password. Returns an error message, or null on success. */
    suspend fun setPassword(password: String): String? = withContext(Dispatchers.Default) {
        if (prefs.contains(VERIFIER)) return@withContext "A password is already set."
        if (!ModePreviewPassword.isValid(password)) return@withContext "Use 8 to 64 characters."
        val verifier = try {
            ModePreviewPassword.create(password)
        } catch (e: IllegalStateException) {
            return@withContext "Password setup is unavailable on this device."
        }
        commit { putString(VERIFIER, verifier) }
    }

    /** Removes the password after verifying it. Returns an error message, or null. */
    suspend fun clearPassword(password: String): String? = withContext(Dispatchers.Default) {
        val verifier = prefs.getString(VERIFIER, null) ?: return@withContext null
        if (!safeMatches(password, verifier)) return@withContext "Incorrect password."
        commit { remove(VERIFIER) }
    }

    /** True if [password] is correct, or if no password is set (no gate). */
    suspend fun verify(password: String): Boolean = withContext(Dispatchers.Default) {
        val verifier = prefs.getString(VERIFIER, null) ?: return@withContext true
        safeMatches(password, verifier)
    }

    private fun safeMatches(password: String, verifier: String): Boolean =
        try {
            ModePreviewPassword.matches(password, verifier)
        } catch (e: IllegalStateException) {
            false
        }

    private suspend fun commit(edit: SharedPreferences.Editor.() -> Unit): String? =
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                if (prefs.edit().apply(edit).commit()) null else "Couldn’t save the password."
            }
        }

    private companion object {
        const val VERIFIER = "password_verifier"
        val writeLock = Any()
    }
}
