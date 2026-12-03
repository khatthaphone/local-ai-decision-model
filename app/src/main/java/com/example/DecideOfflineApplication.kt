package com.example

import android.app.Application
import com.example.data.ConnectivityMonitor
import com.example.data.ModelManager

class DecideOfflineApplication : Application() {

    lateinit var connectivityMonitor: ConnectivityMonitor
        private set

    lateinit var modelManager: ModelManager
        private set

    override fun onCreate() {
        super.onCreate()
        connectivityMonitor = ConnectivityMonitor(this)
        modelManager = ModelManager(this)
        modelManager.ensureModelReady()
    }
}
