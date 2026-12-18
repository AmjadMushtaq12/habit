package com.habitflow.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.habitflow.app.reminders.Reminders

class HabitFlowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
        MobileAds.initialize(this)
    }
}
