package com.ola.companion

import android.app.Application
import com.ola.companion.data.AppLog
import com.ola.companion.data.Graph

class CompanionApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLog.install(Graph.telegramLogger(this))

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            AppLog.e("crash", "Uncaught on ${thread.name}", error)
            previous?.uncaughtException(thread, error)
        }

        AppLog.i("app", "Companion started")
    }
}
