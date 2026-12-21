
package com.example.memorymatch.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.memorymatch.R

class SplashActivity : AppCompatActivity() {

    private val splashDuration = 2500L

    private val splashHandler = Handler(Looper.getMainLooper())

    private val openLoginRunnable = Runnable {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        splashHandler.postDelayed(
            openLoginRunnable,
            splashDuration
        )
    }

    override fun onDestroy() {
        splashHandler.removeCallbacks(openLoginRunnable)
        super.onDestroy()
    }
}
