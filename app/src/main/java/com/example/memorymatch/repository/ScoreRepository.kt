package com.example.memorymatch.repository

import com.example.memorymatch.model.GameScore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ScoreRepository(
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance()
) {

    private val scoresCollection = firestore.collection("scores")

    suspend fun saveScore(gameScore: GameScore) {
        val scoreData = hashMapOf(
            "userId" to gameScore.userId,
            "playerName" to gameScore.playerName,
            "score" to gameScore.score,
            "difficulty" to gameScore.difficulty,
            "moves" to gameScore.moves,
            "completionTimeSeconds" to gameScore.completionTimeSeconds,
            "stars" to gameScore.stars,
            "createdAt" to FieldValue.serverTimestamp()
        )

        scoresCollection.add(scoreData).await()
    }

    // Ranking: most stars first, then fewest moves, then fastest time.
    // Sorted here (not in Firestore) so older scores without a "stars"
    // field are still included and no extra Firestore index is needed.
    suspend fun getLeaderboard(): List<GameScore> {

        val snapshot = scoresCollection
            .limit(500)
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(GameScore::class.java)
        }.sortedWith(
            compareByDescending<GameScore> { it.stars }
                .thenBy { it.moves }
                .thenBy { it.completionTimeSeconds }
        ).take(100)
    }
}