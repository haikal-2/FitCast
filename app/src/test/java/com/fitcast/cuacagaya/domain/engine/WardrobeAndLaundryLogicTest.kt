package com.fitcast.cuacagaya.domain.engine

import com.fitcast.cuacagaya.data.local.dao.WardrobeDao
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.local.entity.SavedOutfitEntity
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WearLogEntity
import com.fitcast.cuacagaya.data.repository.WardrobeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WardrobeAndLaundryLogicTest {

    private class InMemoryWardrobeDao(initial: List<WardrobeItemEntity> = emptyList()) : WardrobeDao {
        private val itemsFlow = MutableStateFlow(initial)
        private val outfitsFlow = MutableStateFlow<List<SavedOutfitEntity>>(emptyList())
        private val wearLogsFlow = MutableStateFlow<List<WearLogEntity>>(emptyList())
        private var nextItemId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L
        private var nextOutfitId = 1L
        private var nextLogId = 1L

        override fun getAllItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            itemsFlow.map { list -> list.filter { it.ownerId == ownerId } }

        override suspend fun getAllItemsOnce(ownerId: String): List<WardrobeItemEntity> =
            itemsFlow.value.filter { it.ownerId == ownerId }

        override fun getDirtyItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            itemsFlow.map { list ->
                list.filter { it.ownerId == ownerId && !it.isClean }.sortedByDescending { it.wearCount }
            }

        override fun getRecentlyWashedItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            itemsFlow.map { list ->
                list.filter { it.ownerId == ownerId && it.isClean && it.lastWashedAt != null }
                    .sortedByDescending { it.lastWashedAt }
            }

        override suspend fun getItemCount(ownerId: String): Int =
            itemsFlow.value.count { it.ownerId == ownerId }

        override suspend fun getItemById(itemId: Long): WardrobeItemEntity? =
            itemsFlow.value.firstOrNull { it.id == itemId }

        override suspend fun insertItem(item: WardrobeItemEntity): Long {
            val assigned = if (item.id == 0L) item.copy(id = nextItemId++) else item
            itemsFlow.value = itemsFlow.value.filterNot { it.id == assigned.id } + assigned
            return assigned.id
        }

        override suspend fun insertAll(items: List<WardrobeItemEntity>) {
            items.forEach { insertItem(it) }
        }

        override suspend fun updateItem(item: WardrobeItemEntity) {
            itemsFlow.value = itemsFlow.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun deleteItem(item: WardrobeItemEntity) {
            itemsFlow.value = itemsFlow.value.filterNot { it.id == item.id }
        }

        override suspend fun markItemWashed(ownerId: String, itemId: Long, washedAt: Long) {
            itemsFlow.value = itemsFlow.value.map {
                if (it.id == itemId && it.ownerId == ownerId) {
                    it.copy(isClean = true, wearCount = 0, lastWashedAt = washedAt)
                } else it
            }
        }

        override suspend fun markAllWashed(ownerId: String, washedAt: Long) {
            itemsFlow.value = itemsFlow.value.map {
                if (it.ownerId == ownerId && !it.isClean) {
                    it.copy(isClean = true, wearCount = 0, lastWashedAt = washedAt)
                } else it
            }
        }

        override suspend fun saveOutfit(outfit: SavedOutfitEntity): Long {
            val assigned = if (outfit.id == 0L) outfit.copy(id = nextOutfitId++) else outfit
            outfitsFlow.value = outfitsFlow.value.filterNot { it.id == assigned.id } + assigned
            return assigned.id
        }

        override fun getSavedOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> =
            outfitsFlow.map { list -> list.filter { it.ownerId == ownerId } }

        override fun getFavoriteOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> =
            outfitsFlow.map { list -> list.filter { it.ownerId == ownerId && it.isFavorite } }

        override suspend fun deleteOutfit(ownerId: String, outfitId: Long) {
            outfitsFlow.value = outfitsFlow.value.filterNot { it.ownerId == ownerId && it.id == outfitId }
        }

        override suspend fun deleteFavoriteByItemIds(ownerId: String, itemIds: String) {
            outfitsFlow.value = outfitsFlow.value.filterNot {
                it.ownerId == ownerId && it.isFavorite && it.itemIds == itemIds
            }
        }

        override suspend fun insertWearLog(log: WearLogEntity): Long {
            val exists = wearLogsFlow.value.any {
                it.ownerId == log.ownerId && it.itemId == log.itemId && it.dateKey == log.dateKey
            }
            if (exists) return -1L
            val assigned = log.copy(id = nextLogId++)
            wearLogsFlow.value = wearLogsFlow.value + assigned
            return assigned.id
        }

        override fun observeWearLogs(ownerId: String): Flow<List<WearLogEntity>> =
            wearLogsFlow.map { list -> list.filter { it.ownerId == ownerId } }

        override suspend fun getWearLogsForDate(ownerId: String, dateKey: String): List<WearLogEntity> =
            wearLogsFlow.value.filter { it.ownerId == ownerId && it.dateKey == dateKey }

        override suspend fun deleteWearLog(ownerId: String, itemId: Long, dateKey: String): Int {
            val before = wearLogsFlow.value.size
            wearLogsFlow.value = wearLogsFlow.value.filterNot {
                it.ownerId == ownerId && it.itemId == itemId && it.dateKey == dateKey
            }
            return before - wearLogsFlow.value.size
        }

        override suspend fun deleteWearLogsForItem(ownerId: String, itemId: Long) {
            wearLogsFlow.value = wearLogsFlow.value.filterNot { it.ownerId == ownerId && it.itemId == itemId }
        }

        override suspend fun reassignItemsOwner(sourceOwnerId: String, targetOwnerId: String) {
            itemsFlow.value = itemsFlow.value.map {
                if (it.ownerId == sourceOwnerId) it.copy(ownerId = targetOwnerId) else it
            }
        }

        override suspend fun reassignOutfitsOwner(sourceOwnerId: String, targetOwnerId: String) {
            outfitsFlow.value = outfitsFlow.value.map {
                if (it.ownerId == sourceOwnerId) it.copy(ownerId = targetOwnerId) else it
            }
        }

        override suspend fun reassignWearLogsOwner(sourceOwnerId: String, targetOwnerId: String) {
            val existingKeys = wearLogsFlow.value
                .filter { it.ownerId == targetOwnerId }
                .map { it.itemId to it.dateKey }
                .toSet()
            wearLogsFlow.value = wearLogsFlow.value.map { log ->
                if (log.ownerId == sourceOwnerId && (log.itemId to log.dateKey) !in existingKeys) {
                    log.copy(ownerId = targetOwnerId)
                } else log
            }
        }

        override suspend fun deleteRemainingWearLogs(sourceOwnerId: String) {
            wearLogsFlow.value = wearLogsFlow.value.filterNot { it.ownerId == sourceOwnerId }
        }

        override suspend fun deleteAllItemsForOwner(ownerId: String) {
            itemsFlow.value = itemsFlow.value.filterNot { it.ownerId == ownerId }
        }

        override suspend fun deleteAllOutfitsForOwner(ownerId: String) {
            outfitsFlow.value = outfitsFlow.value.filterNot { it.ownerId == ownerId }
        }

        override suspend fun deleteAllWearLogsForOwner(ownerId: String) {
            wearLogsFlow.value = wearLogsFlow.value.filterNot { it.ownerId == ownerId }
        }
    }

    private fun sampleWardrobe(ownerId: String = OwnerIds.GUEST): List<WardrobeItemEntity> = listOf(
        WardrobeItemEntity(
            id = 1,
            ownerId = ownerId,
            name = "Kaos Katun Putih",
            category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.LIGHT,
            style = OutfitStyle.CASUAL,
            colorHex = "#F8FAFC",
            colorTone = ColorTone.NEUTRAL,
            wearCount = 0,
            maxWearBeforeWash = 1,
            isClean = true,
            colorName = "Putih"
        ),
        WardrobeItemEntity(
            id = 2,
            ownerId = ownerId,
            name = "Celana Chino Cream",
            category = WardrobeCategory.BOTTOM,
            warmthLevel = WarmthLevel.MEDIUM,
            style = OutfitStyle.FORMAL,
            colorHex = "#C2B280",
            colorTone = ColorTone.WARM,
            wearCount = 1,
            maxWearBeforeWash = 3,
            isClean = true,
            colorName = "Cream"
        ),
        WardrobeItemEntity(
            id = 3,
            ownerId = ownerId,
            name = "Jaket Parasut Teal",
            category = WardrobeCategory.OUTER,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.SPORT,
            colorHex = "#0F766E",
            colorTone = ColorTone.COOL,
            suitableForRain = true,
            wearCount = 4,
            maxWearBeforeWash = 5,
            isClean = true,
            colorName = "Teal"
        ),
        WardrobeItemEntity(
            id = 4,
            ownerId = ownerId,
            name = "Hoodie Abu Tua",
            category = WardrobeCategory.OUTER,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.CASUAL,
            colorHex = "#475569",
            colorTone = ColorTone.NEUTRAL,
            wearCount = 4,
            maxWearBeforeWash = 4,
            isClean = false,
            colorName = "Abu"
        )
    )

    @Test
    fun `fresh install repository starts completely empty with zero items and zero fake history`() = runBlocking {
        val repo = WardrobeRepository(InMemoryWardrobeDao())

        assertTrue(repo.observeAllItems(OwnerIds.GUEST).first().isEmpty())
        assertTrue(repo.observeDirtyItems(OwnerIds.GUEST).first().isEmpty())
        assertTrue(repo.observeRecentlyWashedItems(OwnerIds.GUEST).first().isEmpty())
        assertTrue(repo.observeSavedOutfits(OwnerIds.GUEST).first().isEmpty())
    }

    @Test
    fun `wearItemsForDate counts once per item per day and undoWearForDate restores clean state`() = runBlocking {
        val dao = InMemoryWardrobeDao(sampleWardrobe())
        val repo = WardrobeRepository(dao)
        val date = "2026-12-22"

        val initial = repo.getAllItemsOnce(OwnerIds.GUEST)
        val firstOutcome = repo.wearItemsForDate(OwnerIds.GUEST, listOf(initial[0], initial[1]), dateKey = date)

        assertEquals(listOf(1L, 2L), firstOutcome.newlyWornItemIds)
        assertEquals(0, firstOutcome.alreadyWornCount)

        val afterFirst = repo.observeAllItems(OwnerIds.GUEST).first().associateBy { it.id }
        assertEquals(1, afterFirst[1L]?.wearCount)
        assertFalse(afterFirst[1L]!!.isClean)
        assertEquals(2, afterFirst[2L]?.wearCount)
        assertTrue(afterFirst[2L]!!.isClean)

        // Second wear on the exact same date must NOT increment again
        val secondOutcome = repo.wearItemsForDate(OwnerIds.GUEST, listOf(afterFirst[1L]!!, afterFirst[2L]!!), dateKey = date)
        assertTrue(secondOutcome.newlyWornItemIds.isEmpty())
        assertEquals(2, secondOutcome.alreadyWornCount)
        assertEquals(2, repo.getItemById(2L)?.wearCount)

        // Undo reverts both items and restores item 1 to clean
        repo.undoWearForDate(OwnerIds.GUEST, firstOutcome.newlyWornItemIds, date)
        val afterUndo = repo.observeAllItems(OwnerIds.GUEST).first().associateBy { it.id }
        assertEquals(0, afterUndo[1L]?.wearCount)
        assertTrue(afterUndo[1L]!!.isClean)
        assertEquals(1, afterUndo[2L]?.wearCount)
    }

    @Test
    fun `washing records real lastWashedAt and recentlyWashed only lists washed items`() = runBlocking {
        val dao = InMemoryWardrobeDao(sampleWardrobe())
        val repo = WardrobeRepository(dao)

        // Initially no item has been washed, so recentlyWashed must be empty
        assertTrue(repo.observeRecentlyWashedItems(OwnerIds.GUEST).first().isEmpty())

        repo.markItemWashed(OwnerIds.GUEST, 4L, washedAt = 1_700_000_000_000L)

        val hoodie = repo.getItemById(4L)!!
        assertTrue(hoodie.isClean)
        assertEquals(0, hoodie.wearCount)
        assertNotNull(hoodie.lastWashedAt)

        val washedList = repo.observeRecentlyWashedItems(OwnerIds.GUEST).first()
        assertEquals(listOf(4L), washedList.map { it.id })
    }

    @Test
    fun `markAllWashed cleans entire queue for owner`() = runBlocking {
        val dao = InMemoryWardrobeDao(sampleWardrobe())
        val repo = WardrobeRepository(dao)
        repo.toggleLaundryStatus(repo.getItemById(1L)!!)
        assertEquals(2, repo.observeDirtyItems(OwnerIds.GUEST).first().size)

        repo.markAllWashed(OwnerIds.GUEST, washedAt = 1_700_000_500_000L)

        assertTrue(repo.observeDirtyItems(OwnerIds.GUEST).first().isEmpty())
        assertEquals(2, repo.observeRecentlyWashedItems(OwnerIds.GUEST).first().size)
    }

    @Test
    fun `multi-owner isolation and guest-to-user migration preserve all data without loss`() = runBlocking {
        val dao = InMemoryWardrobeDao(sampleWardrobe(OwnerIds.GUEST))
        val repo = WardrobeRepository(dao)
        val uid = "firebase_uid_001"

        // Save an outfit and wear log as guest
        repo.saveOutfit(SavedOutfitEntity(ownerId = OwnerIds.GUEST, outfitName = "Favorit", itemIds = "1,2", isFavorite = true))
        repo.wearItemsForDate(OwnerIds.GUEST, listOf(repo.getItemById(2L)!!), dateKey = "2026-12-22")

        // Before migration, authenticated user sees 0 items
        assertTrue(repo.observeAllItems(uid).first().isEmpty())

        // Migrate guest -> uid
        repo.migrateGuestDataToUser(uid)

        assertTrue(repo.observeAllItems(OwnerIds.GUEST).first().isEmpty())
        assertEquals(4, repo.observeAllItems(uid).first().size)
        assertEquals(1, repo.observeSavedOutfits(uid).first().size)
        assertEquals(1, repo.observeWearLogs(uid).first().size)

        // Delete all data for uid only
        repo.deleteAllDataForOwner(uid)
        assertTrue(repo.observeAllItems(uid).first().isEmpty())
        assertTrue(repo.observeSavedOutfits(uid).first().isEmpty())
        assertTrue(repo.observeWearLogs(uid).first().isEmpty())
    }

    @Test
    fun `deleteFavoriteByItemIds removes only matching favorite outfit for active owner`() = runBlocking {
        val repo = WardrobeRepository(InMemoryWardrobeDao())
        repo.saveOutfit(SavedOutfitEntity(ownerId = OwnerIds.GUEST, outfitName = "Fav 1", itemIds = "1,2,3", isFavorite = true))
        repo.saveOutfit(SavedOutfitEntity(ownerId = OwnerIds.GUEST, outfitName = "Fav 2", itemIds = "4,5,6", isFavorite = true))

        assertEquals(2, repo.observeFavoriteOutfits(OwnerIds.GUEST).first().size)

        repo.deleteFavoriteByItemIds(OwnerIds.GUEST, "1,2,3")

        val remaining = repo.observeFavoriteOutfits(OwnerIds.GUEST).first()
        assertEquals(1, remaining.size)
        assertEquals("4,5,6", remaining.first().itemIds)
    }
}
