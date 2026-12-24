package com.decideit.app.domain.rules

/**
 * Single place for wheel input limits. Change them here rather than in screens.
 */
data class WheelLimits(
    val minOptions: Int = 2,
    val maxOptions: Int = 50,
    val maxTitleLength: Int = 40,
    val maxOptionLength: Int = 60,
)
