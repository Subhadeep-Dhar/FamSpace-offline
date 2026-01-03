package com.example.famsapce.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "spaces")
data class SpaceEntity(
    @PrimaryKey(autoGenerate = true)
    val spaceId: Int = 0,
    val spaceName: String,
    val controllerDeviceId: String,
    val createdAt: Long = System.currentTimeMillis()
)
