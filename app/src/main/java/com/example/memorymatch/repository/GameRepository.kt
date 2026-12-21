package com.example.memorymatch.repository

import com.example.memorymatch.model.MemoryCard

class GameRepository {

    // Calm, nature-themed pictures: butterflies, flowers, sea life, sky.
    private val images = listOf(
        "🦋", "🌸", "🐠", "🌙",
        "☁️", "🍃", "🐚", "🌈",
        "🌻", "🐢", "🐬", "🌼"
    )

    fun createCards(pairCount: Int): List<MemoryCard> {

        require(pairCount in 1..images.size) {
            "Invalid pair count"
        }

        val selectedImages = images.take(pairCount)

        return (selectedImages + selectedImages)
            .shuffled()
            .mapIndexed { index, image ->
                MemoryCard(
                    id = index,
                    image = image
                )
            }
    }
}