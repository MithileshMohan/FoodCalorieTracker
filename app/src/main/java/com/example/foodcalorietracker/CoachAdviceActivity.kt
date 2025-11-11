package com.example.foodcalorietracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope // NEW: for coroutines
import kotlinx.coroutines.Dispatchers // NEW
import kotlinx.coroutines.launch // NEW
import kotlinx.coroutines.withContext // NEW
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit // NEW: for OkHttpClient timeout

class CoachAdviceActivity : AppCompatActivity() {

    private lateinit var progressBar: ProgressBar
    private lateinit var statusTextView: TextView
    private lateinit var contentTextView: TextView

    // API Setup (Copied from MainActivity, ensure your key placeholder is updated)
    private val API_KEY = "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"
    private val OK_HTTP_CLIENT = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS) // Set increased timeout for network call
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val TAG = "CoachAdviceActivity"
    private val OPENAI_API_URL = "https://api.openai.com/v1/chat/completions"

    // SharedPreferences Constants
    private val USER_PREFS_FILE = "USER_PROFILE_PREFS"
    private val MEAL_LOG_PREFS = "MEAL_LOGS_FILE"
    private val MEAL_LOG_KEY = "MEAL_HISTORY_JSON"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coach_advice)

        progressBar = findViewById(R.id.advice_progressBar)
        statusTextView = findViewById(R.id.advice_loading_status)
        contentTextView = findViewById(R.id.advice_content)

        // Hide content and show loading state initially
        contentTextView.visibility = View.GONE

        // Kick off the analysis process
        lifecycleScope.launch {
            generateAdvice()
        }
    }

    /**
     * Main function to gather all user data and generate the personalized prompt.
     */
    private suspend fun generateAdvice() {
        showLoading(true, "Gathering user data and meal history...")

        val sharedPrefProfile = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)
        val sharedPrefMeals = getSharedPreferences(MEAL_LOG_PREFS, Context.MODE_PRIVATE)

        // 1. Gather User Profile and Goals
        val profileData = mapOf(
            "Name" to sharedPrefProfile.getString("USER_NAME", "User"),
            "Gender" to sharedPrefProfile.getString("USER_GENDER", "N/A"),
            "DOB" to sharedPrefProfile.getString("USER_DOB", "N/A"),
            "CalorieGoal" to sharedPrefProfile.getInt("calorie_goal", 2000),
            "ProteinGoal" to sharedPrefProfile.getInt("protein_goal", 150),
            "CarbGoal" to sharedPrefProfile.getInt("carb_goal", 200),
            "FatGoal" to sharedPrefProfile.getInt("fat_goal", 70)
        )

        // 2. Gather Meal History (JSON String)
        val mealHistoryJsonString = sharedPrefMeals.getString(MEAL_LOG_KEY, "[]")

        // 3. Construct the comprehensive prompt message
        val prompt = buildString {
            append("Analyze the following user data and provide 3-5 concise, actionable nutrition tips. Base your analysis on their adherence to goals over the last recorded meals. Use bullet points and a friendly, encouraging tone.\n\n")
            append("--- User Profile ---\n")
            profileData.forEach { (key, value) ->
                append("$key: $value\n")
            }
            append("\n--- Meal History (Most Recent First) ---\n")

            // Limit history to the top 20 entries for token efficiency
            try {
                val fullArray = JSONArray(mealHistoryJsonString)
                val displayArray = JSONArray()
                val limit = minOf(fullArray.length(), 20)

                for (i in 0 until limit) {
                    displayArray.put(fullArray.getJSONObject(i))
                }
                append(displayArray.toString(2)) // Use indentation for readability by the LLM
            } catch (e: JSONException) {
                append("Error loading history: ${e.message}")
            }
        }

        // 4. Send to LLM
        showLoading(true, "Sending data to coach...")
        callOpenAI(prompt)
    }

    /**
     * Handles the network communication with the OpenAI API.
     */
    private suspend fun callOpenAI(userPrompt: String) {
        val payload = JSONObject().apply {
            put("model", "gpt-4o") // Use GPT-4o for high-quality analysis
            put("max_tokens", 1024)

            val messagesArray = JSONArray().apply {
                // System Prompt: Defines the LLM's role
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are a professional, motivational nutrition coach named 'Coach AI'. Provide personalized analysis and actionable advice (3-5 bullet points) based on the provided user profile and meal history data.")
                })
                // User Prompt: Contains all the data context
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userPrompt)
                })
            }
            put("messages", messagesArray)
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(OPENAI_API_URL)
            .header("Authorization", "Bearer $API_KEY")
            .post(requestBody)
            .build()

        withContext(Dispatchers.IO) {
            try {
                OK_HTTP_CLIENT.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string()

                    if (!response.isSuccessful || responseBody.isNullOrEmpty()) {
                        val message = "API Error: ${response.code} - ${response.message}"
                        showResult(false, message)
                        Log.e(TAG, message)
                        return@withContext
                    }

                    // Parse and extract the text content
                    try {
                        val jsonResponse = JSONObject(responseBody)
                        val advice = jsonResponse
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")

                        showResult(true, advice)

                    } catch (e: JSONException) {
                        showResult(false, "Error parsing coach response. Try again.")
                        Log.e(TAG, "JSON Parsing Error: ${e.message}", e)
                    }
                }
            } catch (e: IOException) {
                showResult(false, "Network connection error. Check internet.")
                Log.e(TAG, "Network Error: ${e.message}", e)
            }
        }
    }

    /**
     * Helper function to manage loading state UI on the Main thread.
     */
    private fun showLoading(isLoading: Boolean, status: String = "") {
        runOnUiThread {
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            statusTextView.text = status
            statusTextView.visibility = View.VISIBLE

            if (!isLoading) {
                statusTextView.visibility = View.GONE
            }
        }
    }

    /**
     * Helper function to display the final analysis result or an error.
     */
    private fun showResult(success: Boolean, message: String) {
        runOnUiThread {
            showLoading(false)
            if (success) {
                contentTextView.text = message
                contentTextView.visibility = View.VISIBLE
            } else {
                contentTextView.text = "Analysis Failed: $message"
                contentTextView.visibility = View.VISIBLE
            }
        }
    }
}