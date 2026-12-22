package com.fitcast.cuacagaya.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.local.entity.SavedOutfitEntity
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WearLogEntity
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import com.fitcast.cuacagaya.data.preferences.UserPreferences
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.data.repository.CitySearchResult
import com.fitcast.cuacagaya.data.repository.WardrobeRepository
import com.fitcast.cuacagaya.data.repository.WearOutcome
import com.fitcast.cuacagaya.data.repository.WeatherRepository
import com.fitcast.cuacagaya.domain.engine.OutfitRecommendationEngine
import com.fitcast.cuacagaya.domain.engine.RecommendedOutfit
import com.fitcast.cuacagaya.domain.processor.ImageProcessor
import com.fitcast.cuacagaya.worker.MorningBriefingWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val activeOwnerId: String = OwnerIds.GUEST,
    val weather: WeatherCacheEntity? = null,
    val weatherError: String? = null,
    val recommendation: RecommendedOutfit? = null,
    val wardrobeItems: List<WardrobeItemEntity> = emptyList(),
    val favoriteOutfits: List<SavedOutfitEntity> = emptyList(),
    val totalCount: Int = 0,
    val readyCount: Int = 0,
    val laundryCount: Int = 0,
    val lockedCategories: Set<String> = emptySet(),
    val selectedStyle: String? = null,
    val selectedStudioSlot: String = WardrobeCategory.TOP,
    val combinationIndex: Int = 1,
    val totalCombinations: Int = 1,
    val isFavoriteOutfit: Boolean = false,
    val isLoadingWeather: Boolean = false,
    val isWearingOutfit: Boolean = false,
    val aiLookbookPath: String? = null,
    val isGeneratingLookbook: Boolean = false,
    val aiLookbookAvailable: Boolean = false,
    val lastWearOutcome: WearOutcome? = null,
    val shuffleNonce: Int = 0,
    val statusMessage: String? = null,
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val citySearchError: String? = null,
    val morningBriefingEnabled: Boolean = false,
    val morningBriefingHour: Int = 6,
    val morningBriefingMinute: Int = 0,
    val studioHintSeen: Boolean = true,
    val laundryHintSeen: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val weatherRepo: WeatherRepository,
    private val wardrobeRepo: WardrobeRepository,
    private val userPreferences: UserPreferencesRepository,
    private val engine: OutfitRecommendationEngine,
    private val imageProcessor: ImageProcessor? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(aiLookbookAvailable = imageProcessor?.isAiStudioConfigured() == true)
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var currentOwnerId: String = OwnerIds.GUEST
    private var currentItems: List<WardrobeItemEntity> = emptyList()
    private var lastWornByItemId: Map<Long, Long> = emptyMap()
    private val lockedItemsMap = mutableMapOf<String, WardrobeItemEntity>()
    private var citySearchJob: Job? = null
    private var startupWeatherChecked: Boolean = false

    init {
        viewModelScope.launch {
            userPreferences.preferences
                .flatMapLatest { prefs ->
                    val ownerChanged = currentOwnerId != prefs.activeOwnerId
                    currentOwnerId = prefs.activeOwnerId
                    if (ownerChanged) lockedItemsMap.clear()
                    combine(
                        weatherRepo.cachedWeather,
                        wardrobeRepo.observeAllItems(prefs.activeOwnerId),
                        wardrobeRepo.observeWearLogs(prefs.activeOwnerId),
                        wardrobeRepo.observeFavoriteOutfits(prefs.activeOwnerId)
                    ) { weather, items, wearLogs, favorites ->
                        CombinedHomeData(prefs, weather, items, wearLogs, favorites)
                    }
                }
                .collect { data ->
                    if (!startupWeatherChecked) {
                        startupWeatherChecked = true
                        maybeAutoRefreshWeather(data.prefs, data.weather)
                    }

                    currentItems = data.items
                    lastWornByItemId = buildLastWornMap(data.wearLogs)

                    // Drop locked items that were deleted or moved to laundry.
                    val cleanById = data.items.filter { it.isClean }.associateBy { it.id }
                    val validLocks = lockedItemsMap.filterValues { cleanById.containsKey(it.id) }
                    lockedItemsMap.clear()
                    lockedItemsMap.putAll(validLocks)

                    val rec = when {
                        data.weather != null -> engine.recommend(
                            weather = data.weather,
                            allItems = data.items,
                            lockedItems = lockedItemsMap,
                            preferredStyle = _uiState.value.selectedStyle,
                            lastWornAtByItemId = lastWornByItemId
                        )
                        data.items.isNotEmpty() -> engine.recommendWithoutWeather(
                            allItems = data.items,
                            lockedItems = lockedItemsMap,
                            preferredStyle = _uiState.value.selectedStyle,
                            lastWornAtByItemId = lastWornByItemId
                        )
                        else -> null
                    }

                    val cleanCount = data.items.count { it.isClean }
                    val dirtyCount = data.items.count { !it.isClean }
                    val combos = computeCombinationSlots(data.items)
                    val recItemIds = rec?.let {
                        listOfNotNull(it.top?.id, it.bottom?.id, it.outer?.id, it.shoes?.id).joinToString(",")
                    }.orEmpty()
                    val isFav = recItemIds.isNotBlank() && data.favorites.any { it.itemIds == recItemIds }

                    _uiState.update { state ->
                        state.copy(
                            activeOwnerId = data.prefs.activeOwnerId,
                            weather = data.weather,
                            recommendation = rec,
                            wardrobeItems = data.items,
                            favoriteOutfits = data.favorites,
                            totalCount = data.items.size,
                            readyCount = cleanCount,
                            laundryCount = dirtyCount,
                            lockedCategories = lockedItemsMap.keys.toSet(),
                            totalCombinations = combos,
                            combinationIndex = state.combinationIndex.coerceIn(1, combos),
                            isFavoriteOutfit = isFav,
                            morningBriefingEnabled = data.prefs.morningBriefingEnabled,
                            morningBriefingHour = data.prefs.morningBriefingHour,
                            morningBriefingMinute = data.prefs.morningBriefingMinute,
                            studioHintSeen = data.prefs.studioHintSeen,
                            laundryHintSeen = data.prefs.laundryHintSeen
                        )
                    }
                }
        }
    }

    private fun maybeAutoRefreshWeather(prefs: UserPreferences, cached: WeatherCacheEntity?) {
        val isStale = cached == null ||
            (System.currentTimeMillis() - cached.lastUpdated) > STALE_WEATHER_MILLIS
        if (!isStale) return

        val savedCity = prefs.lastCityName?.trim()?.takeIf { it.isNotBlank() }
        val fallbackCity = cached?.cityName?.trim()?.takeIf { it.isNotBlank() }
        when {
            savedCity != null -> autoRefreshSilently { weatherRepo.refreshWeatherByCity(savedCity) }
            weatherRepo.hasLocationPermission() -> autoRefreshSilently { weatherRepo.refreshWeatherByCurrentLocation() }
            fallbackCity != null -> autoRefreshSilently { weatherRepo.refreshWeatherByCity(fallbackCity) }
        }
    }

    private fun autoRefreshSilently(action: suspend () -> Result<WeatherCacheEntity>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true) }
            val result = action()
            result.onSuccess { entity ->
                userPreferences.setLastCityName(entity.cityName)
            }
            _uiState.update { state ->
                state.copy(
                    isLoadingWeather = false,
                    weatherError = if (result.isFailure) "Offline" else null
                )
            }
        }
    }

    private data class CombinedHomeData(
        val prefs: UserPreferences,
        val weather: WeatherCacheEntity?,
        val items: List<WardrobeItemEntity>,
        val wearLogs: List<WearLogEntity>,
        val favorites: List<SavedOutfitEntity>
    )

    private fun buildLastWornMap(logs: List<WearLogEntity>): Map<Long, Long> {
        val map = mutableMapOf<Long, Long>()
        for (log in logs) {
            val prev = map[log.itemId]
            if (prev == null || log.wornAt > prev) {
                map[log.itemId] = log.wornAt
            }
        }
        return map
    }

    private fun computeCombinationSlots(items: List<WardrobeItemEntity>): Int {
        val clean = items.filter { it.isClean }
        val tops = clean.count { it.category == WardrobeCategory.TOP }
        val bottoms = clean.count { it.category == WardrobeCategory.BOTTOM }
        val shoes = clean.count { it.category == WardrobeCategory.SHOES }
        if (tops == 0 || bottoms == 0 || shoes == 0) return 1
        return (tops * bottoms).coerceIn(1, 6)
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update {
                it.copy(citySearchResults = emptyList(), isSearchingCities = false, citySearchError = null)
            }
            return
        }
        citySearchJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isSearchingCities = true, citySearchError = null) }
            val result = weatherRepo.searchCities(trimmed)
            result.onSuccess { list ->
                _uiState.update {
                    it.copy(citySearchResults = list, isSearchingCities = false, citySearchError = null)
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        citySearchResults = emptyList(),
                        isSearchingCities = false,
                        citySearchError = "Gagal mencari kota. Periksa koneksi internet."
                    )
                }
            }
        }
    }

    fun clearCitySearch() {
        citySearchJob?.cancel()
        _uiState.update {
            it.copy(citySearchResults = emptyList(), isSearchingCities = false, citySearchError = null)
        }
    }

    fun selectSearchedCity(city: CitySearchResult) = viewModelScope.launch {
        clearCitySearch()
        _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
        val result = weatherRepo.refreshWeatherByCoords(city.lat, city.lon, fallbackCity = city.name)
        result.onSuccess { entity ->
            userPreferences.setLastCityName(entity.cityName)
        }
        _uiState.update { state ->
            state.copy(
                isLoadingWeather = false,
                weatherError = if (result.isFailure) "Gagal memuat cuaca ${city.name}" else null,
                statusMessage = if (result.isFailure) {
                    if (state.weather != null) "Gagal memuat ${city.name}, menampilkan data terakhir"
                    else "Gagal memuat cuaca ${city.name}. Periksa koneksi internet."
                } else {
                    "Cuaca ${city.name} diperbarui"
                }
            )
        }
    }

    fun refreshWeatherByGps() = viewModelScope.launch {
        _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
        val result = weatherRepo.refreshWeatherByCurrentLocation()
        result.onSuccess { entity ->
            userPreferences.setLastCityName(entity.cityName)
        }
        _uiState.update { state ->
            val errDetail = result.exceptionOrNull()?.message
            state.copy(
                isLoadingWeather = false,
                weatherError = if (result.isFailure) errDetail ?: "Gagal memperbarui lokasi cuaca" else null,
                statusMessage = if (result.isFailure) {
                    errDetail ?: if (state.weather != null) "Offline: menampilkan data cuaca terakhir"
                    else "Gagal memuat cuaca. Pilih kota lewat pencarian."
                } else {
                    "Lokasi & cuaca diperbarui"
                }
            )
        }
    }

    fun refreshWeatherByCity(city: String) = viewModelScope.launch {
        _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
        val result = weatherRepo.refreshWeatherByCity(city)
        result.onSuccess { entity ->
            userPreferences.setLastCityName(entity.cityName)
        }
        _uiState.update { state ->
            state.copy(
                isLoadingWeather = false,
                weatherError = if (result.isFailure) "Gagal memuat cuaca untuk $city" else null,
                statusMessage = if (result.isFailure) {
                    if (state.weather != null) "Gagal memuat $city, menampilkan data terakhir"
                    else "Gagal memuat cuaca $city. Periksa koneksi internet."
                } else {
                    "Cuaca $city diperbarui"
                }
            )
        }
    }

    fun updateMorningBriefing(context: Context, enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch {
        userPreferences.setMorningBriefing(enabled, hour, minute)
        if (enabled) {
            MorningBriefingWorker.scheduleDailyMorning(context, hour, minute)
            val hh = hour.toString().padStart(2, '0')
            val mm = minute.toString().padStart(2, '0')
            _uiState.update { it.copy(statusMessage = "Ringkasan harian dijadwalkan pukul $hh.$mm") }
        } else {
            MorningBriefingWorker.cancelDailyMorning(context)
            _uiState.update { it.copy(statusMessage = "Ringkasan harian dinonaktifkan") }
        }
    }

    fun dismissStudioHint() = viewModelScope.launch {
        userPreferences.setStudioHintSeen(true)
    }

    fun dismissLaundryHint() = viewModelScope.launch {
        userPreferences.setLaundryHintSeen(true)
    }

    fun toggleLock(category: String, item: WardrobeItemEntity?) {
        if (item == null) return
        if (lockedItemsMap.containsKey(category)) {
            lockedItemsMap.remove(category)
        } else {
            lockedItemsMap[category] = item
        }
        _uiState.update {
            it.copy(
                selectedStudioSlot = category,
                lockedCategories = lockedItemsMap.keys.toSet()
            )
        }
    }

    fun selectStudioSlot(category: String) {
        _uiState.update { it.copy(selectedStudioSlot = category) }
    }

    fun selectItemForOutfit(item: WardrobeItemEntity) {
        val currentRec = _uiState.value.recommendation ?: RecommendedOutfit(
            top = null,
            bottom = null,
            outer = null,
            shoes = null,
            weatherAdvice = "",
            bringUmbrella = false,
            harmonyLabel = ""
        )
        val updated = when (item.category) {
            WardrobeCategory.TOP -> currentRec.copy(top = item)
            WardrobeCategory.BOTTOM -> currentRec.copy(bottom = item)
            WardrobeCategory.OUTER -> currentRec.copy(outer = item)
            WardrobeCategory.SHOES -> currentRec.copy(shoes = item)
            else -> currentRec
        }
        val missing = buildList {
            if (updated.top == null) add(WardrobeCategory.TOP)
            if (updated.bottom == null) add(WardrobeCategory.BOTTOM)
            if (updated.shoes == null) add(WardrobeCategory.SHOES)
        }
        val harmony = resolveHarmonyLabel(updated.top, updated.bottom)
        lockedItemsMap[item.category] = item
        val nextRec = updated.copy(harmonyLabel = harmony, missingCategories = missing)
        val recItemIds = listOfNotNull(nextRec.top?.id, nextRec.bottom?.id, nextRec.outer?.id, nextRec.shoes?.id).joinToString(",")
        _uiState.update { state ->
            val isFav = recItemIds.isNotBlank() && state.favoriteOutfits.any { it.itemIds == recItemIds }
            state.copy(
                recommendation = nextRec,
                selectedStudioSlot = item.category,
                lockedCategories = lockedItemsMap.keys.toSet(),
                isFavoriteOutfit = isFav,
                aiLookbookPath = null
            )
        }
    }

    fun setStyleFilter(style: String?) {
        _uiState.update { it.copy(selectedStyle = style) }
        shuffleOutfit()
    }

    fun shuffleOutfit() {
        if (currentItems.isEmpty()) return
        val currentRec = _uiState.value.recommendation
        val unlockedCurrentIds = buildSet {
            currentRec?.top?.takeIf { !lockedItemsMap.containsKey(WardrobeCategory.TOP) }?.let { add(it.id) }
            currentRec?.bottom?.takeIf { !lockedItemsMap.containsKey(WardrobeCategory.BOTTOM) }?.let { add(it.id) }
            currentRec?.outer?.takeIf { !lockedItemsMap.containsKey(WardrobeCategory.OUTER) }?.let { add(it.id) }
            currentRec?.shoes?.takeIf { !lockedItemsMap.containsKey(WardrobeCategory.SHOES) }?.let { add(it.id) }
        }
        val weather = _uiState.value.weather
        val newRec = if (weather != null) {
            engine.recommend(
                weather = weather,
                allItems = currentItems,
                lockedItems = lockedItemsMap,
                preferredStyle = _uiState.value.selectedStyle,
                lastWornAtByItemId = lastWornByItemId,
                excludeItemIds = unlockedCurrentIds
            )
        } else {
            engine.recommendWithoutWeather(
                allItems = currentItems,
                lockedItems = lockedItemsMap,
                preferredStyle = _uiState.value.selectedStyle,
                lastWornAtByItemId = lastWornByItemId,
                excludeItemIds = unlockedCurrentIds
            )
        }
        val recItemIds = listOfNotNull(newRec.top?.id, newRec.bottom?.id, newRec.outer?.id, newRec.shoes?.id).joinToString(",")
        _uiState.update { state ->
            val nextIndex = (state.combinationIndex % state.totalCombinations.coerceAtLeast(1)) + 1
            val isFav = recItemIds.isNotBlank() && state.favoriteOutfits.any { it.itemIds == recItemIds }
            state.copy(
                recommendation = newRec,
                combinationIndex = nextIndex,
                shuffleNonce = state.shuffleNonce + 1,
                isFavoriteOutfit = isFav,
                aiLookbookPath = null
            )
        }
    }

    fun generateAiStudioLookbook() = viewModelScope.launch {
        val processor = imageProcessor ?: return@launch
        if (_uiState.value.isGeneratingLookbook) return@launch
        val rec = _uiState.value.recommendation
        val items = listOfNotNull(rec?.outer, rec?.top, rec?.bottom, rec?.shoes)
            .ifEmpty { _uiState.value.wardrobeItems.filter { it.isClean }.take(4) }
        if (items.isEmpty()) return@launch

        val isRainy = rec?.bringUmbrella == true || (_uiState.value.weather?.rainProbability ?: 0) >= 50
        _uiState.update { it.copy(isGeneratingLookbook = true) }
        val result = processor.generateStudioLookbook(items, isRainy)
        result.onSuccess { path ->
            _uiState.update {
                it.copy(
                    aiLookbookPath = path,
                    isGeneratingLookbook = false,
                    statusMessage = "AI Studio Lookbook berhasil dirender"
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isGeneratingLookbook = false,
                    statusMessage = err.message ?: "Gagal merender AI Studio Lookbook"
                )
            }
        }
    }

    fun toggleFavoriteOutfit() = viewModelScope.launch {
        val rec = _uiState.value.recommendation ?: return@launch
        val ids = listOfNotNull(rec.top?.id, rec.bottom?.id, rec.outer?.id, rec.shoes?.id)
        if (ids.isEmpty()) return@launch
        val itemIdsKey = ids.joinToString(",")
        val nextFav = !_uiState.value.isFavoriteOutfit
        if (nextFav) {
            wardrobeRepo.deleteFavoriteByItemIds(currentOwnerId, itemIdsKey)
            wardrobeRepo.saveOutfit(
                SavedOutfitEntity(
                    ownerId = currentOwnerId,
                    outfitName = "Favorit ${_uiState.value.weather?.cityName ?: "Outfit"}",
                    itemIds = itemIdsKey,
                    topId = rec.top?.id,
                    bottomId = rec.bottom?.id,
                    outerId = rec.outer?.id,
                    shoesId = rec.shoes?.id,
                    isFavorite = true,
                    targetWeather = _uiState.value.weather?.weatherMain.orEmpty()
                )
            )
        } else {
            wardrobeRepo.deleteFavoriteByItemIds(currentOwnerId, itemIdsKey)
        }
        _uiState.update {
            it.copy(
                isFavoriteOutfit = nextFav,
                statusMessage = if (nextFav) "Padanan disimpan ke Favorit" else "Dihapus dari Favorit"
            )
        }
    }

    fun wearCurrentOutfit() = viewModelScope.launch {
        if (_uiState.value.isWearingOutfit) return@launch
        val rec = _uiState.value.recommendation ?: return@launch
        val worn = listOfNotNull(rec.top, rec.bottom, rec.outer, rec.shoes)
        if (worn.isEmpty()) return@launch

        _uiState.update { it.copy(isWearingOutfit = true) }
        try {
            val outcome = wardrobeRepo.wearItemsForDate(currentOwnerId, worn)
            if (outcome.newlyWornItemIds.isNotEmpty()) {
                wardrobeRepo.saveOutfit(
                    SavedOutfitEntity(
                        ownerId = currentOwnerId,
                        outfitName = "Outfit ${_uiState.value.weather?.cityName ?: "Harian"}",
                        itemIds = worn.joinToString(",") { it.id.toString() },
                        topId = rec.top?.id,
                        bottomId = rec.bottom?.id,
                        outerId = rec.outer?.id,
                        shoesId = rec.shoes?.id,
                        isFavorite = false,
                        targetWeather = _uiState.value.weather?.weatherMain.orEmpty()
                    )
                )
            }
            val msg = when {
                outcome.newlyWornItemIds.isEmpty() -> "Semua item pada padanan ini sudah dicatat hari ini"
                outcome.alreadyWornCount > 0 -> "Dicatat (${outcome.newlyWornItemIds.size} item baru hari ini)"
                else -> "Padanan dicatat dipakai hari ini"
            }
            _uiState.update {
                it.copy(
                    isWearingOutfit = false,
                    lastWearOutcome = outcome.takeIf { o -> o.newlyWornItemIds.isNotEmpty() },
                    statusMessage = msg
                )
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    isWearingOutfit = false,
                    statusMessage = "Gagal mencatat pemakaian outfit"
                )
            }
        }
    }

    fun undoLastWear() = viewModelScope.launch {
        val outcome = _uiState.value.lastWearOutcome ?: return@launch
        wardrobeRepo.undoWearForDate(currentOwnerId, outcome.newlyWornItemIds, outcome.dateKey)
        _uiState.update {
            it.copy(
                lastWearOutcome = null,
                statusMessage = "Catatan pemakaian hari ini dibatalkan"
            )
        }
    }

    fun clearMessage() = _uiState.update { it.copy(statusMessage = null) }

    private fun resolveHarmonyLabel(top: WardrobeItemEntity?, bottom: WardrobeItemEntity?): String {
        if (top == null || bottom == null) return ""
        return when {
            top.colorTone == ColorTone.NEUTRAL || bottom.colorTone == ColorTone.NEUTRAL -> "Harmoni Netral"
            top.colorTone != bottom.colorTone -> "Harmoni Kontras Seimbang"
            else -> "Harmoni Senada"
        }
    }

    companion object {
        private const val STALE_WEATHER_MILLIS = 30L * 60L * 1000L
    }
}
