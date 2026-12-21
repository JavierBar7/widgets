package com.liquidglass.widgets

import android.app.Application
import com.liquidglass.widgets.weather.WeatherSyncWorker

class LiquidGlassApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WeatherSyncWorker.schedulePeriodic(this)
    }
}
