package com.fitcast.cuacagaya.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object OwnerIds {
    const val GUEST = "guest"
}

object WardrobeCategory {
    const val TOP = "TOP"
    const val BOTTOM = "BOTTOM"
    const val OUTER = "OUTER"
    const val SHOES = "SHOES"
    const val ACCESSORY = "ACCESSORY"
    val ALL = listOf(TOP, OUTER, BOTTOM, SHOES, ACCESSORY)
}

object WarmthLevel {
    const val LIGHT = "LIGHT"
    const val MEDIUM = "MEDIUM"
    const val HEAVY = "HEAVY"
    val ALL = listOf(LIGHT, MEDIUM, HEAVY)
}

object OutfitStyle {
    const val CASUAL = "CASUAL"
    const val FORMAL = "FORMAL"
    const val SPORT = "SPORT"
    val ALL = listOf(CASUAL, FORMAL, SPORT)
}

object ColorTone {
    const val NEUTRAL = "NEUTRAL"
    const val WARM = "WARM"
    const val COOL = "COOL"
}

@Entity(
    tableName = "wardrobe_items",
    indices = [
        Index(value = ["ownerId"]),
        Index(value = ["ownerId", "isClean"])
    ]
)
data class WardrobeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String = OwnerIds.GUEST,
    val name: String,
    val category: String,
    val warmthLevel: String,
    val style: String = OutfitStyle.CASUAL,
    val styleTags: String = "",
    val colorName: String = "",
    val colorHex: String,
    val colorTone: String = ColorTone.NEUTRAL,
    val suitableForRain: Boolean = false,
    val imagePath: String = "",
    val thumbnailPath: String = "",
    val wearCount: Int = 0,
    val maxWearBeforeWash: Int = 2,
    val isClean: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastWashedAt: Long? = null
)

@Entity(
    tableName = "saved_outfits",
    indices = [Index(value = ["ownerId"])]
)
data class SavedOutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String = OwnerIds.GUEST,
    val outfitName: String,
    val itemIds: String = "",
    val topId: Long? = null,
    val bottomId: Long? = null,
    val outerId: Long? = null,
    val shoesId: Long? = null,
    val isFavorite: Boolean = false,
    val targetWeather: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wear_logs",
    indices = [
        Index(value = ["ownerId", "itemId", "dateKey"], unique = true),
        Index(value = ["ownerId", "dateKey"])
    ]
)
data class WearLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String = OwnerIds.GUEST,
    val itemId: Long,
    val dateKey: String,
    val wornAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1,
    val cityName: String,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherMain: String,
    val weatherDescription: String,
    val rainProbability: Int,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val provider: String = "fitcast",
    val createdAt: Long = System.currentTimeMillis()
)
