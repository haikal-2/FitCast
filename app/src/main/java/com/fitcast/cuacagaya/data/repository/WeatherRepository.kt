package com.fitcast.cuacagaya.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.fitcast.cuacagaya.BuildConfig
import com.fitcast.cuacagaya.data.local.dao.WeatherDao
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import com.fitcast.cuacagaya.data.remote.WeatherApiService
import com.fitcast.cuacagaya.data.remote.dto.WeatherResponseDto
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class CitySearchResult(
    val name: String,
    val state: String,
    val country: String,
    val lat: Double,
    val lon: Double
) {
    val displayLabel: String
        get() = listOf(name, state, country).filter { it.isNotBlank() }.joinToString(", ")
}

class WeatherRepository(
    private val context: Context,
    private val apiService: WeatherApiService,
    private val weatherDao: WeatherDao
) {
    val cachedWeather: Flow<WeatherCacheEntity?> = weatherDao.observeWeather()

    suspend fun getCachedWeatherOnce(): WeatherCacheEntity? = weatherDao.getCachedWeather()

    suspend fun clearCache() = weatherDao.clearWeatherCache()

    fun hasLocationPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> {
        val clean = query.trim()
        if (clean.length < 2) return Result.success(emptyList())
        val apiKey = BuildConfig.WEATHER_API_KEY
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Konfigurasi kunci API cuaca belum tersedia"))
        }
        return try {
            val raw = apiService.searchCities(query = clean, limit = 6, apiKey = apiKey)
            val mapped = raw.mapNotNull { dto ->
                val name = dto.name?.trim().orEmpty()
                val lat = dto.lat ?: return@mapNotNull null
                val lon = dto.lon ?: return@mapNotNull null
                if (name.isBlank()) return@mapNotNull null
                CitySearchResult(
                    name = name,
                    state = dto.state?.trim().orEmpty(),
                    country = dto.country?.trim().orEmpty(),
                    lat = lat,
                    lon = lon
                )
            }.distinctBy { "${it.name}|${it.state}|${it.country}" }
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshWeatherByCoords(
        lat: Double,
        lon: Double,
        fallbackCity: String
    ): Result<WeatherCacheEntity> {
        val apiKey = BuildConfig.WEATHER_API_KEY
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Konfigurasi kunci API cuaca belum tersedia"))
        }
        return try {
            val dto = apiService.getWeatherByCoords(lat = lat, lon = lon, apiKey = apiKey)
            val entity = mapDtoToEntity(dto, fallbackCity = fallbackCity)
            weatherDao.saveWeather(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshWeatherByCity(cityName: String): Result<WeatherCacheEntity> {
        val cleanCity = cityName.trim()
        if (cleanCity.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kota tidak boleh kosong"))
        }
        val apiKey = BuildConfig.WEATHER_API_KEY
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Konfigurasi kunci API cuaca belum tersedia"))
        }

        return try {
            val dto = apiService.getWeatherByCity(
                city = cleanCity,
                apiKey = apiKey
            )
            val entity = mapDtoToEntity(dto, fallbackCity = cleanCity)
            weatherDao.saveWeather(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshWeatherByCurrentLocation(): Result<WeatherCacheEntity> {
        val apiKey = BuildConfig.WEATHER_API_KEY
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Konfigurasi kunci API cuaca belum tersedia"))
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm != null && !LocationManagerCompat.isLocationEnabled(lm)) {
            return Result.failure(IllegalStateException("GPS / Lokasi perangkat sedang nonaktif. Aktifkan lokasi atau pilih kota manual."))
        }

        val location = resolveBestLocation()
            ?: return Result.failure(IllegalStateException("Lokasi belum terdeteksi. Pastikan GPS aktif atau pilih kota lewat pencarian."))

        return refreshWeatherByCoords(
            lat = location.latitude,
            lon = location.longitude,
            fallbackCity = "Lokasi Saat Ini"
        )
    }

    private suspend fun resolveBestLocation(): Location? {
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!coarseGranted) return null

        // 1. Fresh fix via FusedLocationProviderClient
        val fresh = withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine { cont ->
                val tokenSource = CancellationTokenSource()
                cont.invokeOnCancellation { tokenSource.cancel() }
                try {
                    val client = LocationServices.getFusedLocationProviderClient(context)
                    client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                        .addOnCanceledListener { if (cont.isActive) cont.resume(null) }
                } catch (_: SecurityException) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (fresh != null) return fresh

        // 2. Fallback to Fused lastLocation (instant when Play Services already has a recent fix)
        val lastFused = withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    LocationServices.getFusedLocationProviderClient(context).lastLocation
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                        .addOnCanceledListener { if (cont.isActive) cont.resume(null) }
                } catch (_: SecurityException) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (lastFused != null) return lastFused

        // 3. Fallback to system LocationManager last known network/passive location
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching null
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }.getOrNull()
    }

    private fun mapDtoToEntity(dto: WeatherResponseDto, fallbackCity: String): WeatherCacheEntity {
        val mainCondition = dto.weather?.firstOrNull()?.main ?: "Clouds"
        val clouds = dto.clouds?.all ?: 0
        val rainProb = when {
            mainCondition.contains("Rain", true) || mainCondition.contains("Thunderstorm", true) -> 90
            mainCondition.contains("Drizzle", true) -> 70
            clouds >= 80 -> 55
            else -> (clouds / 3).coerceIn(0, 40)
        }

        return WeatherCacheEntity(
            id = 1,
            cityName = dto.cityName?.ifBlank { fallbackCity } ?: fallbackCity,
            temperature = dto.main?.temp ?: 0.0,
            feelsLike = dto.main?.feelsLike ?: (dto.main?.temp ?: 0.0),
            humidity = dto.main?.humidity ?: 0,
            windSpeed = dto.wind?.speed ?: 0.0,
            weatherMain = mainCondition,
            weatherDescription = dto.weather?.firstOrNull()?.description
                ?.replaceFirstChar { it.uppercase() } ?: mainCondition,
            rainProbability = rainProb,
            lastUpdated = System.currentTimeMillis()
        )
    }
}
