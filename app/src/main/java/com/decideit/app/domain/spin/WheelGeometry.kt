package com.decideit.app.domain.spin

/**
 * Wheel angles are in degrees, clockwise, with 0 at 3 o'clock. That matches [android.graphics.Canvas.drawArc].
 * The pointer is fixed at the top of the wheel.
 *
 * The winner is chosen first. [rotationForWinner] then computes the rotation that places the
 * center of that segment under the pointer. Rendering must not choose a different winner.
 */
object WheelGeometry {
    const val POINTER_DEGREES = -90f

    fun sweep(optionCount: Int): Float = 360f / optionCount

    fun sweeps(weights: List<Int>): FloatArray {
        val safe = weights.map { it.coerceAtLeast(1) }
        val total = safe.sum().coerceAtLeast(1).toFloat()
        return FloatArray(safe.size) { index -> 360f * safe[index] / total }
    }

    fun segmentStart(index: Int, optionCount: Int): Float =
        POINTER_DEGREES + index * sweep(optionCount)

    fun segmentStart(index: Int, weights: List<Int>): Float {
        val sweeps = sweeps(weights)
        var start = POINTER_DEGREES
        for (i in 0 until index) start += sweeps[i]
        return start
    }

    fun normalize(degrees: Float): Float {
        val wrapped = degrees % 360f
        return if (wrapped < 0f) wrapped + 360f else wrapped
    }

    fun rotationForWinner(
        winnerIndex: Int,
        optionCount: Int,
        currentRotation: Float,
        minimumExtraTurns: Int,
    ): Float = rotationForWinner(
        winnerIndex = winnerIndex,
        weights = List(optionCount) { 1 },
        currentRotation = currentRotation,
        minimumExtraTurns = minimumExtraTurns,
    )

    fun rotationForWinner(
        winnerIndex: Int,
        weights: List<Int>,
        currentRotation: Float,
        minimumExtraTurns: Int,
    ): Float {
        val sweeps = sweeps(weights)
        val start = segmentStart(winnerIndex, weights) - POINTER_DEGREES
        val center = start + sweeps[winnerIndex] / 2f
        val desired = normalize(-center)
        val current = normalize(currentRotation)
        var delta = desired - current
        if (delta <= 0.01f) delta += 360f
        return currentRotation + minimumExtraTurns * 360f + delta
    }

    fun winnerIndexAtRotation(rotation: Float, optionCount: Int): Int =
        winnerIndexAtRotation(rotation, List(optionCount) { 1 })

    fun winnerIndexAtRotation(rotation: Float, weights: List<Int>): Int {
        val sweeps = sweeps(weights)
        val offset = normalize(-rotation)
        var accumulated = 0f
        for (index in sweeps.indices) {
            accumulated += sweeps[index]
            if (offset < accumulated - 0.001f || index == sweeps.lastIndex) {
                return index
            }
        }
        return sweeps.lastIndex.coerceAtLeast(0)
    }

    fun equalWeights(optionCount: Int): List<Int> = List(optionCount) { 1 }
}
