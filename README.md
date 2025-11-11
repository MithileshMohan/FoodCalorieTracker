# Food Calorie Tracker 

This is a developemnt Android application . It demonstrates a modern, AI-powered approach to nutritional tracking.

The app allows a user to log their food (by taking a picture) and receive a detailed nutritional breakdown. It also provides a dashboard to track daily goals and an AI-powered coach to give personalized advice based on the user's meal history.

## Key Features

* **🤖 AI Food Recognition (GPT-4o):** Use the camera or upload a gallery image (`mainActivity.kt`) to have OpenAI's GPT-4o model analyze the food.
* **📊 Detailed Analysis:** The AI returns a detailed JSON object of food items, quantities, calories, and macronutrients (protein, carbs, fat) which is then displayed (`ResultActivity.kt`).
* **💾 Persistent History:** All analyzed meals are saved to SharedPreferences, creating a persistent log for the user (`HistoryActivity.kt`).
* **🏠 Daily Dashboard:** A home screen (`DashboardActivity.kt`) summarizes the user's total consumption for the day and compares it against their goals.
* **👤 User Profile & Goals:** A dedicated screen (`ProfileActivity.kt`) where the user can set their daily target goals for calories and macros.
* **💡 AI Nutrition Coach:** A special feature (`CoachAdviceActivity.kt`) that gathers the user's profile, goals, and entire meal history, sends it to GPT-4o, and requests personalized, actionable advice.

---

## ⚠️ How to Run This Project

**To run this app, you must provide your own OpenAI API Key.** The key has been intentionally removed from the project to follow security best practices.

1.  **Clone the Repository:**
    ```bash
    git clone [your-repo-url]
    ```
2.  **Open in Android Studio:**
    Open the project in any recent version of Android Studio.

3.  **Create `local.properties` File:**
    In the *root directory* of the project (at the same level as `build.gradle.kts` and `settings.gradle.kts`), create a file named:
    `local.properties`

4.  **Add Your API Key:**
    Inside the `local.properties` file, add the following line, replacing `sk-YOUR_KEY_HERE` with your actual OpenAI API key:

    ```properties
    OPENAI_API_KEY="sk-YOUR_KEY_HERE"
    ```

5.  **Run the App:**
    Sync the Gradle files (it should prompt you or do so automatically). Then, build and run the `app` module on an emulator or a physical device.

### Why is the setup this way?

This project is configured to **securely handle API keys.**
* The `app/build.gradle.kts` file is set up to read the `OPENAI_API_KEY` from `local.properties`.
* The `local.properties` file itself is **not** checked into version control, as specified by the `.gitignore` file.
* The key is then injected into the `BuildConfig` file at compile time, making it accessible in the app (`mainActivity.kt`, `CoachAdviceActivity.kt`) without ever hard-coding it in the repository.

---

## Technology Stack

* **Language:** Kotlin
* **UI:** Android XML & Material Components
* **Networking:** OkHttp
* **Asynchronous Programming:** Kotlin Coroutines & `lifecycleScope`
* **Camera:** AndroidX CameraX
* **AI/LLM:** OpenAI GPT-4o (via REST API)
* **Data Storage:** SharedPreferences (for user profile, goals, and meal history JSON)
