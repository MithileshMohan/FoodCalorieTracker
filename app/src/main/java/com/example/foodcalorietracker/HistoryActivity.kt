package com.example.foodcalorietracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity for the user's Meal History screen.
 * CRITICAL FIX: Removed programmatic layout creation and now uses the activity_history.xml layout.
 */
class HistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set content from the XML layout file
        setContentView(R.layout.activity_history)

        // Future implementation: Set up a RecyclerView or list to display meal history
    }
}
