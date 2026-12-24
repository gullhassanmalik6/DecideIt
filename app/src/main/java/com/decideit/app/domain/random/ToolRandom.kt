package com.decideit.app.domain.random

import com.decideit.app.domain.spin.IntRandom
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

enum class CoinSide { HEADS, TAILS }

data class DiceRoll(
    val faces: List<Int>,
    val sides: Int,
) {
    val total: Int get() = faces.sum()
}

@Singleton
class ToolRandom @Inject constructor(
    private val random: IntRandom,
) {
    fun coin(): CoinSide = if (random.nextInt(2) == 0) CoinSide.HEADS else CoinSide.TAILS

    fun dice(count: Int, sides: Int): DiceRoll {
        val safeCount = count.coerceIn(1, 6)
        val safeSides = sides.coerceIn(2, 100)
        return DiceRoll(
            faces = List(safeCount) { random.nextInt(safeSides) + 1 },
            sides = safeSides,
        )
    }

    fun number(minInclusive: Int, maxInclusive: Int): Int {
        val low = min(minInclusive, maxInclusive)
        val high = max(minInclusive, maxInclusive)
        val span = high - low + 1
        return low + random.nextInt(span)
    }

    fun yesNo(): Boolean = random.nextInt(2) == 0

    fun pickIndex(count: Int): Int = random.nextInt(count.coerceAtLeast(1))

    fun shuffled(count: Int): List<Int> {
        val items = (0 until count).toMutableList()
        for (index in items.lastIndex downTo 1) {
            val swap = random.nextInt(index + 1)
            val current = items[index]
            items[index] = items[swap]
            items[swap] = current
        }
        return items
    }
}
