package com.example.foodcalorietracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import org.json.JSONArray
import org.json.JSONException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    // SharedPreferences Constants
    private val MEAL_LOG_PREFS = "MEAL_LOGS_FILE"
    private val MEAL_LOG_KEY = "MEAL_HISTORY_JSON"

    // UI Views
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateText: TextView
    private lateinit var chipGroup: ChipGroup

    // Data
    private lateinit var adapter: MealLogAdapter
    private val allMealLogs = mutableListOf<MealLog>()
    private val timestampParser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // Find Views
        recyclerView = findViewById(R.id.recycler_meal_history)
        emptyStateText = findViewById(R.id.text_raw_history_output)
        chipGroup = findViewById(R.id.chip_group_filters)

        // Setup RecyclerView
        adapter = MealLogAdapter(emptyList())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Setup UI Listeners and Load Data
        setupChipListeners()
        loadMealHistory()
    }

    /**
     * Loads the complete meal history from SharedPreferences into the 'allMealLogs' list.
     */
    private fun loadMealHistory() {
        val sharedPref: SharedPreferences = getSharedPreferences(MEAL_LOG_PREFS, Context.MODE_PRIVATE)
        val rawJson = sharedPref.getString(MEAL_LOG_KEY, "[]")

        allMealLogs.clear() // Clear list before reloading

        try {
            val logArray = JSONArray(rawJson)

            for (i in 0 until logArray.length()) {
                val entry = logArray.getJSONObject(i)
                // Parse all macro details
                val mealLog = MealLog(
                    title = entry.optString("meal_title", "Logged Meal"),
                    totalCalories = entry.optInt("total_calories", 0),
                    timestamp = entry.optString("timestamp", "N/A"),
                    totalProtein = entry.optInt("total_protein", 0),
                    totalCarbs = entry.optInt("total_carbs", 0),
                    totalFat = entry.optInt("total_fat", 0)
                )
                allMealLogs.add(mealLog)
            }

            // Apply the default filter (Today) after loading
            updateFilter(1) // 1 = Today

        } catch (e: JSONException) {
            Log.e("HistoryActivity", "Failed to parse meal history JSON", e)
            showEmptyState("ERROR: Failed to load history.")
        }
    }

    /**
     * Sets up the listeners for the filter chips.
     */
    private fun setupChipListeners() {
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            // Note: We only care about the first (and only) checked ID
            when (checkedIds.firstOrNull()) {
                R.id.chip_today -> updateFilter(1)  // 1 day
                R.id.chip_week -> updateFilter(7)   // 7 days
                R.id.chip_month -> updateFilter(30) // 30 days
            }
        }
    }

    /**
     * Filters the 'allMealLogs' list based on the selected day range and updates the adapter.
     */
    private fun updateFilter(days: Int) {
        val filteredList: List<MealLog>

        // "Today" (days=1) has special logic to only match the current date string
        if (days == 1) {
            val todayDateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            filteredList = allMealLogs.filter { it.timestamp.startsWith(todayDateString) }
        } else {
            // "Last 7/30 Days" logic
            val cutoff = Calendar.getInstance()
            cutoff.add(Calendar.DAY_OF_YEAR, -days) // Go back 'days' days
            // Set to the beginning of that day
            cutoff.set(Calendar.HOUR_OF_DAY, 0)
            cutoff.set(Calendar.MINUTE, 0)
            cutoff.set(Calendar.SECOND, 0)

            filteredList = allMealLogs.filter {
                try {
                    val logDate = timestampParser.parse(it.timestamp)
                    logDate != null && logDate.after(cutoff.time)
                } catch (e: Exception) {
                    false // Exclude if timestamp is unparseable
                }
            }
        }

        // Update the adapter with the filtered list
        adapter.updateList(filteredList)

        // Show/Hide the empty state message
        if (filteredList.isEmpty()) {
            showEmptyState("No meals found for this period.")
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyStateText.visibility = View.GONE
        }
    }

    /**
     * Helper to show the empty state message.
     */
    private fun showEmptyState(message: String) {
        recyclerView.visibility = View.GONE
        emptyStateText.visibility = View.VISIBLE
        emptyStateText.text = message
        emptyStateText.setTextColor(ContextCompat.getColor(this, R.color.black))
    }
}