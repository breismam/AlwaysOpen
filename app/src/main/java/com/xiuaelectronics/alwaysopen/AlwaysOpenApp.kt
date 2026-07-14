package com.xiuaelectronics.alwaysopen

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.util.DebugLogger
import com.xiuaelectronics.alwaysopen.util.NotificationHelper
import com.google.firebase.FirebaseApp

class AlwaysOpenApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        NotificationHelper(this) // Initialize notification channels
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(true)
            .logger(DebugLogger())
            .build()
    }
}

