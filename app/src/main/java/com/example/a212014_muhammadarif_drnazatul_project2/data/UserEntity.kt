package com.example.a212014_muhammadarif_drnazatul_project2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_table")
data class UserEntity(
    @PrimaryKey val id: Int = 0,
    val name: String,
    val timeGoal: String,
    val totalScore: Int,
    val currentScore: Int = 0,
    val steps: Int = 0,
    val energy: Int = 0,
    val unlockedLevelsJson: String = "1"
)