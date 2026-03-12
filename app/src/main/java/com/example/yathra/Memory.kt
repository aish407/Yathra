package com.example.yathra

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Memory(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val content: String,

    val date: String
)