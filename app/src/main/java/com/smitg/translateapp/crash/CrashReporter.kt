package com.smitg.translateapp.crash

import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persists the last uncaught exception so the next launch can show it instead
 * of only the system "app keeps stopping" dialog.
 */
object CrashReporter {
    private const val TAG = "CrashReporter"
    private const val FILE_NAME = "last_crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            record(app, throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun record(context: Context, throwable: Throwable) {
        try {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val sw = StringWriter()
            sw.append(stamp).append('\n')
            throwable.printStackTrace(PrintWriter(sw))
            file(context).writeText(sw.toString())
            Log.e(TAG, "Recorded crash", throwable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist crash", e)
        }
    }

    fun read(context: Context): String? {
        val f = file(context)
        if (!f.exists()) return null
        return f.readText().ifBlank { null }
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)
}
