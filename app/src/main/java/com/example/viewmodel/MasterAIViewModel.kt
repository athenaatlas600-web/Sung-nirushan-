package com.example.viewmodel

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.ChatMessageRepository
import com.example.engine.MasterAIEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class MasterAIViewModel(private val repository: ChatMessageRepository) : ViewModel() {

    // Exposure of Room chat logs reactively
    val messagesState: StateFlow<List<ChatMessage>> = repository.allMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true) // Defaults to glowing dark mode layout
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _avatarState = MutableStateFlow("idle") // "idle", "listening", "speaking"
    val avatarState: StateFlow<String> = _avatarState.asStateFlow()

    private val _wakeDetectLabel = MutableStateFlow("Wake phrase: \"Hello Master AI\"")
    val wakeDetectLabel: StateFlow<String> = _wakeDetectLabel.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false

    fun initTts(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                isTtsInitialized = true
                // Say a warm offline greet on startup if history is empty
                viewModelScope.launch {
                    repository.allMessages.collect { list ->
                        if (list.isEmpty()) {
                            greetMasterOnStartup()
                        }
                    }
                }
            }
        }
    }

    private fun greetMasterOnStartup() {
        viewModelScope.launch {
            val welcomeText = "Welcome back, Master. I am fully loaded and operating entirely offline. How may I assist you?"
            repository.insertMessage(ChatMessage(sender = "ai", text = welcomeText))
            speakLocal(welcomeText)
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun toggleMuteState() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value) {
            tts?.stop()
            _isSpeaking.value = false
            _avatarState.value = "idle"
        }
    }

    fun updateListeningState(listening: Boolean) {
        _isListening.value = listening
        _avatarState.value = if (listening) "listening" else "idle"
        if (listening) {
            _wakeDetectLabel.value = "Listening for speech..."
        } else {
            _wakeDetectLabel.value = "Wake phrase: \"Hello Master AI\""
        }
    }

    fun processVoiceInput(spokenText: String, context: Context) {
        val cleanText = spokenText.trim()
        if (cleanText.isEmpty()) return

        // Insert user transcript to local DB
        viewModelScope.launch {
            repository.insertMessage(ChatMessage(sender = "user", text = cleanText))
            
            // Check for potential wake phrase triggers offline
            val textLower = cleanText.lowercase(Locale.getDefault())
            if (textLower.contains("hello master ai") || textLower.contains("hello master")) {
                val wakeResponse = "I am listening closely, Master. Please issue your instruction."
                repository.insertMessage(ChatMessage(sender = "ai", text = wakeResponse))
                speakLocal(wakeResponse)
                return@launch
            }

            // Execute local decision engine
            val engineResponse = MasterAIEngine.processQuery(cleanText, context)
            
            // Insert AI response
            repository.insertMessage(
                ChatMessage(
                    sender = "ai",
                    text = engineResponse.spokenText,
                    isCommand = engineResponse.isCommand,
                    commandType = engineResponse.commandType
                )
            )

            // Speak response
            speakLocal(engineResponse.spokenText)

            // Fire potential local hardware action callback
            engineResponse.action?.invoke(context)
        }
    }

    fun processTextInput(text: String, context: Context) {
        processVoiceInput(text, context)
    }

    private fun speakLocal(text: String) {
        if (_isMuted.value || !isTtsInitialized) return
        _isSpeaking.value = true
        _avatarState.value = "speaking"

        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "UTTERANCE_ID_MASTER_AI")

        // Periodically monitor when speech finishes (simplified callback or timed reset based on text length)
        viewModelScope.launch {
            val durationMs = (text.length * 75L).coerceIn(1500L, 10000L)
            kotlinx.coroutines.delay(durationMs)
            if (_avatarState.value == "speaking") {
                _avatarState.value = "idle"
                _isSpeaking.value = false
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllMessages()
            val resetText = "Database cleared, Master. I am ready to begin a blank audit segment and serve you."
            repository.insertMessage(ChatMessage(sender = "ai", text = resetText))
            speakLocal(resetText)
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.shutdown()
    }
}

class MasterAIViewModelFactory(private val repository: ChatMessageRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MasterAIViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MasterAIViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
