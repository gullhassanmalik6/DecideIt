package com.decideit.app.data.mapper

import com.decideit.app.data.local.entity.SpinResultEntity
import com.decideit.app.data.local.entity.WheelOptionEntity
import com.decideit.app.data.local.entity.WheelWithOptions
import com.decideit.app.domain.model.SpinRecord
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelOption

fun WheelWithOptions.toDomain(): Wheel {
    val sorted = options.sortedBy { it.orderIndex }
    return Wheel(
        id = wheel.id,
        title = wheel.title,
        options = sorted.map { it.toDomain() },
        createdAt = wheel.createdAt,
        updatedAt = wheel.updatedAt,
        lastUsedAt = wheel.lastUsedAt,
        paletteIndex = wheel.paletteIndex,
        isFavorite = wheel.isFavorite,
    )
}

fun WheelOptionEntity.toDomain(): WheelOption = WheelOption(
    id = id,
    text = text,
    orderIndex = orderIndex,
    colorIndex = colorIndex,
    weight = weight.coerceAtLeast(1),
)

fun SpinResultEntity.toDomain(): SpinRecord = SpinRecord(
    id = id,
    wheelId = wheelId,
    wheelTitle = wheelTitleSnapshot,
    selectedOption = selectedOptionText,
    spunAt = spunAt,
)
