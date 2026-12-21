
package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.memorymatch.MainActivity
import com.example.memorymatch.databinding.ActivityHomeBinding
import com.example.memorymatch.repository.AuthRepository

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val user = authRepository.currentUser

        if (user == null) {
            openLogin()
            return
        }

        binding.tvWelcome.text =
            "Welcome, ${user.displayName ?: user.email ?: "Player"}!"

        // Play Game
        binding.btnPlay.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
            )
        }

        // Open Leaderboard
        binding.btnLeaderboard.setOnClickListener {
            startActivity(
                Intent(this, LeaderboardActivity::class.java)
            )
        }

        // Logout
        binding.btnLogout.setOnClickListener {
            authRepository.logout()
            openLogin()
        }
    }

    private fun openLogin() {
        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
