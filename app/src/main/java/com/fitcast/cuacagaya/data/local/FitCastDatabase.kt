package com.fitcast.cuacagaya.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitcast.cuacagaya.data.local.dao.UserAccountDao
import com.fitcast.cuacagaya.data.local.dao.WardrobeDao
import com.fitcast.cuacagaya.data.local.dao.WeatherDao
import com.fitcast.cuacagaya.data.local.entity.SavedOutfitEntity
import com.fitcast.cuacagaya.data.local.entity.UserAccountEntity
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WearLogEntity
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity

@Database(
    entities = [
        WardrobeItemEntity::class,
        SavedOutfitEntity::class,
        WearLogEntity::class,
        WeatherCacheEntity::class,
        UserAccountEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class FitCastDatabase : RoomDatabase() {
    abstract fun wardrobeDao(): WardrobeDao
    abstract fun weatherDao(): WeatherDao
    abstract fun userAccountDao(): UserAccountDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN materialDetail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN colorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN washCareTip TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN storageLocation TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN suitableWeathers TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN styleTags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN drawableResName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Rebuild wardrobe_items with v3 columns (ownerId, suitableForRain, thumbnailPath, createdAt, lastWashedAt)
                // and drop legacy prototype-only columns (drawableResName, isDraft, materialDetail, washCareTip, storageLocation, suitableWeathers).
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wardrobe_items_v3 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        warmthLevel TEXT NOT NULL,
                        style TEXT NOT NULL,
                        styleTags TEXT NOT NULL,
                        colorName TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        colorTone TEXT NOT NULL,
                        suitableForRain INTEGER NOT NULL,
                        imagePath TEXT NOT NULL,
                        thumbnailPath TEXT NOT NULL,
                        wearCount INTEGER NOT NULL,
                        maxWearBeforeWash INTEGER NOT NULL,
                        isClean INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        lastWashedAt INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO wardrobe_items_v3 (
                        id, ownerId, name, category, warmthLevel, style, styleTags,
                        colorName, colorHex, colorTone, suitableForRain, imagePath,
                        thumbnailPath, wearCount, maxWearBeforeWash, isClean, createdAt, lastWashedAt
                    )
                    SELECT
                        id,
                        'guest',
                        name,
                        category,
                        warmthLevel,
                        style,
                        styleTags,
                        colorName,
                        colorHex,
                        colorTone,
                        CASE WHEN suitableWeathers LIKE '%Hujan%' THEN 1 ELSE 0 END,
                        imagePath,
                        '',
                        wearCount,
                        maxWearBeforeWash,
                        isClean,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        NULL
                    FROM wardrobe_items
                    WHERE isDraft = 0 AND imagePath != ''
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE wardrobe_items")
                db.execSQL("ALTER TABLE wardrobe_items_v3 RENAME TO wardrobe_items")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wardrobe_items_ownerId ON wardrobe_items(ownerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wardrobe_items_ownerId_isClean ON wardrobe_items(ownerId, isClean)")

                // Rebuild saved_outfits with ownerId, itemIds, and isFavorite
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_outfits_v3 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerId TEXT NOT NULL,
                        outfitName TEXT NOT NULL,
                        itemIds TEXT NOT NULL,
                        topId INTEGER,
                        bottomId INTEGER,
                        outerId INTEGER,
                        shoesId INTEGER,
                        isFavorite INTEGER NOT NULL,
                        targetWeather TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO saved_outfits_v3 (
                        id, ownerId, outfitName, itemIds, topId, bottomId, outerId, shoesId, isFavorite, targetWeather, createdAt
                    )
                    SELECT
                        id, 'guest', outfitName, '', topId, bottomId, outerId, shoesId, 1, targetWeather, createdAt
                    FROM saved_outfits
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE saved_outfits")
                db.execSQL("ALTER TABLE saved_outfits_v3 RENAME TO saved_outfits")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_outfits_ownerId ON saved_outfits(ownerId)")

                // Create wear_logs table for 1x/day wear tracking, Undo, and recency-based recommendations
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wear_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerId TEXT NOT NULL,
                        itemId INTEGER NOT NULL,
                        dateKey TEXT NOT NULL,
                        wornAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_wear_logs_ownerId_itemId_dateKey ON wear_logs(ownerId, itemId, dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wear_logs_ownerId_dateKey ON wear_logs(ownerId, dateKey)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_accounts (
                        uid TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        email TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        provider TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_user_accounts_email ON user_accounts(email)")
            }
        }

        @Volatile
        private var INSTANCE: FitCastDatabase? = null

        fun getInstance(context: Context): FitCastDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    FitCastDatabase::class.java,
                    "fitcast_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
