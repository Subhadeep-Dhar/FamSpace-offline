package com.example.famsapce.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.famsapce.data.entity.MemberQrEntity

@Dao
interface MemberQrDao {

    @Insert
    suspend fun insertQr(qr: MemberQrEntity)

    @Query("SELECT * FROM member_qr WHERE memberId = :memberId LIMIT 1")
    suspend fun getQrForMember(memberId: Int): MemberQrEntity?
}
