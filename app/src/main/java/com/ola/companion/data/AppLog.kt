package com.ola.companion.data

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Central log sink: everything written here goes to Logcat and, when a Telegram
 * bot is configured, to that chat. Install once from the Application.
 */
object AppLog {

    private const val TAG = "OlaCompanion"
    private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Volatile private var telegram: TelegramLogger? = null

    fun install(logger: TelegramLogger) {
        telegram = logger
    }

    fun d(tag: String, message: String) = emit('D', tag, message)
    fun i(tag: String, message: String) = emit('I', tag, message)
    fun w(tag: String, message: String) = emit('W', tag, message)
    fun e(tag: String, message: String, error: Throwable? = null) =
        emit('E', tag, if (error == null) message else "$message\n${Log.getStackTraceString(error)}")

    private fun emit(level: Char, tag: String, message: String) {
        when (level) {
            'E' -> Log.e(TAG, "[$tag] $message")
            'W' -> Log.w(TAG, "[$tag] $message")
            'I' -> Log.i(TAG, "[$tag] $message")
            else -> Log.d(TAG, "[$tag] $message")
        }
        telegram?.enqueue("${clock.format(Date())} $level/$tag  $message")
    }
}
