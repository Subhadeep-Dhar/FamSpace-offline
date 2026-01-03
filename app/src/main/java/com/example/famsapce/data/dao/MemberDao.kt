package com.example.famsapce.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.famsapce.data.entity.MemberEntity

@Dao
interface MemberDao {

    @Insert
    suspend fun insertMember(member: MemberEntity)

    @Delete
    suspend fun deleteMember(member: MemberEntity)

    @Update
    suspend fun updateMember(member: MemberEntity)

    @Query("SELECT * FROM members ORDER BY createdAt ASC")
    suspend fun getAllMembers(): List<MemberEntity>

    @Query("SELECT * FROM members WHERE name LIKE '%' || :query || '%' ORDER BY createdAt ASC")
    suspend fun searchMembers(query: String): List<MemberEntity>
}
