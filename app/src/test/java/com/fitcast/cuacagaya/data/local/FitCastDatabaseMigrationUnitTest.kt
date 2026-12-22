package com.fitcast.cuacagaya.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JVM unit tests verifying Room v3 schema export consistency and migration definitions.
 */
class FitCastDatabaseMigrationUnitTest {

    @Test
    fun `migration chain spans versions 1 to 2 to 3 to 4 without gaps`() {
        assertEquals(1, FitCastDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, FitCastDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, FitCastDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, FitCastDatabase.MIGRATION_2_3.endVersion)
        assertEquals(3, FitCastDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, FitCastDatabase.MIGRATION_3_4.endVersion)
    }

    @Test
    fun `exported v4 schema contains all required tables and indices`() {
        val candidates = listOf(
            File("schemas/com.fitcast.cuacagaya.data.local.FitCastDatabase/4.json"),
            File("app/schemas/com.fitcast.cuacagaya.data.local.FitCastDatabase/4.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertTrue("Exported Room schema 4.json must exist", schemaFile != null)

        val json = schemaFile!!.readText()
        assertTrue(json.contains("\"version\": 4"))
        assertTrue(json.contains("\"tableName\": \"wardrobe_items\""))
        assertTrue(json.contains("\"tableName\": \"saved_outfits\""))
        assertTrue(json.contains("\"tableName\": \"wear_logs\""))
        assertTrue(json.contains("\"tableName\": \"weather_cache\""))
        assertTrue(json.contains("\"tableName\": \"user_accounts\""))
        assertTrue(json.contains("index_user_accounts_email"))
        assertTrue(json.contains("index_wardrobe_items_ownerId"))
        assertTrue(json.contains("index_wardrobe_items_ownerId_isClean"))
        assertTrue(json.contains("index_saved_outfits_ownerId"))
        assertTrue(json.contains("index_wear_logs_ownerId_itemId_dateKey"))
        assertTrue(json.contains("\"columnName\": \"ownerId\""))
        assertTrue(json.contains("\"columnName\": \"suitableForRain\""))
        assertTrue(json.contains("\"columnName\": \"thumbnailPath\""))
        assertTrue(json.contains("\"columnName\": \"lastWashedAt\""))
    }
}
