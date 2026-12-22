package com.fitcast.cuacagaya.data.repository

import com.fitcast.cuacagaya.data.local.dao.WardrobeDao
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.local.entity.SavedOutfitEntity
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WearLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class WearOutcome(
    val dateKey: String,
    val newlyWornItemIds: List<Long>,
    val alreadyWornCount: Int
)

class WardrobeRepository(private val dao: WardrobeDao) {
    fun observeAllItems(ownerId: String): Flow<List<WardrobeItemEntity>> = dao.getAllItems(ownerId)
    fun observeDirtyItems(ownerId: String): Flow<List<WardrobeItemEntity>> = dao.getDirtyItems(ownerId)
    fun observeRecentlyWashedItems(ownerId: String): Flow<List<WardrobeItemEntity>> = dao.getRecentlyWashedItems(ownerId)
    fun observeSavedOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> = dao.getSavedOutfits(ownerId)
    fun observeFavoriteOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> = dao.getFavoriteOutfits(ownerId)
    fun observeWearLogs(ownerId: String): Flow<List<WearLogEntity>> = dao.observeWearLogs(ownerId)

    suspend fun getAllItemsOnce(ownerId: String): List<WardrobeItemEntity> = dao.getAllItemsOnce(ownerId)
    suspend fun getItemById(itemId: Long): WardrobeItemEntity? = dao.getItemById(itemId)

    suspend fun addItem(item: WardrobeItemEntity): Long = dao.insertItem(item)
    suspend fun updateItem(item: WardrobeItemEntity) = dao.updateItem(item)

    suspend fun deleteItem(item: WardrobeItemEntity) {
        dao.deleteWearLogsForItem(item.ownerId, item.id)
        dao.deleteItem(item)
        deleteLocalImageFiles(item.imagePath, item.thumbnailPath)
    }

    suspend fun markItemWashed(ownerId: String, id: Long, washedAt: Long = System.currentTimeMillis()) {
        dao.markItemWashed(ownerId, id, washedAt)
    }

    suspend fun markAllWashed(ownerId: String, washedAt: Long = System.currentTimeMillis()) {
        dao.markAllWashed(ownerId, washedAt)
    }

    suspend fun saveOutfit(outfit: SavedOutfitEntity): Long = dao.saveOutfit(outfit)

    suspend fun deleteOutfit(ownerId: String, outfitId: Long) = dao.deleteOutfit(ownerId, outfitId)

    suspend fun deleteFavoriteByItemIds(ownerId: String, itemIds: String) =
        dao.deleteFavoriteByItemIds(ownerId, itemIds)

    suspend fun toggleLaundryStatus(item: WardrobeItemEntity, nowMillis: Long = System.currentTimeMillis()) {
        val updated = if (item.isClean) {
            item.copy(isClean = false, wearCount = item.maxWearBeforeWash.coerceAtLeast(1))
        } else {
            item.copy(isClean = true, wearCount = 0, lastWashedAt = nowMillis)
        }
        dao.updateItem(updated)
    }

    /**
     * Records wear once per item per local day. Items already worn on [dateKey] are skipped.
     */
    suspend fun wearItemsForDate(
        ownerId: String,
        items: List<WardrobeItemEntity>,
        dateKey: String = LocalDate.now().toString(),
        wornAt: Long = System.currentTimeMillis()
    ): WearOutcome {
        val newlyWornIds = mutableListOf<Long>()
        var alreadyWorn = 0
        val uniqueItems = items.distinctBy { it.id }

        for (item in uniqueItems) {
            val inserted = dao.insertWearLog(
                WearLogEntity(
                    ownerId = ownerId,
                    itemId = item.id,
                    dateKey = dateKey,
                    wornAt = wornAt
                )
            )
            if (inserted != -1L) {
                val maxWear = item.maxWearBeforeWash.coerceAtLeast(1)
                val nextWear = (item.wearCount + 1).coerceAtMost(maxWear)
                val stillClean = nextWear < maxWear
                dao.updateItem(item.copy(wearCount = nextWear, isClean = stillClean))
                newlyWornIds.add(item.id)
            } else {
                alreadyWorn++
            }
        }

        return WearOutcome(
            dateKey = dateKey,
            newlyWornItemIds = newlyWornIds,
            alreadyWornCount = alreadyWorn
        )
    }

    suspend fun undoWearForDate(
        ownerId: String,
        itemIds: List<Long>,
        dateKey: String
    ) {
        for (itemId in itemIds.distinct()) {
            val deleted = dao.deleteWearLog(ownerId, itemId, dateKey)
            if (deleted > 0) {
                val current = dao.getItemById(itemId) ?: continue
                val prevWear = (current.wearCount - 1).coerceAtLeast(0)
                val maxWear = current.maxWearBeforeWash.coerceAtLeast(1)
                dao.updateItem(
                    current.copy(
                        wearCount = prevWear,
                        isClean = prevWear < maxWear
                    )
                )
            }
        }
    }

    suspend fun migrateGuestDataToUser(targetUid: String) {
        dao.migrateOwnerData(sourceOwnerId = OwnerIds.GUEST, targetOwnerId = targetUid)
    }

    suspend fun deleteAllDataForOwner(ownerId: String) {
        val existingItems = dao.getAllItemsOnce(ownerId)
        dao.deleteAllForOwner(ownerId)
        existingItems.forEach { item ->
            deleteLocalImageFiles(item.imagePath, item.thumbnailPath)
        }
    }

    private suspend fun deleteLocalImageFiles(vararg paths: String) {
        val nonEmpty = paths.filter { it.isNotBlank() }
        if (nonEmpty.isEmpty()) return
        withContext(Dispatchers.IO) {
            nonEmpty.forEach { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists()) file.delete()
                }
            }
        }
    }
}
