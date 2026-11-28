package com.wusper.code

import android.app.Application
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

class WusperApp : Application() {

    override fun onCreate() {
        super.onCreate()
        nativeLibDirPath = applicationInfo.nativeLibraryDir
        if (!Python.isStarted()) {
            runCatching { Python.start(AndroidPlatform(this)) }
        }
    }

    companion object {
        @Volatile
        var nativeLibDirPath: String = ""
            private set
    }
}
