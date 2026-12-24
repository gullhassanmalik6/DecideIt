package com.decideit.app.data

import android.app.Application
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.decideit.app.data.local.database.DecideItDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WheelMigrationTest {
    @Test
    fun migrate1To2AddsPaletteIndexAndKeepsWheels() = runTest {
        val context = ApplicationProvider.getApplicationContext<Application>()
        context.deleteDatabase(TEST_DB)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(VersionOneCallback())
                .build(),
        )
        helper.writableDatabase.execSQL(
            "INSERT INTO wheels (id, title, createdAt, updatedAt, lastUsedAt) VALUES (1, 'Lunch', 1, 2, 3)",
        )
        helper.close()

        val database = Room.databaseBuilder(context, DecideItDatabase::class.java, TEST_DB)
            .addMigrations(DecideItDatabase.MIGRATION_1_2, DecideItDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val wheel = database.wheelDao().getWheel(1)
            assertEquals("Lunch", wheel?.wheel?.title)
            assertEquals(0, wheel?.wheel?.paletteIndex)
        } finally {
            database.close()
            context.deleteDatabase(TEST_DB)
        }
    }

    private class VersionOneCallback : SupportSQLiteOpenHelper.Callback(1) {
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `wheels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastUsedAt` INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `wheel_options` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `wheelId` INTEGER NOT NULL, `text` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `colorIndex` INTEGER NOT NULL, FOREIGN KEY(`wheelId`) REFERENCES `wheels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_wheel_options_wheelId_orderIndex` ON `wheel_options` (`wheelId`, `orderIndex`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `spin_results` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `wheelId` INTEGER, `wheelTitleSnapshot` TEXT NOT NULL, `selectedOptionText` TEXT NOT NULL, `spunAt` INTEGER NOT NULL, FOREIGN KEY(`wheelId`) REFERENCES `wheels`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_spin_results_wheelId` ON `spin_results` (`wheelId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_spin_results_spunAt` ON `spin_results` (`spunAt`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'dbb73b1beadfc0d6247e86aa00605981')",
            )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
