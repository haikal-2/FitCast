package com.fitcast.cuacagaya.domain.engine

import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OutfitRecommendationEngineTest {

    private val engine = OutfitRecommendationEngine()

    private val sampleItems = listOf(
        WardrobeItemEntity(
            id = 1,
            name = "Kaos Katun Putih",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.LIGHT,
            style = OutfitStyle.CASUAL,
            colorHex = "#F8FAFC",
            colorTone = ColorTone.NEUTRAL,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 2,
            name = "Kemeja Flanel Tebal",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.FORMAL,
            colorHex = "#1D4ED8",
            colorTone = ColorTone.COOL,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 3,
            name = "Kaos Kotor",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.LIGHT,
            style = OutfitStyle.CASUAL,
            colorHex = "#000000",
            colorTone = ColorTone.NEUTRAL,
            isClean = false
        ),
        WardrobeItemEntity(
            id = 4,
            name = "Celana Cargo Hitam",
            category = WardrobeCategory.BOTTOM,
            warmthLevel = WarmthLevel.MEDIUM,
            style = OutfitStyle.CASUAL,
            colorHex = "#0F172A",
            colorTone = ColorTone.NEUTRAL,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 5,
            name = "Hoodie Abu Tua",
            category = WardrobeCategory.OUTER,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.CASUAL,
            colorHex = "#475569",
            colorTone = ColorTone.NEUTRAL,
            suitableForRain = false,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 6,
            name = "Sneakers Putih",
            category = WardrobeCategory.SHOES,
            warmthLevel = WarmthLevel.LIGHT,
            style = OutfitStyle.CASUAL,
            colorHex = "#E2E8F0",
            colorTone = ColorTone.NEUTRAL,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 7,
            name = "Jaket Parasut Hujan",
            category = WardrobeCategory.OUTER,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.SPORT,
            colorHex = "#0F766E",
            colorTone = ColorTone.COOL,
            suitableForRain = true,
            isClean = true
        ),
        WardrobeItemEntity(
            id = 8,
            name = "Celana Chino Formal",
            category = WardrobeCategory.BOTTOM,
            warmthLevel = WarmthLevel.MEDIUM,
            style = OutfitStyle.FORMAL,
            colorHex = "#C2B280",
            colorTone = ColorTone.WARM,
            isClean = true
        )
    )

    @Test
    fun `rainy weather prioritizes rain-suitable outer and recommends umbrella`() {
        val rainyWeather = WeatherCacheEntity(
            cityName = "Bogor",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 88,
            windSpeed = 4.0,
            weatherMain = "Rain",
            weatherDescription = "Hujan ringan",
            rainProbability = 90
        )

        val result = engine.recommend(rainyWeather, sampleItems, random = Random(42))

        assertTrue(result.bringUmbrella)
        assertTrue(result.isComplete)
        assertEquals(7L, result.outer?.id)
        assertNotNull(result.top)
        assertNotNull(result.bottom)
        assertNotNull(result.shoes)
        assertTrue(result.weatherAdvice.contains("payung", ignoreCase = true))
    }

    @Test
    fun `hot clear weather at 27C or above picks light top and skips outer`() {
        val hotWeather = WeatherCacheEntity(
            cityName = "Jakarta",
            temperature = 27.0,
            feelsLike = 29.0,
            humidity = 65,
            windSpeed = 2.0,
            weatherMain = "Clear",
            weatherDescription = "Cerah",
            rainProbability = 10
        )

        val result = engine.recommend(hotWeather, sampleItems, random = Random(7))

        assertFalse(result.bringUmbrella)
        assertNull(result.outer)
        assertEquals(1L, result.top?.id)
        assertTrue(result.isComplete)
    }

    @Test
    fun `cold dry weather below 20C picks heavy top and includes outer without umbrella`() {
        val coldWeather = WeatherCacheEntity(
            cityName = "Lembang",
            temperature = 18.0,
            feelsLike = 17.0,
            humidity = 75,
            windSpeed = 3.5,
            weatherMain = "Clouds",
            weatherDescription = "Sejuk berawan",
            rainProbability = 20
        )

        val result = engine.recommend(coldWeather, sampleItems, random = Random(99))

        assertFalse(result.bringUmbrella)
        assertNotNull(result.outer)
        assertEquals(2L, result.top?.id)
        assertTrue(result.weatherAdvice.contains("sejuk", ignoreCase = true))
    }

    @Test
    fun `dirty items are strictly excluded even when all items are dirty`() {
        val mildWeather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 70,
            windSpeed = 2.0,
            weatherMain = "Clouds",
            weatherDescription = "Berawan",
            rainProbability = 20
        )

        repeat(10) { idx ->
            val result = engine.recommend(mildWeather, sampleItems, random = Random(idx))
            assertNotEquals(3L, result.top?.id)
        }

        val allDirty = sampleItems.map { it.copy(isClean = false) }
        val dirtyResult = engine.recommend(mildWeather, allDirty, random = Random(1))
        assertNull(dirtyResult.top)
        assertNull(dirtyResult.bottom)
        assertNull(dirtyResult.shoes)
        assertFalse(dirtyResult.isComplete)
        assertEquals(
            listOf(WardrobeCategory.TOP, WardrobeCategory.BOTTOM, WardrobeCategory.SHOES),
            dirtyResult.missingCategories
        )
    }

    @Test
    fun `missing required categories are explicitly listed`() {
        val onlyTop = listOf(sampleItems.first())
        val weather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 23.0,
            feelsLike = 23.0,
            humidity = 75,
            windSpeed = 2.0,
            weatherMain = "Clouds",
            weatherDescription = "Berawan",
            rainProbability = 20
        )

        val result = engine.recommend(weather, onlyTop, random = Random(1))

        assertNotNull(result.top)
        assertNull(result.bottom)
        assertNull(result.shoes)
        assertFalse(result.isComplete)
        assertEquals(listOf(WardrobeCategory.BOTTOM, WardrobeCategory.SHOES), result.missingCategories)
        assertTrue(result.weatherAdvice.contains("Bawahan"))
        assertTrue(result.weatherAdvice.contains("Sepatu"))
    }

    @Test
    fun `locked clean items are always preserved across shuffles`() {
        val hotWeather = WeatherCacheEntity(
            cityName = "Surabaya",
            temperature = 34.0,
            feelsLike = 37.0,
            humidity = 60,
            windSpeed = 3.0,
            weatherMain = "Clear",
            weatherDescription = "Cerah",
            rainProbability = 5
        )
        val lockedTop = sampleItems[1]
        val lockedOuter = sampleItems[4]

        repeat(10) { idx ->
            val result = engine.recommend(
                weather = hotWeather,
                allItems = sampleItems,
                lockedItems = mapOf(
                    WardrobeCategory.TOP to lockedTop,
                    WardrobeCategory.OUTER to lockedOuter
                ),
                random = Random(idx)
            )
            assertEquals(lockedTop.id, result.top?.id)
            assertEquals(lockedOuter.id, result.outer?.id)
        }
    }

    @Test
    fun `style filter prioritizes matching style items`() {
        val mildWeather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 23.0,
            feelsLike = 23.0,
            humidity = 70,
            windSpeed = 2.0,
            weatherMain = "Rain",
            weatherDescription = "Hujan ringan",
            rainProbability = 70
        )

        val items = listOf(
            WardrobeItemEntity(id = 10, name = "Kaos Casual", category = WardrobeCategory.TOP, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.CASUAL, colorHex = "#FFFFFF", colorTone = ColorTone.NEUTRAL),
            WardrobeItemEntity(id = 11, name = "Kemeja Formal", category = WardrobeCategory.TOP, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.FORMAL, colorHex = "#FFFFFF", colorTone = ColorTone.NEUTRAL),
            WardrobeItemEntity(id = 12, name = "Jeans Casual", category = WardrobeCategory.BOTTOM, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.CASUAL, colorHex = "#0F172A", colorTone = ColorTone.NEUTRAL),
            WardrobeItemEntity(id = 13, name = "Chino Formal", category = WardrobeCategory.BOTTOM, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.FORMAL, colorHex = "#0F172A", colorTone = ColorTone.NEUTRAL),
            WardrobeItemEntity(id = 14, name = "Sepatu Casual", category = WardrobeCategory.SHOES, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.CASUAL, colorHex = "#FFFFFF", colorTone = ColorTone.NEUTRAL),
            WardrobeItemEntity(id = 15, name = "Loafer Formal", category = WardrobeCategory.SHOES, warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.FORMAL, colorHex = "#1E293B", colorTone = ColorTone.NEUTRAL)
        )

        repeat(10) { idx ->
            val result = engine.recommend(
                weather = mildWeather,
                allItems = items,
                preferredStyle = OutfitStyle.FORMAL,
                random = Random(idx)
            )
            assertEquals(11L, result.top?.id)
            assertEquals(13L, result.bottom?.id)
            assertEquals(15L, result.shoes?.id)
        }
    }

    @Test
    fun `items worn least recently are prioritized over recently worn items`() {
        val weather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 65,
            windSpeed = 2.0,
            weatherMain = "Clouds",
            weatherDescription = "Berawan",
            rainProbability = 10
        )
        val recentTop = WardrobeItemEntity(
            id = 20,
            name = "Kaos A",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.MEDIUM,
            style = OutfitStyle.CASUAL,
            colorHex = "#FFFFFF",
            colorTone = ColorTone.NEUTRAL
        )
        val unwornTop = WardrobeItemEntity(
            id = 21,
            name = "Kaos B",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.MEDIUM,
            style = OutfitStyle.CASUAL,
            colorHex = "#FFFFFF",
            colorTone = ColorTone.NEUTRAL
        )
        val bottom = sampleItems.first { it.category == WardrobeCategory.BOTTOM }
        val shoes = sampleItems.first { it.category == WardrobeCategory.SHOES }

        val result = engine.recommend(
            weather = weather,
            allItems = listOf(recentTop, unwornTop, bottom, shoes),
            lastWornAtByItemId = mapOf(20L to 1_700_000_000_000L),
            random = Random(1)
        )

        assertEquals(21L, result.top?.id)
    }

    @Test
    fun `recommendWithoutWeather produces clean studio mix without fake weather advice`() {
        val result = engine.recommendWithoutWeather(
            allItems = sampleItems,
            preferredStyle = OutfitStyle.CASUAL,
            random = Random(3)
        )

        assertTrue(result.isComplete)
        assertFalse(result.bringUmbrella)
        assertEquals("", result.weatherAdvice)
        assertNotNull(result.top)
        assertNotNull(result.bottom)
        assertNotNull(result.shoes)
        assertNotEquals(3L, result.top?.id)
    }

    @Test
    fun `shuffle with excludeItemIds rotates to alternate unlocked clean items`() {
        val weather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 70,
            windSpeed = 2.0,
            weatherMain = "Clouds",
            weatherDescription = "Berawan",
            rainProbability = 10
        )

        val first = engine.recommend(weather = weather, allItems = sampleItems, random = Random(1))
        val excluded = setOfNotNull(first.top?.id, first.bottom?.id)
        val second = engine.recommend(
            weather = weather,
            allItems = sampleItems,
            excludeItemIds = excluded,
            random = Random(1)
        )

        assertNotEquals(first.top?.id, second.top?.id)
        assertNotEquals(first.bottom?.id, second.bottom?.id)
    }
}
