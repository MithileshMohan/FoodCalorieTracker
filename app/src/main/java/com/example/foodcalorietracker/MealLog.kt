package com.example.foodcalorietracker

// Data class to represent a single meal log entry read from SharedPreferences JSON
data class MealLog(
    val title: String,
    val totalCalories: Int,
    val timestamp: String, // e.g., "2025-11-09 19:13:29"
    // NEW: Add fields for the detailed macro breakdown
    val totalProtein: Int,
    val totalCarbs: Int,
    val totalFat: Int
)