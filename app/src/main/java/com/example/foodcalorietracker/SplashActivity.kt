package com.example.foodcalorietracker

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val SPLASH_DELAY: Long = 1500 // 1.5 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Use a Handler to delay the transition
        Handler(Looper.getMainLooper()).postDelayed({
            // Start the Login Activity
            val intent = Intent(this, LoginScreenActivity::class.java)
            startActivity(intent)

            // Close this activity so the user can't press "Back" to it
            finish()
        }, SPLASH_DELAY)
    }
}