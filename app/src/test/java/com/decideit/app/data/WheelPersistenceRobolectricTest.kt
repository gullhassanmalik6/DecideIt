package com.decideit.app.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.decideit.app.data.local.database.DecideItDatabase
import com.decideit.app.data.local.entity.SpinResultEntity
import com.decideit.app.data.local.entity.WheelEntity
import com.decideit.app.data.local.entity.WheelOptionEntity
import com.decideit.app.data.repository.HistoryRepositoryImpl
import com.decideit.app.data.repository.WheelRepositoryImpl
import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.rules.WheelLimits
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WheelPersistenceRobolectricTest {
    private lateinit var database: DecideItDatabase
    private lateinit var wheels: WheelRepositoryImpl
    private lateinit var history: HistoryRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, DecideItDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        wheels = WheelRepositoryImpl(database, database.wheelDao(), WheelLimits())
        history = HistoryRepositoryImpl(database.spinHistoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveRetrieveReorderAndKeepPalette() = runTest {
        val id = wheels.save(
            WheelDraft(
                id = null,
                title = "Lunch",
                options = listOf(DraftOption("Soup", 1), DraftOption("Salad", 0)),
                paletteIndex = 3,
            ),
        )
        val loaded = wheels.getWheel(id)!!
        assertEquals("Lunch", loaded.title)
        assertEquals(listOf("Soup", "Salad"), loaded.options.map { it.text })
        assertEquals(3, loaded.paletteIndex)

        wheels.save(
            WheelDraft(
                id = id,
                title = "Lunch",
                options = listOf(DraftOption("Salad", 0), DraftOption("Soup", 1)),
                paletteIndex = 3,
            ),
        )
        assertEquals(listOf("Salad", "Soup"), wheels.getWheel(id)!!.options.map { it.text })
    }

    @Test
    fun renameDuplicateDeleteAndHistorySurviveWheelDeletion() = runTest {
        val id = wheels.save(
            WheelDraft(null, "Chores", listOf(DraftOption("Dishes", 0), DraftOption("Laundry", 1))),
        )
        wheels.rename(id, "Home")
        assertEquals("Home", wheels.getWheel(id)!!.title)

        val copyId = wheels.duplicate(id, "Copy of Home")
        assertEquals("Copy of Home", wheels.getWheel(copyId)!!.title)

        history.record(id, "Home", "Dishes")
        wheels.delete(id)
        assertNull(wheels.getWheel(id))
        val records = history.observeHistory().first()
        assertEquals(1, records.size)
        assertNull(records.first().wheelId)
        assertEquals("Dishes", records.first().selectedOption)

        history.clear()
        assertTrue(history.observeHistory().first().isEmpty())
    }

    @Test
    fun optionsStaySortedWhenInsertedOutOfOrder() = runTest {
        val dao = database.wheelDao()
        val id = dao.insertWheel(WheelEntity(title = "Lunch", createdAt = 1, updatedAt = 2, lastUsedAt = 3))
        dao.insertOptions(
            listOf(
                WheelOptionEntity(wheelId = id, text = "Soup", orderIndex = 1, colorIndex = 4),
                WheelOptionEntity(wheelId = id, text = "Salad", orderIndex = 0, colorIndex = 2),
            ),
        )
        val loaded = dao.getWheel(id)
        assertEquals(listOf("Salad", "Soup"), loaded?.options?.sortedBy { it.orderIndex }?.map { it.text })
    }

    @Test
    fun attachWheelLinksUnsavedHistory() = runTest {
        val id = wheels.save(
            WheelDraft(null, "Movie night", listOf(DraftOption("Comedy", 0), DraftOption("Action", 1))),
        )
        history.record(null, "Movie night", "Comedy")
        val target = history.record(null, "Movie night", "Comedy")
        val other = history.record(null, "Movie night", "Comedy")
        history.attachWheel(id, target)
        val rows = history.observeHistory().first()
        assertEquals(id, rows.single { it.id == target }.wheelId)
        assertNull(rows.single { it.id == other }.wheelId)
    }

    @Test
    fun historyFilterLimitAndIndividualDeletion() = runTest {
        val id = history.record(null, "Class", "Amna")
        history.record(null, "Dinner", "Pizza")
        assertEquals(1, history.observeHistory("", 1).first().size)
        assertEquals(id, history.observeHistory("AMNA").first().single().id)
        history.deleteRecord(id)
        assertEquals("Pizza", history.observeHistory().first().single().selectedOption)
    }

    @Test
    fun historyInsertStoresSnapshot() = runTest {
        database.spinHistoryDao().insert(
            SpinResultEntity(wheelId = null, wheelTitleSnapshot = "Eat", selectedOptionText = "Pizza", spunAt = 5),
        )
        assertTrue(history.observeHistory(until = 5L).first().isEmpty())
        assertEquals("Pizza", history.observeHistory("Eat", 1, 5L, 6L).first().single().selectedOption)
        assertTrue(history.observeHistory("Other", 1, 5L, 6L).first().isEmpty())
        assertEquals("Pizza", database.spinHistoryDao().observeHistory().first().first().selectedOptionText)
    }
}
