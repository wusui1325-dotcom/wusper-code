package com.wusper.code

import android.app.Application
import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

class WusperApp : Application() {

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        nativeLibDirPath = applicationInfo.nativeLibraryDir
        if (!Python.isStarted()) {
            runCatching { Python.start(AndroidPlatform(this)) }
        }
    }

    companion object {
        @Volatile
        lateinit var appContext: Context
            private set

        @Volatile
        var nativeLibDirPath: String = ""
            private set
    }
}
