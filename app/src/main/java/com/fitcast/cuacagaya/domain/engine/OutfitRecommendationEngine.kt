package com.fitcast.cuacagaya.domain.engine

import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import kotlin.random.Random

data class RecommendedOutfit(
    val top: WardrobeItemEntity?,
    val bottom: WardrobeItemEntity?,
    val outer: WardrobeItemEntity?,
    val shoes: WardrobeItemEntity?,
    val weatherAdvice: String,
    val bringUmbrella: Boolean,
    val harmonyLabel: String,
    val missingCategories: List<String> = emptyList()
) {
    val isComplete: Boolean
        get() = missingCategories.isEmpty() && top != null && bottom != null && shoes != null
}

class OutfitRecommendationEngine {

    fun recommend(
        weather: WeatherCacheEntity,
        allItems: List<WardrobeItemEntity>,
        lockedItems: Map<String, WardrobeItemEntity> = emptyMap(),
        preferredStyle: String? = null,
        lastWornAtByItemId: Map<Long, Long> = emptyMap(),
        excludeItemIds: Set<Long> = emptySet(),
        random: Random = Random.Default
    ): RecommendedOutfit {
        val cleanItems = allItems.filter { it.isClean }

        val isRainy = weather.rainProbability >= 50 ||
            weather.weatherMain.contains("Rain", true) ||
            weather.weatherMain.contains("Drizzle", true) ||
            weather.weatherMain.contains("Thunderstorm", true)
        val isHot = weather.temperature >= 27.0
        val isCold = weather.temperature < 20.0

        val targetWarmth = when {
            isHot -> WarmthLevel.LIGHT
            isCold -> WarmthLevel.HEAVY
            else -> WarmthLevel.MEDIUM
        }

        val oldestWornRank = buildRecencyBonusMap(cleanItems, lastWornAtByItemId)

        fun pickCategory(cat: String, anchorColorTone: String? = null): WardrobeItemEntity? {
            lockedItems[cat]?.takeIf { it.isClean }?.let { return it }
            val candidates = cleanItems.filter { it.category == cat }
            if (candidates.isEmpty()) return null
            val hasAlternative = candidates.any { it.id !in excludeItemIds }

            val scored = candidates.map { item ->
                var score = 0
                if (item.warmthLevel == targetWarmth) score += 30
                else if (item.warmthLevel == WarmthLevel.MEDIUM) score += 15

                if (preferredStyle != null && item.style.equals(preferredStyle, ignoreCase = true)) {
                    score += 25
                }

                if (isRainy && item.suitableForRain) {
                    score += 25
                }

                if (anchorColorTone != null) {
                    score += colorHarmonyScore(anchorColorTone, item.colorTone)
                }

                if (hasAlternative && item.id in excludeItemIds) {
                    score -= 35
                }

                score += oldestWornRank[item.id] ?: 0
                score += random.nextInt(0, 7)
                item to score
            }
            return scored.maxByOrNull { it.second }?.first
        }

        val top = pickCategory(WardrobeCategory.TOP)
        val bottom = pickCategory(WardrobeCategory.BOTTOM, anchorColorTone = top?.colorTone)
        val shoes = pickCategory(WardrobeCategory.SHOES, anchorColorTone = bottom?.colorTone)

        val shouldIncludeOuter = when {
            lockedItems[WardrobeCategory.OUTER]?.isClean == true -> true
            isHot && !isRainy -> false
            isCold || isRainy -> true
            else -> cleanItems.any { it.category == WardrobeCategory.OUTER && it.warmthLevel != WarmthLevel.HEAVY }
        }
        val outer = if (shouldIncludeOuter) {
            pickCategory(WardrobeCategory.OUTER, anchorColorTone = top?.colorTone)
        } else {
            null
        }

        val missing = buildList {
            if (top == null) add(WardrobeCategory.TOP)
            if (bottom == null) add(WardrobeCategory.BOTTOM)
            if (shoes == null) add(WardrobeCategory.SHOES)
        }

        val tempInt = weather.temperature.toInt()
        val advice = when {
            missing.isNotEmpty() -> {
                val names = missing.joinToString(", ") { categoryDisplayName(it) }
                "Tambahkan $names bersih di lemari untuk melihat rekomendasi lengkap."
            }
            isRainy -> {
                val outerHint = if (outer != null) "Pakai ${outer.name} & siapkan payung." else "Siapkan outer tahan hujan atau payung."
                "Peluang hujan ${weather.rainProbability}% (${tempInt}°C). $outerHint"
            }
            isHot -> "Cuaca hangat (${tempInt}°C). Pilih bahan ringan tanpa outer agar tetap nyaman."
            isCold -> "Udara sejuk (${tempInt}°C). Gunakan pakaian tebal dan lapisan outer."
            else -> "Cuaca nyaman (${tempInt}°C). Padanan bahan sedang cocok untuk aktivitas hari ini."
        }

        val harmony = if (top != null && bottom != null) {
            when (colorHarmonyScore(top.colorTone, bottom.colorTone)) {
                30 -> "Harmoni Netral"
                25 -> "Harmoni Kontras Seimbang"
                else -> "Harmoni Senada"
            }
        } else {
            ""
        }

        return RecommendedOutfit(
            top = top,
            bottom = bottom,
            outer = outer,
            shoes = shoes,
            weatherAdvice = advice,
            bringUmbrella = isRainy,
            harmonyLabel = harmony,
            missingCategories = missing
        )
    }

    /**
     * Generates a clean outfit combination for Studio mixing even when weather has not been set yet,
     * without fabricating weather advice or rain alerts.
     */
    fun recommendWithoutWeather(
        allItems: List<WardrobeItemEntity>,
        lockedItems: Map<String, WardrobeItemEntity> = emptyMap(),
        preferredStyle: String? = null,
        lastWornAtByItemId: Map<Long, Long> = emptyMap(),
        excludeItemIds: Set<Long> = emptySet(),
        random: Random = Random.Default
    ): RecommendedOutfit {
        val neutralWeather = WeatherCacheEntity(
            cityName = "",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 65,
            windSpeed = 2.0,
            weatherMain = "Clouds",
            weatherDescription = "",
            rainProbability = 0
        )
        return recommend(
            weather = neutralWeather,
            allItems = allItems,
            lockedItems = lockedItems,
            preferredStyle = preferredStyle,
            lastWornAtByItemId = lastWornAtByItemId,
            excludeItemIds = excludeItemIds,
            random = random
        ).copy(
            weatherAdvice = "",
            bringUmbrella = false
        )
    }

    private fun buildRecencyBonusMap(
        items: List<WardrobeItemEntity>,
        lastWornAtByItemId: Map<Long, Long>
    ): Map<Long, Int> {
        if (items.isEmpty()) return emptyMap()
        val sortedOldestFirst = items.sortedBy { lastWornAtByItemId[it.id] ?: 0L }
        val maxIndex = (sortedOldestFirst.size - 1).coerceAtLeast(1)
        return sortedOldestFirst.mapIndexed { idx, item ->
            val bonus = if (lastWornAtByItemId[item.id] == null) {
                20
            } else {
                20 - (idx * 16 / maxIndex)
            }
            item.id to bonus
        }.toMap()
    }

    private fun colorHarmonyScore(toneA: String, toneB: String): Int {
        return when {
            toneA == ColorTone.NEUTRAL || toneB == ColorTone.NEUTRAL -> 30
            toneA != toneB -> 25
            else -> 15
        }
    }

    private fun categoryDisplayName(category: String): String = when (category) {
        WardrobeCategory.TOP -> "Atasan"
        WardrobeCategory.BOTTOM -> "Bawahan"
        WardrobeCategory.OUTER -> "Outer"
        WardrobeCategory.SHOES -> "Sepatu"
        else -> "Aksesoris"
    }
}
