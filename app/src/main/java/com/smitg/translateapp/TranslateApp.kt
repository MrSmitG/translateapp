package com.smitg.translateapp

import android.app.Application
import com.smitg.translateapp.crash.CrashReporter

class TranslateApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
