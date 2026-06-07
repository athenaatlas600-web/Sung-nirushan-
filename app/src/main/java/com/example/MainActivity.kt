package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.data.AppDatabase
import com.example.data.ChatMessageRepository
import com.example.ui.MasterAIDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MasterAIViewModel
import com.example.viewmodel.MasterAIViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var recognizerIntent: Intent
    private var isSpeechAvailable = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission.value = isGranted
        if (isGranted) {
            initSpeechRecognizer()
        } else {
            Toast.makeText(this, "Speech recognition requires microphone permissions, Master.", Toast.LENGTH_LONG).show()
        }
    }

    private val hasAudioPermission = mutableStateOf(false)

    private val db by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ChatMessageRepository(db.chatMessageDao()) }
    
    private val viewModel: MasterAIViewModel by viewModels {
        MasterAIViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Text-To-Speech engine segments
        viewModel.initTts(this)

        // Check if the permission for RECORD_AUDIO is granted
        hasAudioPermission.value = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasAudioPermission.value) {
            initSpeechRecognizer()
        }

        setContent {
            val isDarkThemeState by viewModel.isDarkMode.collectAsState()
            MyApplicationTheme(darkTheme = isDarkThemeState) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MasterAIDashboard(
                        viewModel = viewModel,
                        hasRecordPermission = hasAudioPermission.value,
                        onRequestPermission = {
                            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onStartSpeechRecognizer = {
                            startSpeechInput()
                        },
                        onStopSpeechRecognizer = {
                            stopSpeechInput()
                        }
                    )
                }
            }
        }
    }

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            isSpeechAvailable = false
            return
        }
        isSpeechAvailable = true
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.updateListeningState(true)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                viewModel.updateListeningState(false)
            }

            override fun onError(error: Int) {
                viewModel.updateListeningState(false)
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client connection error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No matches sound matching. Speak clearly"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer channel busy"
                    SpeechRecognizer.ERROR_SERVER -> "System engine error state"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Voice timeout"
                    else -> "Offline sound engine warning"
                }
                
                if (error != SpeechRecognizer.ERROR_NO_MATCH) {
                    Toast.makeText(
                        this@MainActivity, 
                        "$errorMessage, Master. Please type below.", 
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResults(results: Bundle?) {
                viewModel.updateListeningState(false)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val speechText = matches[0]
                    viewModel.processVoiceInput(speechText, this@MainActivity)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startSpeechInput() {
        if (!isSpeechAvailable) {
            Toast.makeText(this, "Voice diagnostics unavailable on this profile, Master. Please type below.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            speechRecognizer.startListening(recognizerIntent)
        } catch (e: Exception) {
            viewModel.updateListeningState(false)
            Toast.makeText(this, "Failed to initialize recordings, Master.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopSpeechInput() {
        if (isSpeechAvailable) {
            speechRecognizer.stopListening()
            viewModel.updateListeningState(false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::speechRecognizer.isInitialized) {
            speechRecognizer.destroy()
        }
    }
}
