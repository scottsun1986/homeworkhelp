package com.example.homeword

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val reward: Double,
    var notes: String? = null, // Add notes field
    var isCompleted: Boolean = false,
    var isRedeemed: Boolean = false
)