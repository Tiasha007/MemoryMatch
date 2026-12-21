package com.example.memorymatch.model

import com.google.firebase.Timestamp

data class GameScore(
    val userId: String = "",
    val playerName: String = "",
    val score: Int = 0,
    val difficulty: String = "",
    val moves: Int = 0,
    val completionTimeSeconds: Long = 0L,
    val stars: Int = 0,
    val createdAt: Timestamp? = null
)