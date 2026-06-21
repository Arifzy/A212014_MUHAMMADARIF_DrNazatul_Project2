package com.example.a212014_muhammadarif_drnazatul_project2.data

data class UserSession(
    val name: String = "User",
    val timeGoal: String = "0",
    val totalScore: Int = 0,
    val unlockedLevels: Set<String> = setOf("1"),
    val energy: Int = 0,
    val lastSetupDate: String = "",
    val syncMessage: String = "Not synced"
)
