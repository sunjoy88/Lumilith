package com.lumilith.camera

import android.app.Application
import com.lumilith.camera.diagnostics.CrashRecorder
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LumilithApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashRecorder.install(this)
    }
}
