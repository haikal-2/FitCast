package com.fitcast.cuacagaya.data.auth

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
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSessionFlowTest {

    private class FakeWardrobeDao : WardrobeDao {
        private val items = MutableStateFlow<List<WardrobeItemEntity>>(emptyList())
        private val outfits = MutableStateFlow<List<SavedOutfitEntity>>(emptyList())
        private val logs = MutableStateFlow<List<WearLogEntity>>(emptyList())
        private var nextId = 1L

        override fun getAllItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            items.map { it.filter { item -> item.ownerId == ownerId } }

        override suspend fun getAllItemsOnce(ownerId: String): List<WardrobeItemEntity> =
            items.value.filter { it.ownerId == ownerId }

        override fun getDirtyItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            items.map { it.filter { item -> item.ownerId == ownerId && !item.isClean } }

        override fun getRecentlyWashedItems(ownerId: String): Flow<List<WardrobeItemEntity>> =
            items.map { it.filter { item -> item.ownerId == ownerId && item.isClean && item.lastWashedAt != null } }

        override suspend fun getItemCount(ownerId: String): Int =
            items.value.count { it.ownerId == ownerId }

        override suspend fun getItemById(itemId: Long): WardrobeItemEntity? =
            items.value.firstOrNull { it.id == itemId }

        override suspend fun insertItem(item: WardrobeItemEntity): Long {
            val assigned = if (item.id == 0L) item.copy(id = nextId++) else item
            items.value = items.value.filterNot { it.id == assigned.id } + assigned
            return assigned.id
        }

        override suspend fun insertAll(items: List<WardrobeItemEntity>) {
            items.forEach { insertItem(it) }
        }

        override suspend fun updateItem(item: WardrobeItemEntity) {
            items.value = items.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun deleteItem(item: WardrobeItemEntity) {
            items.value = items.value.filterNot { it.id == item.id }
        }

        override suspend fun markItemWashed(ownerId: String, itemId: Long, washedAt: Long) = Unit
        override suspend fun markAllWashed(ownerId: String, washedAt: Long) = Unit

        override suspend fun saveOutfit(outfit: SavedOutfitEntity): Long {
            val assigned = outfit.copy(id = nextId++)
            outfits.value = outfits.value + assigned
            return assigned.id
        }

        override fun getSavedOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> =
            outfits.map { it.filter { o -> o.ownerId == ownerId } }

        override fun getFavoriteOutfits(ownerId: String): Flow<List<SavedOutfitEntity>> =
            outfits.map { it.filter { o -> o.ownerId == ownerId && o.isFavorite } }

        override suspend fun deleteOutfit(ownerId: String, outfitId: Long) = Unit

        override suspend fun deleteFavoriteByItemIds(ownerId: String, itemIds: String) {
            outfits.value = outfits.value.filterNot {
                it.ownerId == ownerId && it.isFavorite && it.itemIds == itemIds
            }
        }

        override suspend fun insertWearLog(log: WearLogEntity): Long {
            val assigned = log.copy(id = nextId++)
            logs.value = logs.value + assigned
            return assigned.id
        }

        override fun observeWearLogs(ownerId: String): Flow<List<WearLogEntity>> =
            logs.map { it.filter { l -> l.ownerId == ownerId } }

        override suspend fun getWearLogsForDate(ownerId: String, dateKey: String): List<WearLogEntity> =
            logs.value.filter { it.ownerId == ownerId && it.dateKey == dateKey }

        override suspend fun deleteWearLog(ownerId: String, itemId: Long, dateKey: String): Int = 0
        override suspend fun deleteWearLogsForItem(ownerId: String, itemId: Long) = Unit

        override suspend fun reassignItemsOwner(sourceOwnerId: String, targetOwnerId: String) {
            items.value = items.value.map { if (it.ownerId == sourceOwnerId) it.copy(ownerId = targetOwnerId) else it }
        }

        override suspend fun reassignOutfitsOwner(sourceOwnerId: String, targetOwnerId: String) {
            outfits.value = outfits.value.map { if (it.ownerId == sourceOwnerId) it.copy(ownerId = targetOwnerId) else it }
        }

        override suspend fun reassignWearLogsOwner(sourceOwnerId: String, targetOwnerId: String) {
            logs.value = logs.value.map { if (it.ownerId == sourceOwnerId) it.copy(ownerId = targetOwnerId) else it }
        }

        override suspend fun deleteRemainingWearLogs(sourceOwnerId: String) {
            logs.value = logs.value.filterNot { it.ownerId == sourceOwnerId }
        }

        override suspend fun deleteAllItemsForOwner(ownerId: String) {
            items.value = items.value.filterNot { it.ownerId == ownerId }
        }

        override suspend fun deleteAllOutfitsForOwner(ownerId: String) {
            outfits.value = outfits.value.filterNot { it.ownerId == ownerId }
        }

        override suspend fun deleteAllWearLogsForOwner(ownerId: String) {
            logs.value = logs.value.filterNot { it.ownerId == ownerId }
        }
    }

    @Test
    fun `guest sign-in migrates items and account deletion clears only target uid data`() = runBlocking {
        val repo = WardrobeRepository(FakeWardrobeDao())
        val uidA = "uid_google_A"
        val uidB = "uid_google_B"

        // 1. User creates items as guest
        repo.addItem(
            WardrobeItemEntity(
                ownerId = OwnerIds.GUEST,
                name = "Kaos Tamu",
                category = WardrobeCategory.TOP,
                warmthLevel = WarmthLevel.LIGHT,
                style = OutfitStyle.CASUAL,
                colorHex = "#FFFFFF",
                colorTone = ColorTone.NEUTRAL
            )
        )
        // Another account already owns a separate item
        repo.addItem(
            WardrobeItemEntity(
                ownerId = uidB,
                name = "Jaket Akun B",
                category = WardrobeCategory.OUTER,
                warmthLevel = WarmthLevel.HEAVY,
                style = OutfitStyle.CASUAL,
                colorHex = "#1E293B",
                colorTone = ColorTone.NEUTRAL
            )
        )

        // 2. Guest logs into Account A -> guest data migrates seamlessly
        repo.migrateGuestDataToUser(uidA)
        assertTrue(repo.observeAllItems(OwnerIds.GUEST).first().isEmpty())
        assertEquals(listOf("Kaos Tamu"), repo.observeAllItems(uidA).first().map { it.name })
        assertEquals(listOf("Jaket Akun B"), repo.observeAllItems(uidB).first().map { it.name })

        // 3. Account A deletes account -> only Account A's data is wiped
        repo.deleteAllDataForOwner(uidA)
        assertTrue(repo.observeAllItems(uidA).first().isEmpty())
        assertEquals(1, repo.observeAllItems(uidB).first().size)
    }
}
