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
 * Persists the last uncaught exception and overlay start breadcrumbs so the
 * next launch can show them instead of only the system "keeps stopping" dialog.
 */
object CrashReporter {
    private const val TAG = "CrashReporter"
    private const val FILE_NAME = "last_crash.txt"
    private const val TRACE_NAME = "overlay_trace.txt"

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
            file(context, FILE_NAME).writeText(sw.toString())
            Log.e(TAG, "Recorded crash", throwable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist crash", e)
        }
    }

    fun trace(context: Context, step: String) {
        try {
            val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
            val line = "$stamp  $step\n"
            Log.i(TAG, step)
            file(context, TRACE_NAME).appendText(line)
        } catch (_: Exception) {
            // Never crash from diagnostics.
        }
    }

    fun resetTrace(context: Context) {
        try {
            file(context, TRACE_NAME).writeText("")
        } catch (_: Exception) {
        }
    }

    fun read(context: Context): String? {
        val crash = readFile(context, FILE_NAME)
        val trace = readFile(context, TRACE_NAME)
        if (crash == null && trace == null) return null
        return buildString {
            if (trace != null) {
                append("Overlay start log:\n")
                append(trace.trim())
                append("\n\n")
            }
            if (crash != null) {
                append("Last crash:\n")
                append(crash.trim())
            }
        }
    }

    fun clear(context: Context) {
        file(context, FILE_NAME).delete()
        file(context, TRACE_NAME).delete()
    }

    private fun readFile(context: Context, name: String): String? {
        val f = file(context, name)
        if (!f.exists()) return null
        return f.readText().ifBlank { null }
    }

    private fun file(context: Context, name: String): File = File(context.filesDir, name)
}
