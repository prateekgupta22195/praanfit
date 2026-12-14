package com.pg.praanfit

import android.app.Application
import com.pg.praanfit.data.preferences.AppPreferences
import com.pg.praanfit.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PraanFitApplication : Application() {

    @Inject
    lateinit var prefs: AppPreferences

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            ReminderScheduler.sync(this@PraanFitApplication, prefs)
        }
    }
}
