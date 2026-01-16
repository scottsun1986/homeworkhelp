package com.example.homeword

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Insert
    suspend fun insert(goal: Goal)

    @Update
    suspend fun update(goal: Goal)

    @Delete
    suspend fun delete(goal: Goal)

    @Query("SELECT * FROM goals ORDER BY id DESC")
    fun getAllGoals(): Flow<List<Goal>>
    
    @Query("UPDATE goals SET isRedeemed = 1 WHERE isCompleted = 1 AND isRedeemed = 0")
    suspend fun redeemAllCompleted()
}