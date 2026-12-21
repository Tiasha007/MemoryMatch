package com.example.memorymatch.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.memorymatch.repository.GameRepository
import com.example.memorymatch.viewmodel.GameViewModel

class GameViewModelFactory(
    private val repository: GameRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {

            @Suppress("UNCHECKED_CAST")
            return GameViewModel(repository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}
