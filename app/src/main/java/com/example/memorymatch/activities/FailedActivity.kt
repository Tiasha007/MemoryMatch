package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.memorymatch.MainActivity
import com.example.memorymatch.R

class FailedActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_failed)

        val level = intent.getIntExtra("failed_level", 1)
        val reason = intent.getStringExtra("fail_reason") ?: "time"

        findViewById<TextView>(R.id.tvFailedLevel).text = "Level $level"

        // Different text depending on how the player lost.
        if (reason == "moves") {
            findViewById<TextView>(R.id.tvFailedTitle).text = "Out of Moves!"
            findViewById<TextView>(R.id.tvFailedMessage).text =
                "So close! Try matching with\nfewer flips next time. 💪"
        } else {
            findViewById<TextView>(R.id.tvFailedTitle).text = "Time's Up!"
            findViewById<TextView>(R.id.tvFailedMessage).text =
                "So close! Don't give up,\nyou've got this. 💪"
        }

        // little pop-in animation for the illustration
        findViewById<android.view.View>(R.id.imgFailed).apply {
            scaleX = 0f
            scaleY = 0f
            animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(600)
                .setInterpolator(OvershootInterpolator())
                .start()
        }

        findViewById<android.view.View>(R.id.btnTryAgain).setOnClickListener {
            tryAgain(level)
        }

        findViewById<android.view.View>(R.id.btnFailedLeaderboard).setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        // Back button = Try Again (so the player never lands on a finished game)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                tryAgain(level)
            }
        })
    }

    private fun tryAgain(level: Int) {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("start_level", level)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }
}