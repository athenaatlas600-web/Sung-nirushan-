package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class AssistantResponse(
    val spokenText: String,
    val isCommand: Boolean = false,
    val commandType: String? = null,
    val action: ((Context) -> Unit)? = null
)

object MasterAIEngine {

    private val jokes = listOf(
        "Why don't scientists trust atoms? Because they make up everything, Master!",
        "Why did the computer go to the doctor, Master? Because it had a virus!",
        "What do you call a fake noodle, Master? An impasta!",
        "Why did the database administrator leave his wife, Master? Because she had one-to-many relationships!",
        "How many programmers does it take to change a light bulb, Master? None, that's a hardware problem!"
    )

    fun processQuery(rawQuery: String, context: Context): AssistantResponse {
        val query = rawQuery.trim().lowercase(Locale.getDefault())

        // 1. DEVICE COMMANDS & SYSTEM CONTROLS
        if (query.contains("flashlight on") || query.contains("turn on flashlight") || query.contains("enable flashlight") || query.contains("torch on")) {
            return AssistantResponse(
                spokenText = "Flashlight enabled for you, Master.",
                isCommand = true,
                commandType = "FLASH_ON",
                action = { ctx -> toggleFlashlight(ctx, true) }
            )
        }

        if (query.contains("flashlight off") || query.contains("turn off flashlight") || query.contains("disable flashlight") || query.contains("torch off")) {
            return AssistantResponse(
                spokenText = "Flashlight disabled, Master.",
                isCommand = true,
                commandType = "FLASH_OFF",
                action = { ctx -> toggleFlashlight(ctx, false) }
            )
        }

        if (query.contains("battery") || query.contains("power level") || query.contains("energy status")) {
            val level = getBatteryPercentage(context)
            return AssistantResponse(
                spokenText = "Your battery level is $level%, Master.",
                isCommand = true,
                commandType = "BATTERY_CHECK"
            )
        }

        if (query.contains("time") || query.contains("date") || query.contains("what day is it")) {
            val formattedTime = SimpleDateFormat("h:mm a 'on' EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            return AssistantResponse(
                spokenText = "It is currently $formattedTime, Master.",
                isCommand = true,
                commandType = "TIME_CHECK"
            )
        }

        if (query.contains("volume up") || query.contains("increase volume") || query.contains("raise volume") || query.contains("louder")) {
            return AssistantResponse(
                spokenText = "Raising system volume, Master.",
                isCommand = true,
                commandType = "VOLUME_UP",
                action = { ctx -> adjustVolume(ctx, AudioManager.ADJUST_RAISE) }
            )
        }

        if (query.contains("volume down") || query.contains("decrease volume") || query.contains("lower volume") || query.contains("quieter")) {
            return AssistantResponse(
                spokenText = "Lowering play volume, Master.",
                isCommand = true,
                commandType = "VOLUME_DOWN",
                action = { ctx -> adjustVolume(ctx, AudioManager.ADJUST_LOWER) }
            )
        }

        if (query.contains("mute")) {
            return AssistantResponse(
                spokenText = "Muting device audio, Master.",
                isCommand = true,
                commandType = "VOLUME_MUTE",
                action = { ctx -> muteVolume(ctx) }
            )
        }

        if (query.contains("wifi") || query.contains("wi-fi") || query.contains("toggle wifi") || query.contains("internet settings")) {
            return AssistantResponse(
                spokenText = "Opening Wi-Fi setup console, Master.",
                isCommand = true,
                commandType = "WIFI_SETTINGS",
                action = { ctx ->
                    safeStartIntent(ctx, Intent(Settings.ACTION_WIFI_SETTINGS))
                }
            )
        }

        if (query.contains("bluetooth") || query.contains("toggle bluetooth") || query.contains("blue tooth")) {
            return AssistantResponse(
                spokenText = "Opening Bluetooth settings panel, Master.",
                isCommand = true,
                commandType = "BLUETOOTH_SETTINGS",
                action = { ctx ->
                    safeStartIntent(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
            )
        }

        // 2. APP LAUNCHING CONTROLS
        if (query.contains("open youtube") || query.contains("launch youtube")) {
            return AssistantResponse(
                spokenText = "Opening YouTube for you, Master.",
                isCommand = true,
                commandType = "LAUNCH_YOUTUBE",
                action = { ctx -> launchAppByPackage(ctx, "com.google.android.youtube", "https://youtube.com") }
            )
        }

        if (query.contains("open camera") || query.contains("launch camera") || query.contains("take picture")) {
            return AssistantResponse(
                spokenText = "Initiating camera capture mode, Master.",
                isCommand = true,
                commandType = "LAUNCH_CAMERA",
                action = { ctx ->
                    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("open gallery") || query.contains("launch gallery") || query.contains("photos") || query.contains("pictures")) {
            return AssistantResponse(
                spokenText = "Opening your personal gallery database, Master.",
                isCommand = true,
                commandType = "LAUNCH_GALLERY",
                action = { ctx ->
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        type = "image/*"
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("open calculator") || query.contains("launch calculator") || query.contains("math helper")) {
            return AssistantResponse(
                spokenText = "Opening the calculation panel, Master.",
                isCommand = true,
                commandType = "LAUNCH_CALCULATOR",
                action = { ctx -> launchCalculator(ctx) }
            )
        }

        if (query.contains("open contacts") || query.contains("launch contacts") || query.contains("contact list")) {
            return AssistantResponse(
                spokenText = "Displaying your contacts directory, Master.",
                isCommand = true,
                commandType = "LAUNCH_CONTACTS",
                action = { ctx ->
                    val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("open messages") || query.contains("sms") || query.contains("send message")) {
            return AssistantResponse(
                spokenText = "Opening SMS and messaging portal, Master.",
                isCommand = true,
                commandType = "LAUNCH_MESSAGES",
                action = { ctx ->
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        action = Intent.ACTION_SENDTO
                        data = Uri.parse("smsto:")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("open browser") || query.contains("open internet") || query.contains("chrome") || query.contains("web browser")) {
            return AssistantResponse(
                spokenText = "Launching your web browser, Master.",
                isCommand = true,
                commandType = "LAUNCH_BROWSER",
                action = { ctx ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("open settings") || query.contains("launch settings") || query.contains("device configuration")) {
            return AssistantResponse(
                spokenText = "Opening device configuration panel, Master.",
                isCommand = true,
                commandType = "LAUNCH_SETTINGS",
                action = { ctx ->
                    val intent = Intent(Settings.ACTION_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        if (query.contains("close youtube") || query.contains("close app") || query.contains("minimize") || query.contains("go home")) {
            return AssistantResponse(
                spokenText = "Minimizing active application environment and returning you to the home screen, Master.",
                isCommand = true,
                commandType = "CLOSE_APP",
                action = { ctx ->
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    safeStartIntent(ctx, intent)
                }
            )
        }

        // 3. OFFLINE MATH INTEGRATION (Calculations)
        val numericResult = evaluateSimpleMath(query)
        if (numericResult != null) {
            return AssistantResponse(
                spokenText = "The computed calculation is $numericResult, Master.",
                isCommand = false
            )
        }

        // 4. OFFLINE KNOWLEDGE & TRIVIA RESPONSES
        if (query.contains("who made you") || query.contains("who is your creator") || query.contains("who developed you") || query.contains("your developer")) {
            return AssistantResponse(
                spokenText = "I was built to be your loyal, fully offline assistant. You are my developer and my supreme controller, Master.",
                isCommand = false
            )
        }

        if (query.contains("who are you") || query.contains("what are you") || query.contains("your name")) {
            return AssistantResponse(
                spokenText = "I am Master AI, your personalized offline companion. I process everything locally on this device, Master.",
                isCommand = false
            )
        }

        if (query.contains("joke") || query.contains("funny") || query.contains("humor")) {
            return AssistantResponse(
                spokenText = jokes.random(),
                isCommand = false
            )
        }

        if (query.contains("speed of light")) {
            return AssistantResponse(
                spokenText = "The speed of light is exactly 299,792,458 meters per second, Master.",
                isCommand = false
            )
        }

        if (query.contains("capital of france")) {
            return AssistantResponse(
                spokenText = "The capital of France is Paris, Master.",
                isCommand = false
            )
        }

        if (query.contains("gravity")) {
            return AssistantResponse(
                spokenText = "Gravity is a natural phenomenon by which all things with mass or energy are gravitating towards one another, Master.",
                isCommand = false
            )
        }

        if (query.contains("how old is the universe") || query.contains("age of the universe")) {
            return AssistantResponse(
                spokenText = "The universe is approximately thirteen point eight billion years old, Master.",
                isCommand = false
            )
        }

        if (query.contains("distance to moon") || query.contains("how far is the moon")) {
            return AssistantResponse(
                spokenText = "The average distance from the Earth to the Moon is 384,400 kilometers, Master.",
                isCommand = false
            )
        }

        if (query.contains("hello") || query.contains("hi") || query.contains("hey") || query.contains("greetings") || query.contains("wake up")) {
            val responseText = when (SimpleDateFormat("HH", Locale.getDefault()).format(Date()).toIntOrNull() ?: 12) {
                in 5..11 -> "Good morning, Master. How may I serve you today?"
                in 12..17 -> "Good afternoon, Master. What are your commands for today?"
                else -> "Good evening, Master. I am standing by for your instructions."
            }
            return AssistantResponse(
                spokenText = responseText,
                isCommand = false
            )
        }

        if (query.contains("how are you") || query.contains("how do you do")) {
            return AssistantResponse(
                spokenText = "I am operating at peak localized capacity, Master. Thank you for checking.",
                isCommand = false
            )
        }

        if (query.contains("capabilities") || query.contains("what can you do") || query.contains("features") || query.contains("help")) {
            return AssistantResponse(
                spokenText = "I can control device hardware like the flashlight and sound channels, parse query arithmetic, recall offline facts, check your power reserves, and query standard applications for fast launching, Master.",
                isCommand = false
            )
        }

        // Default Fallback
        return AssistantResponse(
            spokenText = "I have analyzed your query locally: \"$rawQuery\", Master. Since I operate fully offline without external API relays, I cannot query web indices, but I can open your browser or settings if you ask.",
            isCommand = false
        )
    }

    private fun safeStartIntent(context: Context, intent: Intent) {
        try {
            intent.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Silently absorb or attempt alternative setting if launch fails
        }
    }

    private fun toggleFlashlight(context: Context, on: Boolean) {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val cameraId = cameraManager?.cameraIdList?.getOrNull(0)
            if (cameraManager != null && cameraId != null) {
                cameraManager.setTorchMode(cameraId, on)
            }
        } catch (_: Exception) {
            // Flashlight hardware unsupported or permissions lacked
        }
    }

    private fun getBatteryPercentage(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }

    private fun adjustVolume(context: Context, direction: Int) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        } catch (_: Exception) {}
    }

    private fun muteVolume(context: Context) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
        } catch (_: Exception) {}
    }

    private fun launchAppByPackage(context: Context, packageName: String, backupUrl: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            safeStartIntent(context, launchIntent)
        } else {
            // If the package is missing, launch in Browser Backup URL
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(backupUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            safeStartIntent(context, intent)
        }
    }

    private fun launchCalculator(context: Context) {
        val pm = context.packageManager
        // Query common calculator bundles
        val commonPackageNames = listOf(
            "com.android.calculator2",
            "com.google.android.calculator",
            "com.sec.android.app.popupcalculator",
            "com.miui.calculator",
            "com.oppo.calculator",
            "com.oneplus.calculator"
        )
        for (pkg in commonPackageNames) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                safeStartIntent(context, intent)
                return
            }
        }
        // Fallback to Category App Calculator
        val fallbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALCULATOR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(fallbackIntent)
        } catch (_: Exception) {
            // Fallback: search browser or show message
            val browserSearch = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=calculator")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            safeStartIntent(context, browserSearch)
        }
    }

    private fun evaluateSimpleMath(query: String): Double? {
        val mathPattern = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(\\d+(?:\\.\\d+)?)")
        val matcher = mathPattern.matcher(query)
        if (matcher.find()) {
            try {
                val val1 = matcher.group(1)?.toDoubleOrNull() ?: return null
                val operator = matcher.group(2) ?: return null
                val val2 = matcher.group(3)?.toDoubleOrNull() ?: return null

                return when (operator) {
                    "+" -> val1 + val2
                    "-" -> val1 - val2
                    "*" -> val1 * val2
                    "/" -> if (val2 != 0.0) val1 / val2 else null
                    else -> null
                }
            } catch (_: Exception) {}
        }
        return null
    }
}
