package com.example.famsapce.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.famsapce.data.entity.SpaceEntity

@Dao
interface SpaceDao {

    @Insert
    suspend fun insertSpace(space: SpaceEntity)

    @Query("SELECT * FROM spaces ORDER BY createdAt ASC")
    suspend fun getAllSpaces(): List<SpaceEntity>
}
