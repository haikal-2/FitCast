package com.fitcast.cuacagaya.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.FitCastDatabase
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.data.remote.WeatherApiService
import com.fitcast.cuacagaya.data.repository.WeatherRepository
import com.fitcast.cuacagaya.domain.engine.OutfitRecommendationEngine
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MorningBriefingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = UserPreferencesRepository(applicationContext).preferences.first()
            if (!prefs.morningBriefingEnabled) return Result.success()

            val db = FitCastDatabase.getInstance(applicationContext)
            val weatherRepo = WeatherRepository(
                applicationContext,
                WeatherApiService.create(),
                db.weatherDao()
            )

            val refreshed = weatherRepo.refreshWeatherByCurrentLocation()
            if (refreshed.isFailure && !prefs.lastCityName.isNullOrBlank()) {
                weatherRepo.refreshWeatherByCity(prefs.lastCityName)
            }

            val weather = db.weatherDao().getCachedWeather() ?: return Result.success()
            val items = db.wardrobeDao().getAllItemsOnce(prefs.activeOwnerId)
            val engine = OutfitRecommendationEngine()
            val rec = engine.recommend(weather, items)

            val greeting = greetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
            val outfitSummary = listOfNotNull(rec.top?.name, rec.outer?.name, rec.bottom?.name, rec.shoes?.name)
                .joinToString(" + ")
                .ifBlank { "Tambahkan pakaian ke lemari untuk rekomendasi harian" }

            val title = "$greeting • ${weather.cityName} ${weather.temperature.toInt()}°C"
            val body = "${weather.weatherDescription}. Saran: $outfitSummary.${
                if (rec.bringUmbrella) " Jangan lupa bawa payung atau jas hujan." else ""
            }"

            showNotification(title, body)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "fitcast_morning_briefing"
        val channel = NotificationChannel(
            channelId,
            "Ringkasan Outfit Harian",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(1001, notification)
        }
    }

    companion object {
        private const val WORK_NAME = "FitCastMorningBriefing"

        internal fun greetingForHour(hourOfDay: Int): String = when (hourOfDay) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }

        fun scheduleDailyMorning(context: Context, hour: Int = 6, minute: Int = 0) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
            }
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<MorningBriefingWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancelDailyMorning(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
