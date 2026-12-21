package com.example.memorymatch.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.memorymatch.model.GameScore
import com.example.memorymatch.repository.ScoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class LeaderboardUiState(
    val isLoading: Boolean = false,
    val scores: List<GameScore> = emptyList(),
    val errorMessage: String? = null
)

class LeaderboardViewModel(
    private val repository: ScoreRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeaderboardUiState())
    val uiState: StateFlow<LeaderboardUiState> = _uiState

    fun loadLeaderboard() {
        viewModelScope.launch {
            _uiState.value = LeaderboardUiState(isLoading = true)

            try {
                val scores = repository.getLeaderboard()

                _uiState.value = LeaderboardUiState(
                    isLoading = false,
                    scores = scores
                )

            } catch (e: Exception) {
                _uiState.value = LeaderboardUiState(
                    isLoading = false,
                    errorMessage = e.message ?: "Unable to load leaderboard"
                )
            }
        }
    }
}
