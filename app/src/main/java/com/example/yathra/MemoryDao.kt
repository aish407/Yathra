package com.example.yathra

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MemoryDao {

    @Insert
    suspend fun insert(memory: Memory)

    @Query("SELECT * FROM Memory WHERE date = :date")
    suspend fun getMemoryByDate(date: String): List<Memory>
}