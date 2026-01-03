package com.example.famsapce.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "member_qr",
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["memberId"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MemberQrEntity(
    @PrimaryKey(autoGenerate = true)
    val qrId: Int = 0,
    val memberId: Int,
    val cloudToken: String?,
    val isActive: Boolean = false,
    val syncedAt: Long?
)
