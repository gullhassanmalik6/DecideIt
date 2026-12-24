package com.decideit.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.decideit.app.data.local.dao.SpinHistoryDao
import com.decideit.app.data.local.dao.WheelDao
import com.decideit.app.data.local.entity.SpinResultEntity
import com.decideit.app.data.local.entity.WheelEntity
import com.decideit.app.data.local.entity.WheelOptionEntity

@Database(
    entities = [WheelEntity::class, WheelOptionEntity::class, SpinResultEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class DecideItDatabase : RoomDatabase() {
    abstract fun wheelDao(): WheelDao

    abstract fun spinHistoryDao(): SpinHistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wheels ADD COLUMN paletteIndex INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wheels ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wheel_options ADD COLUMN weight INTEGER NOT NULL DEFAULT 1")
            }
        }
    }
}
