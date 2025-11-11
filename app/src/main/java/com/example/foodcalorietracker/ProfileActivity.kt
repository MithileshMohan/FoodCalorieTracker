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

    // NEW: Keys for goal storage
    private val KEY_CALORIE_GOAL = "calorie_goal"
    private val KEY_PROTEIN_GOAL = "protein_goal"
    private val KEY_CARB_GOAL = "carb_goal"
    private val KEY_FAT_GOAL = "fat_goal"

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
     * Gathers data from the goal input fields and saves them persistently to SharedPreferences.
     */
    private fun updateGoals() {
        // Use toIntOrNull() for safe conversion
        val calorieGoal = binding.editCalorieGoal.text.toString().toIntOrNull()
        val proteinGoal = binding.editProteinGoal.text.toString().toIntOrNull()
        val carbGoal = binding.editCarbGoal.text.toString().toIntOrNull()
        val fatGoal = binding.editFatGoal.text.toString().toIntOrNull()

        if (calorieGoal != null && proteinGoal != null && carbGoal != null && fatGoal != null) {

            val sharedPref: SharedPreferences = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)

            // CRITICAL: Save all four goals
            with(sharedPref.edit()) {
                putInt(KEY_CALORIE_GOAL, calorieGoal)
                putInt(KEY_PROTEIN_GOAL, proteinGoal)
                putInt(KEY_CARB_GOAL, carbGoal)
                putInt(KEY_FAT_GOAL, fatGoal)
                apply()
            }

            Log.d("ProfileActivity", "Goals updated and saved: Calorie=$calorieGoal, Protein=$proteinGoal, Carb=$carbGoal, Fat=$fatGoal")
            Toast.makeText(this, "Goals updated successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Please enter valid numbers for all goals.", Toast.LENGTH_LONG).show()
        }
    }


    /**
     * Loads patient details and goal data from SharedPreferences.
     */
    private fun loadProfileData() {
        val sharedPref: SharedPreferences = getSharedPreferences(USER_PREFS_FILE, Context.MODE_PRIVATE)

        // =========================================================
        // 1. Load PATIENT DETAILS (Existing logic remains)
        // =========================================================
        val name = sharedPref.getString("USER_NAME", "Guest User")
        val gender = sharedPref.getString("USER_GENDER", "N/A")
        val dob = sharedPref.getString("USER_DOB", "N/A")
        val contactInfo = sharedPref.getString("USER_CONTACT", "N/A")

        // Update Header Views
        binding.tvHeaderName.text = name
        binding.tvHeaderDetail.text = gender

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
        // NEW: Load calorie goal from saved preferences (defaulting to mock/placeholder value)
        val defaultCalGoal = 2000
        val calorieGoalStat = sharedPref.getInt(KEY_CALORIE_GOAL, defaultCalGoal)

        // Set mock values for stats
        binding.textTotalMealsValue.text = totalMeals.toString()
        binding.textDaysTrackedValue.text = "$daysTracked Days"
        binding.textAvgCaloriesValue.text = "$avgCalories Cal"
        binding.textCurrentStreakValue.text = "$currentStreak Days"
        binding.textCalorieGoalValue.text = "$calorieGoalStat Cal"


        // =========================================================
        // 3. Load and Display GOAL INPUTS
        // =========================================================
        // NEW: Load saved macro goals, falling back to mock values if not set
        val proteinGoal = sharedPref.getInt(KEY_PROTEIN_GOAL, 150)
        val carbGoal = sharedPref.getInt(KEY_CARB_GOAL, 200)
        val fatGoal = sharedPref.getInt(KEY_FAT_GOAL, 70)

        // Set values for goal inputs
        binding.editCalorieGoal.setText(calorieGoalStat.toString())
        binding.editProteinGoal.setText(proteinGoal.toString())
        binding.editCarbGoal.setText(carbGoal.toString())
        binding.editFatGoal.setText(fatGoal.toString())
    }
}