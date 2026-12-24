package com.decideit.app.domain

import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.testing.FakeWheelRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelManagementTest {
    private val wheels = FakeWheelRepository()

    @Test
    fun createEditRenameDuplicateAndDeleteWheel() = runTest {
        val id = wheels.save(draft("Lunch", listOf("Soup", "Salad"), palette = 1))
        val created = wheels.getWheel(id)!!
        assertEquals("Lunch", created.title)
        assertEquals(listOf("Soup", "Salad"), created.options.map { it.text })
        assertEquals(1, created.paletteIndex)

        wheels.save(
            WheelDraft(
                id = id,
                title = "Dinner",
                options = listOf(DraftOption("Pasta", 0), DraftOption("Rice", 1), DraftOption("Fish", 2)),
                paletteIndex = 2,
            ),
        )
        val edited = wheels.getWheel(id)!!
        assertEquals("Dinner", edited.title)
        assertEquals(listOf("Pasta", "Rice", "Fish"), edited.options.map { it.text })
        assertEquals(2, edited.paletteIndex)

        wheels.rename(id, "Supper")
        assertEquals("Supper", wheels.getWheel(id)!!.title)

        val copyId = wheels.duplicate(id, "Copy of Supper")
        val copy = wheels.getWheel(copyId)!!
        assertEquals("Copy of Supper", copy.title)
        assertEquals(edited.options.map { it.text }, copy.options.map { it.text })
        assertEquals(2, copy.paletteIndex)
        assertTrue(copyId != id)

        wheels.delete(id)
        assertNull(wheels.getWheel(id))
        assertEquals(1, wheels.observeWheels().first().size)
    }

    @Test
    fun reorderAndRetrieveKeepsOptionOrder() = runTest {
        val id = wheels.save(draft("Order", listOf("A", "B", "C")))
        wheels.save(draft("Order", listOf("C", "A", "B"), id = id))
        assertEquals(listOf("C", "A", "B"), wheels.getWheel(id)!!.options.map { it.text })
    }

    private fun draft(
        title: String,
        options: List<String>,
        id: Long? = null,
        palette: Int = 0,
    ) = WheelDraft(
        id = id,
        title = title,
        options = options.mapIndexed { index, text -> DraftOption(text, index) },
        paletteIndex = palette,
    )
}
