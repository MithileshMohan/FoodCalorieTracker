package com.example.foodcalorietracker

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ResultActivity : AppCompatActivity() {

    private val TAG = "ResultActivity"
    private val MEAL_LOG_PREFS = "MEAL_LOGS_FILE"
    private val MEAL_LOG_KEY = "MEAL_HISTORY_JSON"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        val linearLayout = findViewById<LinearLayout>(R.id.results_container)
        val apiResultString = intent.getStringExtra("API_RESULT")

        if (apiResultString.isNullOrBlank()) {
            showError(linearLayout, "Error: No data received from analysis.")
            return
        }

        try {
            val jsonResult = JSONObject(apiResultString)

            if (jsonResult.has("error")) {
                showError(linearLayout, "Analysis Failed: ${jsonResult.getString("error")}")
                return
            }

            val mealsArray = jsonResult.optJSONArray("meals")
            if (mealsArray != null && mealsArray.length() > 0) {
                var totalCalories = 0
                var totalProtein = 0
                var totalCarbs = 0
                var totalFat = 0

                // 1. Loop through all items and display them
                for (i in 0 until mealsArray.length()) {
                    val foodItem = mealsArray.getJSONObject(i)
                    val name = foodItem.optString("item", "Unknown Item")
                    val quantity = foodItem.optString("quantity", "N/A")
                    val calories = foodItem.optDouble("calories", 0.0).toInt()
                    val protein = foodItem.optDouble("protein", 0.0).toInt()
                    val fat = foodItem.optDouble("fat", 0.0).toInt()
                    val carbs = foodItem.optDouble("carbs", 0.0).toInt()

                    totalCalories += calories
                    totalProtein += protein
                    totalCarbs += carbs
                    totalFat += fat

                    addDetailedFoodItemView(linearLayout, name, quantity, calories, protein, fat, carbs)
                }

                // 2. Calculate final total (prefer root value if it exists)
                val finalTotal = jsonResult.optInt("total_calories", -1).let {
                    if (it >= 0) it else totalCalories
                }

                // 3. Save to History
                saveMealLog(finalTotal, totalProtein, totalCarbs, totalFat, mealsArray)

                // 4. Display Total at the bottom
                addTotalCaloriesView(linearLayout, finalTotal)

            } else {
                showError(linearLayout, "No food items could be identified.")
            }

        } catch (e: JSONException) {
            Log.e(TAG, "JSON Parsing Error: ${e.message}")
            showError(linearLayout, "Error: Data format was invalid.")
        } catch (e: Exception) {
            Log.e(TAG, "Unknown Error: ${e.message}")
            showError(linearLayout, "An unexpected error occurred.")
        }
    }

    private fun saveMealLog(totalCalories: Int, totalProtein: Int, totalCarbs: Int, totalFat: Int, mealsArray: JSONArray) {
        val sharedPref = getSharedPreferences(MEAL_LOG_PREFS, Context.MODE_PRIVATE)
        val existingJsonString = sharedPref.getString(MEAL_LOG_KEY, "[]")
        val logHistory = try { JSONArray(existingJsonString) } catch (e: JSONException) { JSONArray() }

        val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val logEntry = JSONObject().apply {
            put("timestamp", currentTime)
            put("total_calories", totalCalories)
            put("total_protein", totalProtein)
            put("total_carbs", totalCarbs)
            put("total_fat", totalFat)
            put("meal_title", mealsArray.optJSONObject(0)?.optString("item", "Logged Meal"))
            put("meals_detail", mealsArray)
        }

        // Prepend new log
        val newLogHistory = JSONArray().apply {
            put(logEntry)
            for (i in 0 until logHistory.length()) put(logHistory.get(i))
        }

        sharedPref.edit().putString(MEAL_LOG_KEY, newLogHistory.toString()).apply()
        Log.d(TAG, "Meal logged successfully: $currentTime")
    }

    private fun addDetailedFoodItemView(layout: LinearLayout, name: String, quantity: String, calories: Int, protein: Int, fat: Int, carbs: Int) {
        val cardView = MaterialCardView(this).apply {
            radius = 48f
            cardElevation = 8f
            setContentPadding(48, 48, 48, 48)
            setCardBackgroundColor(ContextCompat.getColor(this@ResultActivity, R.color.white))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 48
            }
        }

        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val titleView = TextView(this).apply {
            text = name
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.black))
        }
        container.addView(titleView)

        val quantityView = TextView(this).apply {
            text = "Serving: $quantity"
            textSize = 16f
            setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.green_700))
            setPadding(0, 0, 0, 24)
        }
        container.addView(quantityView)

        // Macros
        container.addView(createMacroRow("Calories", "$calories kcal", ContextCompat.getColor(this, R.color.orange_dark), true))
        container.addView(createMacroRow("Protein", "${protein}g", ContextCompat.getColor(this, R.color.app_green)))
        container.addView(createMacroRow("Carbs", "${carbs}g", ContextCompat.getColor(this, R.color.header_blue)))
        container.addView(createMacroRow("Fat", "${fat}g", ContextCompat.getColor(this, R.color.orange_main)))

        cardView.addView(container)
        layout.addView(cardView)
    }

    private fun createMacroRow(label: String, value: String, valueColor: Int, isBold: Boolean = false): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 8)
            val labelView = TextView(this@ResultActivity).apply {
                text = label
                textSize = 16f
                setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.black))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            addView(labelView)
            val valueView = TextView(this@ResultActivity).apply {
                text = value
                textSize = 18f
                typeface = if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(valueColor)
            }
            addView(valueView)
        }
    }

    private fun addTotalCaloriesView(layout: LinearLayout, totalCalories: Int) {
        val totalView = TextView(this).apply {
            text = "Total: $totalCalories Cal"
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.white))
            setBackgroundColor(ContextCompat.getColor(this@ResultActivity, R.color.green_700))
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 32
            }
        }
        layout.addView(totalView)
    }

    private fun showError(layout: LinearLayout, message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        val errorView = TextView(this).apply {
            text = message
            textSize = 18f
            setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.error_red))
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        layout.addView(errorView)
    }
}