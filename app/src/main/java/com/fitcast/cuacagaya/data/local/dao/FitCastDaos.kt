package com.fitcast.cuacagaya.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.local.entity.SavedOutfitEntity
import com.fitcast.cuacagaya.data.local.entity.UserAccountEntity
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WearLogEntity
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeDao {
    @Query("SELECT * FROM wardrobe_items WHERE ownerId = :ownerId ORDER BY createdAt DESC, id DESC")
    fun getAllItems(ownerId: String): Flow<List<WardrobeItemEntity>>

    @Query("SELECT * FROM wardrobe_items WHERE ownerId = :ownerId")
    suspend fun getAllItemsOnce(ownerId: String): List<WardrobeItemEntity>

    @Query("SELECT * FROM wardrobe_items WHERE ownerId = :ownerId AND isClean = 0 ORDER BY wearCount DESC, id DESC")
    fun getDirtyItems(ownerId: String): Flow<List<WardrobeItemEntity>>

    @Query(
        "SELECT * FROM wardrobe_items WHERE ownerId = :ownerId AND isClean = 1 AND lastWashedAt IS NOT NULL " +
            "ORDER BY lastWashedAt DESC"
    )
    fun getRecentlyWashedItems(ownerId: String): Flow<List<WardrobeItemEntity>>

    @Query("SELECT COUNT(*) FROM wardrobe_items WHERE ownerId = :ownerId")
    suspend fun getItemCount(ownerId: String): Int

    @Query("SELECT * FROM wardrobe_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: Long): WardrobeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: WardrobeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WardrobeItemEntity>)

    @Update
    suspend fun updateItem(item: WardrobeItemEntity)

    @Delete
    suspend fun deleteItem(item: WardrobeItemEntity)

    @Query("UPDATE wardrobe_items SET isClean = 1, wearCount = 0, lastWashedAt = :washedAt WHERE id = :itemId AND ownerId = :ownerId")
    suspend fun markItemWashed(ownerId: String, itemId: Long, washedAt: Long)

    @Query("UPDATE wardrobe_items SET isClean = 1, wearCount = 0, lastWashedAt = :washedAt WHERE ownerId = :ownerId AND isClean = 0")
    suspend fun markAllWashed(ownerId: String, washedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOutfit(outfit: SavedOutfitEntity): Long

    @Query("SELECT * FROM saved_outfits WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun getSavedOutfits(ownerId: String): Flow<List<SavedOutfitEntity>>

    @Query("SELECT * FROM saved_outfits WHERE ownerId = :ownerId AND isFavorite = 1 ORDER BY createdAt DESC")
    fun getFavoriteOutfits(ownerId: String): Flow<List<SavedOutfitEntity>>

    @Query("DELETE FROM saved_outfits WHERE id = :outfitId AND ownerId = :ownerId")
    suspend fun deleteOutfit(ownerId: String, outfitId: Long)

    @Query("DELETE FROM saved_outfits WHERE ownerId = :ownerId AND isFavorite = 1 AND itemIds = :itemIds")
    suspend fun deleteFavoriteByItemIds(ownerId: String, itemIds: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWearLog(log: WearLogEntity): Long

    @Query("SELECT * FROM wear_logs WHERE ownerId = :ownerId ORDER BY wornAt DESC")
    fun observeWearLogs(ownerId: String): Flow<List<WearLogEntity>>

    @Query("SELECT * FROM wear_logs WHERE ownerId = :ownerId AND dateKey = :dateKey")
    suspend fun getWearLogsForDate(ownerId: String, dateKey: String): List<WearLogEntity>

    @Query("DELETE FROM wear_logs WHERE ownerId = :ownerId AND itemId = :itemId AND dateKey = :dateKey")
    suspend fun deleteWearLog(ownerId: String, itemId: Long, dateKey: String): Int

    @Query("DELETE FROM wear_logs WHERE ownerId = :ownerId AND itemId = :itemId")
    suspend fun deleteWearLogsForItem(ownerId: String, itemId: Long)

    @Query("UPDATE wardrobe_items SET ownerId = :targetOwnerId WHERE ownerId = :sourceOwnerId")
    suspend fun reassignItemsOwner(sourceOwnerId: String, targetOwnerId: String)

    @Query("UPDATE saved_outfits SET ownerId = :targetOwnerId WHERE ownerId = :sourceOwnerId")
    suspend fun reassignOutfitsOwner(sourceOwnerId: String, targetOwnerId: String)

    @Query("UPDATE OR IGNORE wear_logs SET ownerId = :targetOwnerId WHERE ownerId = :sourceOwnerId")
    suspend fun reassignWearLogsOwner(sourceOwnerId: String, targetOwnerId: String)

    @Query("DELETE FROM wear_logs WHERE ownerId = :sourceOwnerId")
    suspend fun deleteRemainingWearLogs(sourceOwnerId: String)

    @Transaction
    suspend fun migrateOwnerData(sourceOwnerId: String = OwnerIds.GUEST, targetOwnerId: String) {
        if (sourceOwnerId == targetOwnerId || targetOwnerId.isBlank()) return
        reassignItemsOwner(sourceOwnerId, targetOwnerId)
        reassignOutfitsOwner(sourceOwnerId, targetOwnerId)
        reassignWearLogsOwner(sourceOwnerId, targetOwnerId)
        deleteRemainingWearLogs(sourceOwnerId)
    }

    @Query("DELETE FROM wardrobe_items WHERE ownerId = :ownerId")
    suspend fun deleteAllItemsForOwner(ownerId: String)

    @Query("DELETE FROM saved_outfits WHERE ownerId = :ownerId")
    suspend fun deleteAllOutfitsForOwner(ownerId: String)

    @Query("DELETE FROM wear_logs WHERE ownerId = :ownerId")
    suspend fun deleteAllWearLogsForOwner(ownerId: String)

    @Transaction
    suspend fun deleteAllForOwner(ownerId: String) {
        deleteAllWearLogsForOwner(ownerId)
        deleteAllOutfitsForOwner(ownerId)
        deleteAllItemsForOwner(ownerId)
    }
}

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_cache WHERE id = 1")
    fun observeWeather(): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE id = 1")
    suspend fun getCachedWeather(): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWeather(weather: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache")
    suspend fun clearWeatherCache()
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE uid = :uid LIMIT 1")
    suspend fun getByUid(uid: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: UserAccountEntity)

    @Query("DELETE FROM user_accounts WHERE uid = :uid")
    suspend fun deleteByUid(uid: String)
}
