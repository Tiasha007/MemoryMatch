package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.memorymatch.databinding.ActivityLoginBinding
import com.example.memorymatch.factory.AuthViewModelFactory
import com.example.memorymatch.repository.AuthRepository
import com.example.memorymatch.viewmodel.AuthViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.memorymatch.R

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var authViewModel: AuthViewModel

    private lateinit var credentialManager: CredentialManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Already signed in (email or Google)? Skip the login page.
        // Firebase remembers the user until they log out.
        if (FirebaseAuth.getInstance().currentUser != null) {
            openHome()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        credentialManager = CredentialManager.create(this)

        setupViewModel()
        setupListeners()
        observeState()
    }

    private fun setupViewModel() {

        val repository = AuthRepository()
        val factory = AuthViewModelFactory(repository)

        authViewModel = ViewModelProvider(
            this,
            factory
        )[AuthViewModel::class.java]
    }

    private fun setupListeners() {

        // Email and Password Login
        binding.btnLogin.setOnClickListener {

            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()

            authViewModel.login(email, password)
        }

        // Open Registration Screen
        binding.tvRegister.setOnClickListener {

            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        // Google Sign-In
        binding.btnGoogleLogin.setOnClickListener {
            signInWithGoogle()
        }
    }

    private fun signInWithGoogle() {

        lifecycleScope.launch {

            try {

                binding.progressBar.visibility = View.VISIBLE
                binding.btnGoogleLogin.isEnabled = false
                binding.btnLogin.isEnabled = false

                // Step 1: Configure Google account selection
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(
                        getString(R.string.default_web_client_id)
                    )
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()

                // Step 2: Create credential request
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                // Step 3: Open Google account selection
                val result = credentialManager.getCredential(
                    context = this@LoginActivity,
                    request = request
                )

                // Step 4: Read Google ID token
                val googleCredential =
                    GoogleIdTokenCredential.createFrom(
                        result.credential.data
                    )

                val idToken = googleCredential.idToken

                // Step 5: Create Firebase credential
                val firebaseCredential =
                    GoogleAuthProvider.getCredential(
                        idToken,
                        null
                    )

                // Step 6: Authenticate with Firebase
                FirebaseAuth.getInstance()
                    .signInWithCredential(firebaseCredential)
                    .await()

                Toast.makeText(
                    this@LoginActivity,
                    "Google Sign-In successful!",
                    Toast.LENGTH_SHORT
                ).show()

                // Step 7: Open Home Screen
                openHome()

            } catch (e: Exception) {

                Toast.makeText(
                    this@LoginActivity,
                    "Google Sign-In failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                binding.progressBar.visibility = View.GONE
                binding.btnGoogleLogin.isEnabled = true
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun observeState() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                authViewModel.uiState.collect { state ->

                    binding.progressBar.visibility =
                        if (state.isLoading) View.VISIBLE
                        else View.GONE

                    binding.btnLogin.isEnabled = !state.isLoading

                    state.errorMessage?.let {

                        Toast.makeText(
                            this@LoginActivity,
                            it,
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    if (state.isSuccess) {

                        Toast.makeText(
                            this@LoginActivity,
                            "Login successful!",
                            Toast.LENGTH_SHORT
                        ).show()

                        openHome()
                    }
                }
            }
        }
    }

    private fun openHome() {

        val intent = Intent(this, HomeActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}