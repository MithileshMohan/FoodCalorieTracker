package com.example.foodcalorietracker

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.foodcalorietracker.MainActivity

// This Activity acts as a simple bridge to launch the main camera/tracker screen
class WelcomeActivity : AppCompatActivity() {

    // CRITICAL: Define the constant required by LoginActivity to pass the data.
    companion object {
        const val EXTRA_FIRST_NAME = "com.example.foodcalorietracker.FIRST_NAME"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Note: Your current design makes this Activity a quick bridge
        // that immediately redirects to MainActivity.

        // Retrieve the first name passed from LoginActivity
        val firstName = intent.getStringExtra(EXTRA_FIRST_NAME) ?: "User"

        // Log the successful reception of the name (useful for debugging)
        Log.d("WelcomeActivity", "User logged in: $firstName. Redirecting to Main Activity.")

        // Launch the Camera/Food Tracker Activity (MainActivity)
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)

        // Close this activity so the user cannot press back to the login screen
        finish()
    }
}
