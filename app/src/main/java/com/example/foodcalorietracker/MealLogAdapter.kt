package com.example.foodcalorietracker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

// Change mealList to be a var
class MealLogAdapter(private var mealList: List<MealLog>) :
    RecyclerView.Adapter<MealLogAdapter.MealLogViewHolder>() {

    class MealLogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val mealName: TextView = itemView.findViewById(R.id.text_meal_name)
        val mealCalories: TextView = itemView.findViewById(R.id.text_meal_calories)
        val mealTime: TextView = itemView.findViewById(R.id.text_meal_time)
        // NEW: Find new macro TextViews
        val mealProtein: TextView = itemView.findViewById(R.id.text_meal_protein)
        val mealCarbs: TextView = itemView.findViewById(R.id.text_meal_carbs)
        val mealFat: TextView = itemView.findViewById(R.id.text_meal_fat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MealLogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_meal_log, parent, false)
        return MealLogViewHolder(view)
    }

    override fun onBindViewHolder(holder: MealLogViewHolder, position: Int) {
        val meal = mealList[position]

        // 1. Set Meal Name and Calories
        holder.mealName.text = meal.title
        holder.mealCalories.text = "${meal.totalCalories} Cal"

        // 2. NEW: Set detailed macro text
        holder.mealProtein.text = "${meal.totalProtein}g P"
        holder.mealCarbs.text = "${meal.totalCarbs}g C"
        holder.mealFat.text = "${meal.totalFat}g F"

        // 3. Format and Set Time/Date
        try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM dd | h:mm a", Locale.getDefault())
            val date = inputFormat.parse(meal.timestamp)
            holder.mealTime.text = if (date != null) outputFormat.format(date) else meal.timestamp
        } catch (e: Exception) {
            holder.mealTime.text = meal.timestamp // Fallback to raw timestamp on error
        }
    }

    override fun getItemCount() = mealList.size

    // NEW: Function to update the list based on filtering
    fun updateList(newList: List<MealLog>) {
        mealList = newList
        notifyDataSetChanged()
    }
}