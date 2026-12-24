package com.decideit.app.domain.spin

import com.decideit.app.domain.rules.WheelLimits
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpinPlannerTest {
    @Test
    fun pointerLandsOnChosenSegmentForEveryCountAndStartAngle() {
        val startAngles = listOf(0f, 12.5f, -40f, 720f, 1234.5f)
        for (count in 2..50) {
            for (index in 0 until count) {
                for (current in startAngles) {
                    val target = WheelGeometry.rotationForWinner(
                        winnerIndex = index,
                        optionCount = count,
                        currentRotation = current,
                        minimumExtraTurns = SpinPlanner.EXTRA_TURNS,
                    )
                    assertEquals(
                        "count=$count index=$index current=$current",
                        index,
                        WheelGeometry.winnerIndexAtRotation(target, count),
                    )
                    assertTrue(target - current >= SpinPlanner.EXTRA_TURNS * 360f - 0.2f)
                }
            }
        }
    }

    @Test
    fun plannerUsesTheInjectedRandomIndex() {
        val planner = SpinPlanner(IntRandom { 3 }, WheelLimits())
        val result = planner.plan(optionCount = 8, currentRotationDegrees = 10f)
        val ready = result as SpinPlanResult.Ready
        assertEquals(3, ready.plan.winnerIndex)
        assertEquals(3, WheelGeometry.winnerIndexAtRotation(ready.plan.targetRotationDegrees, 8))
    }

    @Test
    fun everyIndexIsReachable() {
        val count = 6
        val seen = mutableSetOf<Int>()
        var next = 0
        val planner = SpinPlanner(IntRandom { next++ }, WheelLimits())
        repeat(count) {
            val ready = planner.plan(count, 0f) as SpinPlanResult.Ready
            seen += ready.plan.winnerIndex
        }
        assertEquals((0 until count).toSet(), seen)
    }

    @Test
    fun weightedPointerLandsOnChosenSegment() {
        val weights = listOf(1, 3, 2, 4)
        for (index in weights.indices) {
            val target = WheelGeometry.rotationForWinner(
                winnerIndex = index,
                weights = weights,
                currentRotation = 18f,
                minimumExtraTurns = SpinPlanner.EXTRA_TURNS,
            )
            assertEquals(index, WheelGeometry.winnerIndexAtRotation(target, weights))
        }
    }

    @Test
    fun rejectsTooFewAndTooManyOptions() {
        val planner = SpinPlanner(IntRandom { 0 }, WheelLimits(minOptions = 2, maxOptions = 4))
        assertEquals(SpinPlanResult.NotEnoughOptions, planner.plan(1, 0f))
        assertEquals(SpinPlanResult.TooManyOptions, planner.plan(5, 0f))
    }

    @Test
    fun repeatedDrawsAreNotStuckOnOneOption() {
        val random = Random(42)
        val planner = SpinPlanner(IntRandom { random.nextInt(it) }, WheelLimits())
        val counts = IntArray(4)
        repeat(4_000) {
            val ready = planner.plan(4, 0f) as SpinPlanResult.Ready
            counts[ready.plan.winnerIndex]++
        }
        counts.forEach { count ->
            assertTrue("count=$count", count in 800..1_200)
        }
    }
}
