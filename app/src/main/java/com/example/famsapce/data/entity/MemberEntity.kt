package com.example.famsapce.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true)
    val memberId: Int = 0,
    val spaceId: Int,
    val name: String,
    val role: String?,
    val createdAt: Long = System.currentTimeMillis()
)
