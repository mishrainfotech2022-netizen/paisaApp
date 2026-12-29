package com.example

import android.app.Application
import com.example.data.local.PaisaTrackDatabase
import com.example.data.repository.PaisaTrackRepository
import com.example.data.update.ApkUpdateManager

class AppContainer(application: Application) {
    val database: PaisaTrackDatabase by lazy {
        PaisaTrackDatabase.getInstance(application)
    }
    val repository: PaisaTrackRepository by lazy {
        PaisaTrackRepository(database)
    }
    val apkUpdateManager: ApkUpdateManager by lazy {
        ApkUpdateManager(application)
    }
}

class PaisaTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
