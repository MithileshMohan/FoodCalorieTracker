package com.example.foodcalorietracker

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
// ⭐ CORRECT BINDING CLASS NAME BASED ON activity_login.xml ⭐
import com.example.foodcalorietracker.databinding.ActivityLoginBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject

class LoginScreenActivity : AppCompatActivity() {

    // ⭐ Updated to the correct binding class name ⭐
    private lateinit var binding: ActivityLoginBinding
    private val httpClient = OkHttpClient()
    private val LOGIN_BASE_API_URL = "https://aetab8pjmb.us-east-1.awsapprunner.com/table/patients_registration"
    private val USER_PREFS_FILE = "USER_PROFILE_PREFS"

    // --- Helper function for saving patient details ---
    /**
     * Saves specific patient details from the login JSON response to SharedPreferences.
     */
    private fun savePatientDetails(loginJson: JSONObject) {
        val sharedPref: SharedPreferences = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)

        with(sharedPref.edit()) {
            putInt("PATIENT_ID", loginJson.optInt("patient_id", -1))
            putString("USER_NAME", loginJson.optString("name", "N/A"))
            putString("USER_DOB", loginJson.optString("dob", "N/A"))
            putString("USER_GENDER", loginJson.optString("gender", "N/A"))
            putString("USER_CONTACT", loginJson.optString("contact_info", "N/A"))
            putString("USER_PHONE", loginJson.optString("phone_number", "N/A"))
            apply()
        }
    }
    // ---------------------------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. Initialize View Binding with the correct class name
        binding = ActivityLoginBinding.inflate(layoutInflater)
        // Use binding.root instead of R.layout.activity_login
        setContentView(binding.root)

        // Set up the login button click listener using binding
        binding.buttonLogin.setOnClickListener {
            handleLogin()
        }

        // Hide status text initially
        binding.textStatus.visibility = View.INVISIBLE

        // Setup listener for Register button (even if placeholder)
        binding.textRegisterNow.setOnClickListener {
            // Example: Toast.makeText(this, "Registration coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Handles the login button click, collects credentials, and initiates the API call.
     */
    private fun handleLogin() {
        // Access UI elements using binding
        val username = binding.editUsername.text.toString().trim() // Patient ID
        val password = binding.editPassword.text.toString().trim() // Patient Name

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please enter both ID and Name.")
            return
        }

        // Show loading state
        showStatus("Logging in...")
        binding.buttonLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                loginUser(username, password)
            } catch (e: Exception) {
                // Handle network/unknown exceptions (e.g., DNS failure)
                Log.e("LoginApp", "Network or General Error: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    binding.buttonLogin.isEnabled = true
                }
                showStatus("Login Failed: Cannot connect to server or unknown error.")
            }
        }
    }

    /**
     * Performs the actual login API call on the IO thread using the GET-by-ID method.
     */
    private suspend fun loginUser(patientId: String, patientName: String) {
        val fullUrl = "$LOGIN_BASE_API_URL/$patientId"
        Log.d("LoginApp", "Attempting login with GET URL: $fullUrl")

        val request = Request.Builder()
            .url(fullUrl)
            .get()
            .build()

        withContext(Dispatchers.IO) {
            try {
                httpClient.newCall(request).execute().use { response ->

                    withContext(Dispatchers.Main) {
                        // Re-enable button on response regardless of success/failure
                        binding.buttonLogin.isEnabled = true
                    }

                    if (!response.isSuccessful) {
                        val statusCode = response.code
                        val message = if (statusCode == 404) "Patient ID not found." else "Server Error ($statusCode): ${response.message}"
                        showStatus(message)
                        return@withContext
                    }

                    val responseBody = response.body?.string()

                    if (responseBody.isNullOrBlank()) {
                        showStatus("Login Failed: Empty response from server.")
                        return@withContext
                    }

                    // *** Authentication Logic ***
                    try {
                        val patientJson = JSONObject(responseBody)
                        val nameFromApi = patientJson.optString("name")
                        val patientIdFromApi = patientJson.optString("patient_id").toString() // Ensure types match

                        // Check if the name (password) matches and the ID is correct
                        if (nameFromApi.equals(patientName, ignoreCase = false) && patientIdFromApi == patientId) {

                            // 1. Save the full patient record to SharedPreferences
                            savePatientDetails(patientJson)

                            // 2. Extract first name for welcome message
                            val parts = nameFromApi.split(" ")
                            val firstName = parts.firstOrNull() ?: nameFromApi

                            // 3. Navigate
                            navigateToWelcomeScreen(firstName)
                        } else {
                            // Failure: ID found, but name (password) did not match.
                            showStatus("Login Failed: Invalid ID or Password.")
                        }

                    } catch (e: JSONException) {
                        Log.e("LoginApp", "JSON Parsing Error: ${e.message}", e)
                        showStatus("Login Failed: Server returned unexpected data structure.")
                    }
                    // *** END Authentication Logic ***
                }
            } catch (e: Exception) {
                // Re-throw to be caught by the outer catch block in handleLogin
                throw e
            }
        }
    }

    /**
     * Helper to show status text on the main thread.
     */
    private fun showStatus(message: String) {
        // Run on the main thread since this is a UI update
        lifecycleScope.launch(Dispatchers.Main) {
            binding.textStatus.text = message
            binding.textStatus.visibility = View.VISIBLE
        }
    }

    /**
     * Navigates to the WelcomeActivity and clears the back stack.
     */
    private fun navigateToWelcomeScreen(firstName: String) {
        val intent = Intent(this, WelcomeActivity::class.java).apply {
            putExtra(WelcomeActivity.EXTRA_FIRST_NAME, firstName)
        }
        startActivity(intent)
        finish() // Prevents returning to the login screen using the back button
    }
}