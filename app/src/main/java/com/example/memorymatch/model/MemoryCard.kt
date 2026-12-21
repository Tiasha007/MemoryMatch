package com.example.memorymatch.model

data class MemoryCard(
    val id: Int,
    val image: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
    val isHinted: Boolean = false
)
