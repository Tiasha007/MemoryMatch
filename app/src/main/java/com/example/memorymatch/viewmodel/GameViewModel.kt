package com.example.memorymatch.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.memorymatch.model.MemoryCard
import com.example.memorymatch.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GameUiState(
    val cards: List<MemoryCard> = emptyList(),
    val moves: Int = 0,
    val matchedPairs: Int = 0,
    val remainingSeconds: Int = 60,
    val difficulty: String = "Easy",
    val hintsRemaining: Int = 3,
    val isGameComplete: Boolean = false,
    val isTimeUp: Boolean = false,
    val moveLimit: Int = 20,
    val isOutOfMoves: Boolean = false,
    val stars: Int = 0
)

enum class GameSound {
    CLICK,
    SUCCESS,
    WRONG
}

class GameViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState = _uiState.asStateFlow()

    private val _soundEvents = MutableSharedFlow<GameSound>(
        extraBufferCapacity = 5
    )
    val soundEvents = _soundEvents.asSharedFlow()

    private var timerJob: Job? = null
    private var mismatchJob: Job? = null
    private var hintJob: Job? = null

    private var firstSelectedId: Int? = null
    private var secondSelectedId: Int? = null
    private var isChecking = false

    private fun timeForDifficulty(difficulty: String): Int {
        return when (difficulty) {
            "Easy" -> 60
            "Medium" -> 90
            "Hard" -> 120
            else -> 60
        }
    }

    // Fixed number of moves allowed per level.
    private fun moveLimitFor(difficulty: String): Int {
        return when (difficulty) {
            "Easy" -> 20
            "Medium" -> 28
            "Hard" -> 40
            else -> 20
        }
    }

    // 3 stars: used half the moves or less. 2 stars: three quarters or less.
    private fun starsFor(difficulty: String, moves: Int): Int {
        val limit = moveLimitFor(difficulty)
        return when {
            moves <= limit * 0.5 -> 3
            moves <= limit * 0.75 -> 2
            else -> 1
        }
    }

    private fun hintsForDifficulty(difficulty: String): Int {
        return if (difficulty == "Hard") 2 else 3
    }

    fun startGame(difficulty: String = "Easy") {

        timerJob?.cancel()
        mismatchJob?.cancel()
        hintJob?.cancel()

        firstSelectedId = null
        secondSelectedId = null
        isChecking = false

        val time = timeForDifficulty(difficulty)

        _uiState.value = GameUiState(
            cards = repository.createCards(
                when (difficulty) {
                    "Easy" -> 6
                    "Medium" -> 8
                    "Hard" -> 12
                    else -> 6
                }
            ),
            difficulty = difficulty,
            remainingSeconds = time,
            moveLimit = moveLimitFor(difficulty),
            hintsRemaining = hintsForDifficulty(difficulty)
        )

        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()

        timerJob = viewModelScope.launch {
            while (_uiState.value.remainingSeconds > 0 &&
                !_uiState.value.isGameComplete
            ) {
                delay(1000)

                val current = _uiState.value

                if (current.remainingSeconds <= 1) {
                    _uiState.value = current.copy(
                        remainingSeconds = 0,
                        isTimeUp = true
                    )
                    isChecking = true
                    break
                }

                _uiState.value = current.copy(
                    remainingSeconds = current.remainingSeconds - 1
                )
            }
        }
    }

    fun onCardClicked(cardId: Int) {

        val state = _uiState.value

        if (state.isGameComplete || state.isTimeUp ||
            state.isOutOfMoves || isChecking
        ) {
            return
        }

        val card = state.cards.find { it.id == cardId } ?: return

        if (card.isMatched || card.isFaceUp) return

        if (firstSelectedId == null) {

            firstSelectedId = cardId
            _soundEvents.tryEmit(GameSound.CLICK)

            updateCard(cardId) {
                it.copy(isFaceUp = true)
            }

            return
        }

        secondSelectedId = cardId
        _soundEvents.tryEmit(GameSound.CLICK)

        updateCard(cardId) {
            it.copy(isFaceUp = true)
        }

        isChecking = true

        val first = state.cards.find { it.id == firstSelectedId }
        val second = state.cards.find { it.id == secondSelectedId }

        _uiState.value = _uiState.value.copy(
            moves = _uiState.value.moves + 1
        )

        if (first?.image == second?.image) {

            _soundEvents.tryEmit(GameSound.SUCCESS)

            val updatedCards = _uiState.value.cards.map {
                if (it.id == firstSelectedId || it.id == secondSelectedId) {
                    it.copy(
                        isMatched = true,
                        isFaceUp = true,
                        isHinted = false
                    )
                } else {
                    it
                }
            }

            val matchedPairs = _uiState.value.matchedPairs + 1

            val completed = updatedCards.all { it.isMatched }

            val movesUsed = _uiState.value.moves
            val outOfMoves =
                !completed && movesUsed >= _uiState.value.moveLimit

            _uiState.value = _uiState.value.copy(
                cards = updatedCards,
                matchedPairs = matchedPairs,
                isGameComplete = completed,
                stars = if (completed) {
                    starsFor(_uiState.value.difficulty, movesUsed)
                } else {
                    0
                },
                isOutOfMoves = outOfMoves
            )

            resetSelection()

            if (completed || outOfMoves) {
                timerJob?.cancel()
            } else {
                isChecking = false
            }

        } else {

            _soundEvents.tryEmit(GameSound.WRONG)

            // Used the last allowed move on a wrong pair: game over.
            if (_uiState.value.moves >= _uiState.value.moveLimit) {
                _uiState.value = _uiState.value.copy(isOutOfMoves = true)
                timerJob?.cancel()
            }

            mismatchJob?.cancel()
            mismatchJob = viewModelScope.launch {

                delay(900)

                if (!_uiState.value.isTimeUp) {
                    val updatedCards = _uiState.value.cards.map {
                        if (it.id == firstSelectedId ||
                            it.id == secondSelectedId
                        ) {
                            it.copy(isFaceUp = false)
                        } else {
                            it
                        }
                    }

                    _uiState.value = _uiState.value.copy(
                        cards = updatedCards
                    )
                }

                resetSelection()
                isChecking = _uiState.value.isTimeUp ||
                        _uiState.value.isOutOfMoves
            }
        }
    }

    fun showHint() {

        val state = _uiState.value

        if (state.isGameComplete || state.isTimeUp || state.isOutOfMoves ||
            state.hintsRemaining <= 0 || isChecking
        ) {
            return
        }

        val availableCards = state.cards.filter {
            !it.isMatched && !it.isFaceUp
        }

        val matchingPair = availableCards
            .groupBy { it.image }
            .values
            .firstOrNull { it.size >= 2 }

        if (matchingPair == null) return

        hintJob?.cancel()

        val firstId = matchingPair[0].id
        val secondId = matchingPair[1].id

        _uiState.value = state.copy(
            hintsRemaining = state.hintsRemaining - 1,
            cards = state.cards.map {
                if (it.id == firstId || it.id == secondId) {
                    it.copy(isHinted = true)
                } else {
                    it
                }
            }
        )

        hintJob = viewModelScope.launch {
            delay(1800)

            _uiState.value = _uiState.value.copy(
                cards = _uiState.value.cards.map {
                    it.copy(isHinted = false)
                }
            )
        }
    }

    private fun updateCard(
        cardId: Int,
        update: (MemoryCard) -> MemoryCard
    ) {
        _uiState.value = _uiState.value.copy(
            cards = _uiState.value.cards.map {
                if (it.id == cardId) update(it) else it
            }
        )
    }

    private fun resetSelection() {
        firstSelectedId = null
        secondSelectedId = null
    }

    override fun onCleared() {
        timerJob?.cancel()
        mismatchJob?.cancel()
        hintJob?.cancel()
        super.onCleared()
    }
}