package com.example.homeword

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String,
    val description: String,
    val status: String, // "completed", "missed", "incomplete"
    val streak: Int,
    val reward: Double,
    var isRedeemed: Boolean = false,
    val photoPath: String? // To store the URI of the photo
)