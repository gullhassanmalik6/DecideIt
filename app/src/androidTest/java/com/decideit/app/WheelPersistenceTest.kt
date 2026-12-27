package com.decideit.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.decideit.app.data.local.database.DecideItDatabase
import com.decideit.app.data.local.entity.WheelEntity
import com.decideit.app.data.local.entity.WheelOptionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WheelPersistenceTest {
    @Test
    fun saveAndReadWheel() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, DecideItDatabase::class.java).build()
        try {
            val dao = database.wheelDao()
            val id = dao.insertWheel(
                WheelEntity(title = "Lunch", createdAt = 1, updatedAt = 2, lastUsedAt = 3, paletteIndex = 2),
            )
            dao.insertOptions(
                listOf(
                    WheelOptionEntity(wheelId = id, text = "Soup", orderIndex = 1, colorIndex = 4),
                    WheelOptionEntity(wheelId = id, text = "Salad", orderIndex = 0, colorIndex = 2),
                ),
            )
            val loaded = dao.getWheel(id)
            assertEquals("Lunch", loaded?.wheel?.title)
            assertEquals(2, loaded?.wheel?.paletteIndex)
            assertEquals(listOf("Salad", "Soup"), loaded?.options?.sortedBy { it.orderIndex }?.map { it.text })
            assertEquals("com.bvonix.decideit", context.packageName)
        } finally {
            database.close()
        }
    }
}
