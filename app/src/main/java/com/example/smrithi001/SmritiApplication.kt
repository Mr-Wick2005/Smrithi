package com.example.smrithi001

import android.app.Application
import com.example.smrithi001.di.AppContainer
import com.example.smrithi001.di.DefaultAppContainer
import com.example.smrithi001.notifications.NotificationManagerHelper

class SmritiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        NotificationManagerHelper.createChannels(this)
    }
}
