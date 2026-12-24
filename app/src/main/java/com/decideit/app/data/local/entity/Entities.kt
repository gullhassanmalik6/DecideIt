package com.decideit.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "wheels")
data class WheelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastUsedAt: Long,
    @ColumnInfo(defaultValue = "0") val paletteIndex: Int = 0,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
)

@Entity(
    tableName = "wheel_options",
    foreignKeys = [
        ForeignKey(
            entity = WheelEntity::class,
            parentColumns = ["id"],
            childColumns = ["wheelId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["wheelId", "orderIndex"])],
)
data class WheelOptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wheelId: Long,
    val text: String,
    val orderIndex: Int,
    val colorIndex: Int,
    @ColumnInfo(defaultValue = "1") val weight: Int = 1,
)

@Entity(
    tableName = "spin_results",
    foreignKeys = [
        ForeignKey(
            entity = WheelEntity::class,
            parentColumns = ["id"],
            childColumns = ["wheelId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("wheelId"), Index("spunAt")],
)
data class SpinResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wheelId: Long?,
    val wheelTitleSnapshot: String,
    val selectedOptionText: String,
    val spunAt: Long,
)

data class WheelWithOptions(
    @Embedded val wheel: WheelEntity,
    @Relation(parentColumn = "id", entityColumn = "wheelId")
    val options: List<WheelOptionEntity>,
)
