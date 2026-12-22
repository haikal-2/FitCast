package com.fitcast.cuacagaya

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitcast.cuacagaya.data.local.FitCastDatabase
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FitCastDatabaseMigrationTest {

    private val dbName = "fitcast-migration-test.db"

    @After
    fun tearDown() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)
    }

    @Test
    fun migrate1To3_preservesRealItemsAndDropsLegacyDrafts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        // Create legacy v1 schema directly
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS wardrobe_items (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                category TEXT NOT NULL,
                                warmthLevel TEXT NOT NULL,
                                style TEXT NOT NULL,
                                colorHex TEXT NOT NULL,
                                colorTone TEXT NOT NULL,
                                imagePath TEXT NOT NULL,
                                wearCount INTEGER NOT NULL,
                                maxWearBeforeWash INTEGER NOT NULL,
                                isClean INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS saved_outfits (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                outfitName TEXT NOT NULL,
                                topId INTEGER,
                                bottomId INTEGER,
                                outerId INTEGER,
                                shoesId INTEGER,
                                targetWeather TEXT NOT NULL,
                                createdAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS weather_cache (
                                id INTEGER NOT NULL PRIMARY KEY,
                                cityName TEXT NOT NULL,
                                temperature REAL NOT NULL,
                                feelsLike REAL NOT NULL,
                                humidity INTEGER NOT NULL,
                                windSpeed REAL NOT NULL,
                                weatherMain TEXT NOT NULL,
                                weatherDescription TEXT NOT NULL,
                                rainProbability INTEGER NOT NULL,
                                lastUpdated INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val v1Db = helper.writableDatabase
        // Run MIGRATION_1_2 then seed both real photo item and empty-path prototype item
        FitCastDatabase.MIGRATION_1_2.migrate(v1Db)
        v1Db.execSQL(
            """
            INSERT INTO wardrobe_items (
                name, category, warmthLevel, style, colorHex, colorTone, imagePath,
                wearCount, maxWearBeforeWash, isClean, materialDetail, colorName,
                washCareTip, storageLocation, suitableWeathers, styleTags, drawableResName, isDraft
            ) VALUES (
                'Jaket Hujan Asli', 'OUTER', 'HEAVY', 'CASUAL', '#1E293B', 'NEUTRAL', '/local/jaket.png',
                1, 4, 1, 'Parasut', 'Navy', '', '', 'Hujan Ringan', 'Casual', '', 0
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            INSERT INTO wardrobe_items (
                name, category, warmthLevel, style, colorHex, colorTone, imagePath,
                wearCount, maxWearBeforeWash, isClean, materialDetail, colorName,
                washCareTip, storageLocation, suitableWeathers, styleTags, drawableResName, isDraft
            ) VALUES (
                'Draft Kosong', 'TOP', 'LIGHT', 'CASUAL', '#FFFFFF', 'NEUTRAL', '',
                0, 2, 1, '', 'Putih', '', '', '', '', '', 1
            )
            """.trimIndent()
        )
        v1Db.execSQL("PRAGMA user_version = 2")
        v1Db.close()
        helper.close()

        // Open with Room v4 applying MIGRATION_2_3 and MIGRATION_3_4 automatically
        val roomDb = Room.databaseBuilder(context, FitCastDatabase::class.java, dbName)
            .addMigrations(
                FitCastDatabase.MIGRATION_1_2,
                FitCastDatabase.MIGRATION_2_3,
                FitCastDatabase.MIGRATION_3_4
            )
            .build()

        try {
            val migratedItems = roomDb.wardrobeDao().getAllItemsOnce(OwnerIds.GUEST)
            assertEquals(1, migratedItems.size)
            assertEquals("Jaket Hujan Asli", migratedItems.first().name)
            assertEquals(OwnerIds.GUEST, migratedItems.first().ownerId)
            assertTrue(migratedItems.first().suitableForRain)
        } finally {
            roomDb.close()
        }
    }
}
