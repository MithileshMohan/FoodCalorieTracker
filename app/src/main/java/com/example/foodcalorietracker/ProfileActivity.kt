package com.example.foodcalorietracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.foodcalorietracker.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    // Define the SharedPreferences file name
    private val USER_PREFS_FILE = "USER_PROFILE_PREFS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. Back button listener (Exit activity)
        binding.backButton.setOnClickListener {
            finish()
        }

        // 2. Update Goals button listener
        binding.buttonUpdateGoals.setOnClickListener {
            updateGoals()
        }

        // 3. Load all patient and goal data
        loadProfileData()
    }

    /**
     * Gathers data from the goal input fields and saves them (placeholder for now).
     */
    private fun updateGoals() {
        // Use toIntOrNull() for safe conversion
        val calorieGoal = binding.editCalorieGoal.text.toString().toIntOrNull()
        val proteinGoal = binding.editProteinGoal.text.toString().toIntOrNull()
        val carbGoal = binding.editCarbGoal.text.toString().toIntOrNull()
        val fatGoal = binding.editFatGoal.text.toString().toIntOrNull()

        if (calorieGoal != null && proteinGoal != null && carbGoal != null && fatGoal != null) {
            // TODO: In a real app, save these goals to SharedPreferences or a database here
            Log.d("ProfileActivity", "Goals updated: Calorie=$calorieGoal, Protein=$proteinGoal, Carb=$carbGoal, Fat=$fatGoal")
            Toast.makeText(this, "Goals updated successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Please enter valid numbers for all goals.", Toast.LENGTH_LONG).show()
        }
    }


    /**
     * Loads patient details from SharedPreferences and mock data for stats/goals.
     */
    private fun loadProfileData() {
        val sharedPref: SharedPreferences = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)

        // =========================================================
        // 1. Load PATIENT DETAILS from SharedPreferences
        // =========================================================
        val name = sharedPref.getString("USER_NAME", "Guest User")
        val gender = sharedPref.getString("USER_GENDER", "N/A")
        val dob = sharedPref.getString("USER_DOB", "N/A")
        val contactInfo = sharedPref.getString("USER_CONTACT", "N/A")


        // Update Header Views (using new IDs from the modified XML)
        binding.tvHeaderName.text = name // The patient's name
        binding.tvHeaderDetail.text = gender // The patient's gender in the sub-header


        // Update Personal Details Card Views
        binding.tvDobValue.text = dob
        binding.tvGenderValue.text = gender
        binding.tvContactValue.text = contactInfo


        // =========================================================
        // 2. Load and Display MOCK STATS (Keep this logic for now)
        // =========================================================
        val totalMeals = 45
        val daysTracked = 15
        val avgCalories = 1850
        val currentStreak = 7
        val calorieGoalStat = 2000 // Placeholder for goal display


        // Set mock values for stats
        binding.textTotalMealsValue.text = totalMeals.toString()
        binding.textDaysTrackedValue.text = "$daysTracked Days"
        binding.textAvgCaloriesValue.text = "$avgCalories Cal"
        binding.textCurrentStreakValue.text = "$currentStreak Days"
        binding.textCalorieGoalValue.text = "$calorieGoalStat Cal"


        // =========================================================
        // 3. Load and Display MOCK GOAL INPUTS (Keep this logic for now)
        // =========================================================
        val proteinGoal = 150
        val carbGoal = 200
        val fatGoal = 70

        // Set mock values for goal inputs
        // Note: We use the placeholder value for display unless a saved goal exists
        binding.editCalorieGoal.setText(calorieGoalStat.toString())
        binding.editProteinGoal.setText(proteinGoal.toString())
        binding.editCarbGoal.setText(carbGoal.toString())
        binding.editFatGoal.setText(fatGoal.toString())
    }
}