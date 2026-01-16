package com.example.homeword

object RewardUtil {
    fun getBaseReward(currentStreak: Int): Int {
        return if (currentStreak >= 5) 2 else 1
    }
}
