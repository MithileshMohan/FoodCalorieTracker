package com.example.foodcalorietracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.net.Uri // NEW: Import Uri
import androidx.activity.result.contract.ActivityResultContracts // NEW: Import ActivityResultContracts

// CRITICAL FIX: Ensure these activity references are correct for your project
import com.example.foodcalorietracker.DashboardActivity
import com.example.foodcalorietracker.ProfileActivity
import com.example.foodcalorietracker.HistoryActivity
import com.example.foodcalorietracker.ResultActivity

class MainActivity : AppCompatActivity() {

    // UI elements for Camera/Capture (No changes here)
    private lateinit var viewFinder: PreviewView
    private lateinit var captureButton: Button
    private lateinit var imagePreview: ImageView
    private lateinit var resultText: TextView
    private lateinit var progressBar: ProgressBar

    // Properties for bottom navigation buttons (No changes here)
    private lateinit var dashboardButton: Button
    private lateinit var profileButton: Button
    private lateinit var historyButton: Button
    private lateinit var addMealButton: Button // Repurposed as the Upload button

    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null

    // API settings (No changes here, assuming KEY is correct)
    private val API_KEY = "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"
    private val OK_HTTP_CLIENT = OkHttpClient()
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val TAG = "FoodCalorieTracker"
    private val OPENAI_API_URL = "https://api.openai.com/v1/chat/completions"

    // NEW: Activity Result Launcher for gallery access
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            // 1. Prepare UI for analysis (hide camera, show progress)
            runOnUiThread {
                viewFinder.visibility = View.INVISIBLE
                imagePreview.visibility = View.VISIBLE
            }

            // 2. Load the Bitmap from the URI
            val bitmap = uriToBitmap(uri)
            if (bitmap != null) {
                imagePreview.setImageBitmap(bitmap)
                // 3. Start analysis using the existing function
                analyzeImage(bitmap)
            } else {
                Toast.makeText(this, "Failed to load image from gallery.", Toast.LENGTH_SHORT).show()
                runOnUiThread { progressBar.visibility = View.GONE }
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize UI elements (No changes here)
        viewFinder = findViewById(R.id.viewFinder)
        captureButton = findViewById(R.id.captureButton)
        imagePreview = findViewById(R.id.imagePreview)
        resultText = findViewById(R.id.resultText)
        progressBar = findViewById(R.id.progressBar)

        resultText.visibility = View.GONE

        // Initialize all navigation buttons (No changes here)
        dashboardButton = findViewById(R.id.dashboardButton)
        profileButton = findViewById(R.id.profileButton)
        historyButton = findViewById(R.id.historyButton)
        addMealButton = findViewById(R.id.addMealButton)

        // ... (Permissions and Listener setup remains the same) ...
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
        captureButton.setOnClickListener { takePhoto() }

        // FIX 1: Repurpose the addMealButton to launch the gallery
        addMealButton.setOnClickListener {
            launchGallery()
        }

        dashboardButton.setOnClickListener { navigateToActivity(DashboardActivity::class.java) }
        profileButton.setOnClickListener { navigateToActivity(ProfileActivity::class.java) }
        historyButton.setOnClickListener { navigateToActivity(HistoryActivity::class.java) }
    }

    // NEW FUNCTION: Logic to launch the gallery
    private fun launchGallery() {
        // Use the Activity Result Launcher to request an image
        galleryLauncher.launch("image/*")
    }

    // NEW HELPER FUNCTION: Convert a content URI to a Bitmap
    private fun uriToBitmap(imageUri: Uri): Bitmap? {
        return try {
            // Use contentResolver to open the stream
            contentResolver.openInputStream(imageUri)?.use { imageStream ->
                BitmapFactory.decodeStream(imageStream)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading image from URI: ${e.message}", e)
            null
        }
    }

    private fun navigateToActivity(targetActivity: Class<*>) {
        val intent = Intent(this, targetActivity)
        startActivity(intent)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        // ... (implementation is the same) ...
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(viewFinder.surfaceProvider) }
            imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture)

                // CRITICAL FIX: Ensure camera view is visible and image preview is hidden when starting camera
                runOnUiThread {
                    viewFinder.visibility = View.VISIBLE
                    imagePreview.visibility = View.INVISIBLE
                }
            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return
        val photoFile = File(externalMediaDirs.firstOrNull(), "${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        // Hide old results before taking a new photo
        runOnUiThread {
            resultText.visibility = View.GONE
            progressBar.visibility = View.VISIBLE
        }

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed: ${exc.message}", exc)
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        resultText.text = "Photo capture failed."
                        resultText.visibility = View.VISIBLE
                    }
                    Toast.makeText(this@MainActivity, "Photo capture failed.", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    // Display the captured image
                    val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                    runOnUiThread {
                        imagePreview.setImageBitmap(bitmap)
                        imagePreview.visibility = View.VISIBLE
                        viewFinder.visibility = View.INVISIBLE
                    }
                    analyzeImage(bitmap)
                }
            })
    }
    // --- END Camera and Navigation Logic ---


    // ----------------------------------------------------------------------------------
    // --- CRITICAL FIXES FOR OPENAI API ---
    // ----------------------------------------------------------------------------------

    private fun analyzeImage(bitmap: Bitmap) {
        runOnUiThread {
            progressBar.visibility = View.VISIBLE
            resultText.text = "Analyzing image with GPT-4o..."
            resultText.visibility = View.VISIBLE
        }

        val base64Image = bitmapToBase64(bitmap)
        val jsonPayload = buildOpenAIPayload(base64Image)
        val requestBody = jsonPayload.toString().toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(OPENAI_API_URL)
            .header("Authorization", "Bearer $API_KEY")
            .post(requestBody)
            .build()

        // Execute the API call on a background thread
        OK_HTTP_CLIENT.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    resultText.text = "API Call Failed (Network/SSL): ${e.message}"
                    resultText.visibility = View.VISIBLE
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        resultText.visibility = View.GONE
                    }

                    val responseBody = response.body?.string()

                    if (!response.isSuccessful || responseBody.isNullOrEmpty()) {
                        Log.e(TAG, "API Error: ${response.code}. Body: $responseBody")
                        runOnUiThread {
                            resultText.text = "Error: ${response.code}. Check Logcat for details."
                            resultText.visibility = View.VISIBLE
                        }
                        return
                    }

                    try {
                        // 1. Parse the main response object
                        val jsonResponse = JSONObject(responseBody)

                        // 2. Extract the string content from the GPT-4o structure
                        val jsonContentString = jsonResponse
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")

                        Log.d(TAG, "GPT Content Received: $jsonContentString")

                        // 3. CRITICAL: The content should be the raw JSON we requested (e.g., {"meals": [...]})
                        if (jsonContentString.startsWith("{")) {
                            // Launch ResultActivity ONLY on successful JSON response
                            val resultIntent = Intent(this@MainActivity, ResultActivity::class.java).apply {
                                putExtra("API_RESULT", jsonContentString)
                            }
                            startActivity(resultIntent)
                        } else {
                            // The model did not follow the JSON instruction
                            throw IllegalStateException("Model did not return valid JSON. Output: $jsonContentString")
                        }


                    } catch (e: Exception) {
                        Log.e(TAG, "JSON Parsing Error: ${e.message}", e)
                        runOnUiThread {
                            // This is the source of the "no analysis data received" error when parsing fails
                            resultText.text = "Parsing failed. Did the model return valid JSON? Error: ${e.message}"
                            resultText.visibility = View.VISIBLE
                        }
                    }
                }
            }
        })
    }

    private fun buildOpenAIPayload(base64Image: String): JSONObject {
        val payload = JSONObject()

        payload.put("model", "gpt-4o")
        payload.put("max_tokens", 2048)

        // --- CRITICAL FIX: FORCING JSON OUTPUT ---
        payload.put("response_format", JSONObject().apply {
            put("type", "json_object")
        })
        // --- END CRITICAL FIX ---


        val messagesArray = JSONArray()

        // System Prompt (Role Definition)
        val systemMessageContent = "You are a food recognition and calorie estimation assistant. Analyze the provided image of food. Respond **ONLY** with a single JSON object that contains a 'meals' array. Each item in the 'meals' array must have the following keys: 'item' (string), 'quantity' (string, e.g., '1 cup', '3 slices'), 'calories' (integer), 'protein' (integer), 'fat' (integer), and 'carbs' (integer). Finally, include a 'total_calories' integer key at the root of the JSON object. Do not include any text, greetings, or explanations outside of the final JSON object. If you cannot identify the food, return {\"error\": \"Food item not clearly visible or identifiable.\"}"

        // ... (User Message Content Array remains the same) ...
        val userContentArray = JSONArray()

        userContentArray.put(JSONObject().apply {
            put("type", "text")
            put("text", "Analyze this food image and provide the calorie and macro breakdown.")
        })

        userContentArray.put(JSONObject().apply {
            put("type", "image_url")
            put("image_url", JSONObject().apply {
                put("url", "data:image/jpeg;base64,$base64Image")
            })
        })

        // Combine system and user messages into the OpenAI structure
        messagesArray.put(JSONObject().apply {
            put("role", "system")
            put("content", systemMessageContent)
        })

        messagesArray.put(JSONObject().apply {
            put("role", "user")
            put("content", userContentArray)
        })

        payload.put("messages", messagesArray)

        return payload
    }

    // --- Helper Functions (Unchanged) ---
    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (!allPermissionsGranted()) {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS =
            mutableListOf(Manifest.permission.CAMERA).toTypedArray()
    }
}