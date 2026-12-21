package com.example.callreminder

import android.content.Context
import java.io.PrintWriter
import java.io.StringWriter

object CrashLogger {
    fun init(context: Context) {
        val appContext = context.applicationContext
        val oldHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                appContext.getSharedPreferences("crash", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last", sw.toString())
                    .apply()
            } catch (_: Exception) {
            }
            oldHandler?.uncaughtException(thread, throwable)
        }
    }
}