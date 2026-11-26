package com.ammar.examfocus

import android.app.Application
import com.ammar.examfocus.checkin.CheckInScheduler
import com.ammar.examfocus.data.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FocusApp : Application() {

    /** Outlives screens and the timer service, so saving a session is never cut short. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        appScope.launch {
            val s = AppRepository.get(this@FocusApp).settings.first()
            CheckInScheduler.schedule(this@FocusApp, s.checkInHours, replace = false)
        }
    }
}
