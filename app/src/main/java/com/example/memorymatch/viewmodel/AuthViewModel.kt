package com.example.memorymatch.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.memorymatch.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {

        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(
                errorMessage = "Please enter email and password"
            )
            return
        }

        viewModelScope.launch {

            _uiState.value = AuthUiState(isLoading = true)

            val result = repository.login(email, password)

            _uiState.value = result.fold(
                onSuccess = {
                    AuthUiState(isSuccess = true)
                },
                onFailure = {
                    AuthUiState(
                        errorMessage = it.localizedMessage
                            ?: "Login failed"
                    )
                }
            )
        }
    }

    fun register(
        name: String,
        email: String,
        password: String
    ) {

        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(
                errorMessage = "Please fill all fields"
            )
            return
        }

        if (password.length < 6) {
            _uiState.value = AuthUiState(
                errorMessage = "Password must be at least 6 characters"
            )
            return
        }

        viewModelScope.launch {

            _uiState.value = AuthUiState(isLoading = true)

            val result = repository.register(
                name,
                email,
                password
            )

            _uiState.value = result.fold(
                onSuccess = {
                    AuthUiState(isSuccess = true)
                },
                onFailure = {
                    AuthUiState(
                        errorMessage = it.localizedMessage
                            ?: "Registration failed"
                    )
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState()
    }
}
