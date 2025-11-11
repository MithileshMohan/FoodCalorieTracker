package com.example.foodcalorietracker

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Activity for the user's Dashboard screen.
 */
class DashboardActivity : AppCompatActivity() {

    // Constants for SharedPreferences access
    private val MEAL_LOG_PREFS = "MEAL_LOGS_FILE"
    private val MEAL_LOG_KEY = "MEAL_HISTORY_JSON"

    // Constants for Profile goal access
    private val USER_PREFS_FILE = "USER_PROFILE_PREFS"
    private val KEY_CALORIE_GOAL = "calorie_goal"
    private val KEY_PROTEIN_GOAL = "protein_goal"
    private val KEY_CARB_GOAL = "carb_goal"
    private val KEY_FAT_GOAL = "fat_goal"

    // Default goals (must match defaults in ProfileActivity)
    private val DEFAULT_CALORIE_GOAL = 2000
    private val DEFAULT_PROTEIN_GOAL = 150
    private val DEFAULT_CARB_GOAL = 200
    private val DEFAULT_FAT_GOAL = 70

    // Date formatter
    private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // Data Structure to hold consumption and goals
    data class MacroSummary(
        var caloriesConsumed: Int = 0,
        var proteinConsumed: Int = 0,
        var carbConsumed: Int = 0,
        var fatConsumed: Int = 0,
        val calorieGoal: Int,
        val proteinGoal: Int,
        val carbGoal: Int,
        val fatGoal: Int
    )

    // References for the included Macro views
    private lateinit var macroProteinView: View
    private lateinit var macroCarbView: View
    private lateinit var macroFatView: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        // Find views immediately after setContentView
        macroProteinView = findViewById(R.id.macro_protein)
        macroCarbView = findViewById(R.id.macro_carb)
        macroFatView = findViewById(R.id.macro_fat)

        // Set up listener for the Coach Advice button
        val adviceButton = findViewById<ImageButton>(R.id.button_get_advice)
        adviceButton.setOnClickListener {
            val intent = Intent(this, CoachAdviceActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadDailyData()
    }

    /**
     * Central function to load user goals and calculate today's consumption.
     */
    private fun loadDailyData() {
        // 1. Get Goals
        val profilePref: SharedPreferences = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)
        val summary = MacroSummary(
            calorieGoal = profilePref.getInt(KEY_CALORIE_GOAL, DEFAULT_CALORIE_GOAL),
            proteinGoal = profilePref.getInt(KEY_PROTEIN_GOAL, DEFAULT_PROTEIN_GOAL),
            carbGoal = profilePref.getInt(KEY_CARB_GOAL, DEFAULT_CARB_GOAL),
            fatGoal = profilePref.getInt(KEY_FAT_GOAL, DEFAULT_FAT_GOAL)
        )

        // 2. Calculate Consumption
        calculateConsumption(summary)

        // 3. Update UI
        updateDashboardUI(summary)
    }

    /**
     * Reads meal history and aggregates today's total macro consumption.
     */
    private fun calculateConsumption(summary: MacroSummary) {
        val today = DATE_FORMAT.format(Date())
        val mealLogPref: SharedPreferences = getSharedPreferences(MEAL_LOG_PREFS, Context.MODE_PRIVATE)
        val rawJson = mealLogPref.getString(MEAL_LOG_KEY, "[]")

        try {
            val logArray = JSONArray(rawJson)

            for (i in 0 until logArray.length()) {
                val entry = logArray.getJSONObject(i)
                val timestamp = entry.optString("timestamp", "")

                // Only process entries logged today
                if (timestamp.startsWith(today)) {
                    // Read the pre-calculated totals from the root of the log entry
                    summary.caloriesConsumed += entry.optInt("total_calories", 0)
                    summary.proteinConsumed += entry.optInt("total_protein", 0)
                    summary.carbConsumed += entry.optInt("total_carbs", 0)
                    summary.fatConsumed += entry.optInt("total_fat", 0)
                }
            }

        } catch (e: JSONException) {
            Log.e("DashboardActivity", "Error parsing meal history JSON: ${e.message}")
        }
    }

    /**
     * Updates the UI elements based on the calculated MacroSummary.
     */
    private fun updateDashboardUI(summary: MacroSummary) {
        // --- 1. Calorie Card Update ---
        val caloriesTextView = findViewById<TextView>(R.id.text_calories_today)
        caloriesTextView.text = "${summary.caloriesConsumed} / ${summary.calorieGoal} Cal"

        // --- 2. Macro Breakdown Update ---

        // Helper function to find views inside the included layout
        fun findStatViews(parentView: View): Pair<TextView, TextView> {
            val valueView = parentView.findViewById<TextView>(R.id.stat_value)
            val labelView = parentView.findViewById<TextView>(R.id.stat_label)
            return Pair(valueView, labelView)
        }

        // Helper function to determine the status color
        fun getStatusColor(consumed: Int, goal: Int): Int {
            if (goal == 0) return ContextCompat.getColor(this, R.color.black) // Avoid divide by zero

            val percentage = consumed.toFloat() / goal.toFloat()

            return when {
                percentage > 1.0 -> ContextCompat.getColor(this, R.color.color_red_status) // Over goal
                percentage >= 0.9 -> ContextCompat.getColor(this, R.color.green_700) // Goal met
                percentage > 0.0 -> ContextCompat.getColor(this, R.color.color_warning_status) // In progress
                else -> ContextCompat.getColor(this, R.color.black) // 0 consumption
            }
        }

        // Protein
        val (proteinValue, proteinLabel) = findStatViews(macroProteinView)
        proteinValue.text = "${summary.proteinConsumed}g"
        proteinLabel.text = "Protein (${summary.proteinGoal}g)"
        proteinValue.setTextColor(getStatusColor(summary.proteinConsumed, summary.proteinGoal))

        // Carb
        val (carbValue, carbLabel) = findStatViews(macroCarbView)
        carbValue.text = "${summary.carbConsumed}g"
        carbLabel.text = "Carbs (${summary.carbGoal}g)"
        carbValue.setTextColor(getStatusColor(summary.carbConsumed, summary.carbGoal))

        // Fat
        val (fatValue, fatLabel) = findStatViews(macroFatView)
        fatValue.text = "${summary.fatConsumed}g"
        fatLabel.text = "Fat (${summary.fatGoal}g)"
        fatValue.setTextColor(getStatusColor(summary.fatConsumed, summary.fatGoal))

        Log.d("DashboardActivity", "UI Updated. P:${summary.proteinConsumed}, C:${summary.carbConsumed}, F:${summary.fatConsumed}")
    }
}