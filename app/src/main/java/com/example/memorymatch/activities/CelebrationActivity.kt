package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.memorymatch.MainActivity
import com.example.memorymatch.R

class CelebrationActivity : AppCompatActivity() {

    private var completedLevel = 1

    private lateinit var tvCongratulations: TextView
    private lateinit var tvLevelCompleted: TextView
    private lateinit var tvStars: TextView
    private lateinit var tvMovesUsed: TextView
    private lateinit var btnUnlockNextLevel: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_celebration)

        // Connect XML views
        tvCongratulations = findViewById(R.id.tvCongratulations)
        tvLevelCompleted = findViewById(R.id.tvLevelCompleted)
        tvStars = findViewById(R.id.tvStars)
        tvMovesUsed = findViewById(R.id.tvMovesUsed)
        btnUnlockNextLevel = findViewById(R.id.btnUnlockNextLevel)

        completedLevel = intent.getIntExtra(
            "completed_level",
            1
        )

        showCelebration()
        showStars()

        btnUnlockNextLevel.setOnClickListener {

            val nextLevel = if (completedLevel < 3) {
                completedLevel + 1
            } else {
                1
            }

            val gameIntent = Intent(
                this,
                MainActivity::class.java
            )

            gameIntent.putExtra("start_level", nextLevel)

            startActivity(gameIntent)
            finish()
        }
    }

    // Show the stars earned and the moves used, with a little pop.
    private fun showStars() {

        val stars = intent.getIntExtra("stars", 0).coerceIn(0, 3)
        val moves = intent.getIntExtra("moves", 0)
        val moveLimit = intent.getIntExtra("move_limit", 0)

        tvStars.text = "⭐".repeat(stars) + "☆".repeat(3 - stars)

        tvMovesUsed.text = if (moveLimit > 0) {
            "Moves used: $moves / $moveLimit"
        } else {
            "Moves used: $moves"
        }

        tvStars.scaleX = 0f
        tvStars.scaleY = 0f
        tvStars.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(400)
            .setDuration(700)
            .setInterpolator(OvershootInterpolator(2f))
            .start()
    }

    private fun showCelebration() {

        tvLevelCompleted.text =
            "Level $completedLevel Completed!"

        when (completedLevel) {

            1 -> {
                tvCongratulations.text =
                    "🎉 Congratulations! 🎉"

                btnUnlockNextLevel.text =
                    "🔓 Unlock Level 2"
            }

            2 -> {
                tvCongratulations.text =
                    "🌟 Fantastic Work! 🌟"

                btnUnlockNextLevel.text =
                    "🔓 Unlock Level 3"
            }

            3 -> {
                tvCongratulations.text =
                    "🏆 You Are A Champion! 🏆"

                tvLevelCompleted.text =
                    "You Completed All Levels!"

                btnUnlockNextLevel.setOnClickListener {

                    val nextLevel = if (completedLevel < 3) {
                        completedLevel + 1
                    } else {
                        1
                    }

                    val gameIntent = Intent(
                        this,
                        MainActivity::class.java
                    )

                    gameIntent.putExtra("start_level", nextLevel)

                    gameIntent.addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )

                    startActivity(gameIntent)
                    finish()
                }
            }
        }
    }
}