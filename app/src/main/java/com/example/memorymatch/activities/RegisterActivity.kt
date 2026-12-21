package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.memorymatch.databinding.ActivityRegisterBinding
import com.example.memorymatch.factory.AuthViewModelFactory
import com.example.memorymatch.repository.AuthRepository
import com.example.memorymatch.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val factory = AuthViewModelFactory(AuthRepository())

        authViewModel = ViewModelProvider(
            this, factory
        )[AuthViewModel::class.java]

        setupListeners()
        observeState()
    }

    private fun setupListeners() {

        binding.btnRegister.setOnClickListener {

            authViewModel.register(
                binding.etName.text.toString().trim(),
                binding.etEmail.text.toString().trim(),
                binding.etPassword.text.toString()
            )
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun observeState() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                authViewModel.uiState.collect { state ->

                    binding.progressBar.visibility =
                        if (state.isLoading) View.VISIBLE
                        else View.GONE

                    binding.btnRegister.isEnabled = !state.isLoading

                    state.errorMessage?.let {
                        Toast.makeText(
                            this@RegisterActivity,
                            it,
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    if (state.isSuccess) {

                        Toast.makeText(
                            this@RegisterActivity,
                            "Account created successfully!",
                            Toast.LENGTH_SHORT
                        ).show()

                        // Clear the back stack so Back never returns
                        // to the Login or Register pages.
                        val intent = Intent(
                            this@RegisterActivity,
                            HomeActivity::class.java
                        )
                        intent.flags =
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK

                        startActivity(intent)
                        finish()
                    }
                }
            }
        }
    }
}