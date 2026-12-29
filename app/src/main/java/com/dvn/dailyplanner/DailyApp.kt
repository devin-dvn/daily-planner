package com.dvn.dailyplanner

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.dvn.dailyplanner.alarm.AlarmScheduler
import com.dvn.dailyplanner.alarm.Notifications
import com.dvn.dailyplanner.alarm.WakeFlow
import com.dvn.dailyplanner.data.AppDb
import com.dvn.dailyplanner.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DailyApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var store: Store
        private set
    lateinit var db: AppDb
        private set
    lateinit var scheduler: AlarmScheduler
        private set
    lateinit var wakeFlow: WakeFlow
        private set

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        db = Room.databaseBuilder(this, AppDb::class.java, "daily.db").build()
        scheduler = AlarmScheduler(this)
        wakeFlow = WakeFlow(store, scheduler, db.sleep(), scope)
        Notifications.createChannels(this)
    }
}

val Context.app: DailyApp get() = applicationContext as DailyApp
