package com.decideit.app.domain.spin

import com.decideit.app.domain.rules.WheelLimits

fun interface IntRandom {
    fun nextInt(untilExclusive: Int): Int
}

data class SpinPlan(
    val winnerIndex: Int,
    val targetRotationDegrees: Float,
)

sealed interface SpinPlanResult {
    data class Ready(val plan: SpinPlan) : SpinPlanResult
    data object NotEnoughOptions : SpinPlanResult
    data object TooManyOptions : SpinPlanResult
}

class SpinPlanner(
    private val random: IntRandom,
    private val limits: WheelLimits,
) {
    fun plan(optionCount: Int, currentRotationDegrees: Float): SpinPlanResult =
        plan(List(optionCount) { 1 }, currentRotationDegrees)

    fun plan(weights: List<Int>, currentRotationDegrees: Float): SpinPlanResult {
        val optionCount = weights.size
        if (optionCount < limits.minOptions) return SpinPlanResult.NotEnoughOptions
        if (optionCount > limits.maxOptions) return SpinPlanResult.TooManyOptions
        val winnerIndex = pickWeighted(weights)
        val target = WheelGeometry.rotationForWinner(
            winnerIndex = winnerIndex,
            weights = weights,
            currentRotation = currentRotationDegrees,
            minimumExtraTurns = EXTRA_TURNS,
        )
        return SpinPlanResult.Ready(SpinPlan(winnerIndex, target))
    }

    fun pickWeighted(weights: List<Int>): Int {
        val safe = weights.map { it.coerceAtLeast(1) }
        val total = safe.sum().coerceAtLeast(1)
        var ticket = random.nextInt(total)
        safe.forEachIndexed { index, weight ->
            ticket -= weight
            if (ticket < 0) return index
        }
        return safe.lastIndex
    }

    companion object {
        const val EXTRA_TURNS = 5
        const val ANIMATION_DURATION_MS = 3_600L
    }
}
