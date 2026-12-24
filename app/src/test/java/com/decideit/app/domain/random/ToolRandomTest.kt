package com.decideit.app.domain.random

import com.decideit.app.domain.spin.IntRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolRandomTest {
    @Test
    fun coinDiceAndRangeStayInsideBounds() {
        var next = 0
        val random = ToolRandom(IntRandom { until -> next++ % until })
        assertEquals(CoinSide.HEADS, random.coin())
        val dice = random.dice(2, 6)
        assertEquals(2, dice.faces.size)
        dice.faces.forEach { face -> assertTrue(face in 1..6) }
        val value = random.number(5, 7)
        assertTrue(value in 5..7)
    }
}
