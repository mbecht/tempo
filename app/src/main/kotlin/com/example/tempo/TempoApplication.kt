package com.example.tempo

import android.app.Application
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.tempoDataStore
import com.example.tempo.domain.SystemClock
import com.example.tempo.notifications.NotificationScheduler
import com.example.tempo.notifications.TempoNotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TempoApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        TempoNotificationChannels.ensureCreated(this)

        val scheduler = NotificationScheduler(this)
        val repository = AppStateRepository(tempoDataStore, SystemClock(), scheduler)
        applicationScope.launch { repository.advanceIfNeeded() }
    }
}
