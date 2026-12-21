package com.liquidglass.widgets.weather

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.liquidglass.widgets.widgets.DashboardWidgetProvider
import com.liquidglass.widgets.widgets.WeatherWidgetProvider
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        WeatherRepository.refreshWeather(applicationContext)
        val manager = AppWidgetManager.getInstance(applicationContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(applicationContext, WeatherWidgetProvider::class.java)
        )
        for (id in ids) {
            val options = manager.getAppWidgetOptions(id)
            WeatherWidgetProvider.updateWidget(applicationContext, manager, id, options)
        }
        val dashIds = manager.getAppWidgetIds(
            ComponentName(applicationContext, DashboardWidgetProvider::class.java)
        )
        for (id in dashIds) {
            val options = manager.getAppWidgetOptions(id)
            DashboardWidgetProvider.updateWidget(applicationContext, manager, id, options)
        }
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "liquid_glass_weather_periodic"
        private const val IMMEDIATE_WORK_NAME = "liquid_glass_weather_now"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun triggerImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<WeatherSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
