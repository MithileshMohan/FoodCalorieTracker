package com.example.foodcalorietracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity for the user's Dashboard screen.
 * CRITICAL FIX: Removed programmatic layout creation and now uses the activity_dashboard.xml layout.
 */
class DashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set content from the XML layout file
        setContentView(R.layout.activity_dashboard)

        // Future implementation: Load actual data into the views defined in activity_dashboard.xml
        // Example: findViewById<TextView>(R.id.dashboard_title).text = "Welcome Back!"
    }
}
