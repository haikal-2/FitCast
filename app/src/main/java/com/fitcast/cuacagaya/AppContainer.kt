package com.fitcast.cuacagaya

import android.app.Application
import com.fitcast.cuacagaya.data.auth.FirebaseAuthRepository
import com.fitcast.cuacagaya.data.auth.FitCastAuthGateway
import com.fitcast.cuacagaya.data.local.FitCastDatabase
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.data.remote.WeatherApiService
import com.fitcast.cuacagaya.data.repository.WardrobeRepository
import com.fitcast.cuacagaya.data.repository.WeatherRepository
import com.fitcast.cuacagaya.domain.engine.OutfitRecommendationEngine
import com.fitcast.cuacagaya.domain.processor.ImageProcessor
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics

class FitCastApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
        container = AppContainer(this)
    }

    private fun initFirebaseSafely() {
        runCatching {
            if (FirebaseApp.getApps(this).isNotEmpty() || FirebaseApp.initializeApp(this) != null) {
                FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
            }
        }
    }
}

class AppContainer(application: Application) {
    val database: FitCastDatabase by lazy { FitCastDatabase.getInstance(application) }
    val userPreferences: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val authGateway: FitCastAuthGateway by lazy { FirebaseAuthRepository(application, database.userAccountDao()) }
    private val weatherApi: WeatherApiService by lazy { WeatherApiService.create() }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(application, weatherApi, database.weatherDao())
    }
    val wardrobeRepository: WardrobeRepository by lazy {
        WardrobeRepository(database.wardrobeDao())
    }
    val imageProcessor: ImageProcessor by lazy { ImageProcessor(application) }
    val recommendationEngine: OutfitRecommendationEngine by lazy { OutfitRecommendationEngine() }
}
