package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.viewmodel.MasterAIViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterAIDashboard(
    viewModel: MasterAIViewModel,
    hasRecordPermission: Boolean,
    onRequestPermission: () -> Unit,
    onStartSpeechRecognizer: () -> Unit,
    onStopSpeechRecognizer: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val messages by viewModel.messagesState.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val avatarState by viewModel.avatarState.collectAsState()
    val wakeText by viewModel.wakeDetectLabel.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Keep list scrolled to latest chat messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_scaffold"),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "MASTER AI",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = if (isDarkMode) Color(0xFFFFD600) else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SECURE COGNITIVE DECK • OFFLINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (isDarkMode) Color(0xFF00FFCC) else Color.Gray
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleDarkMode() },
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Switch Visual theme",
                            tint = if (isDarkMode) Color(0xFFFFD600) else Color.Unspecified
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleMuteState() },
                        modifier = Modifier.testTag("mute_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                            contentDescription = "Toggle TTS feedback voice",
                            tint = if (isMuted) Color.Red else if (isDarkMode) Color(0xFF00FFCC) else Color.Unspecified
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    if (isDarkMode) {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF090D16), Color(0xFF101726))
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0))
                        )
                    }
                )
        ) {
            // Permission and Calibration banner if microphone lacks authorization
            if (!hasRecordPermission) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("permission_banner_card"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = "Mic Permission missing",
                                tint = Color.Red,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Microphone Access Required",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.Black
                                )
                                Text(
                                    text = "Tap to authorize offline voice commands, Master.",
                                    fontSize = 11.sp,
                                    color = Color.Black.copy(alpha = 0.7f)
                                )
                            }
                        }
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.testTag("auth_mic_button")
                        ) {
                            Text("Grant", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Dual Core Hub: Animated Cyber Core Avatar + System diagnostics row
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("diagnostics_card"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkMode) Color(0xFF141B29).copy(alpha = 0.82f) else Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (isDarkMode) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color.Transparent
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Animated Hologram Ring Canvas
                    CyberneticAvatar(
                        state = avatarState,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.testTag("cyber_avatar_canvas")
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    // Diagnostic info readout panel
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (avatarState) {
                                "listening" -> "SAMPLING SPEECH CORE"
                                "speaking" -> "SYNTHESIZING VOCALS"
                                else -> "MONITOR STANDBY"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = when (avatarState) {
                                "listening" -> Color(0xFF00FFCC)
                                "speaking" -> Color(0xFFFFD600)
                                else -> Color(0xFF00E5FF)
                            }
                        )

                        Text(
                            text = wakeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Circle,
                                contentDescription = "Core State indicator dot",
                                tint = when (avatarState) {
                                    "listening" -> Color(0xFF00FFCC)
                                    "speaking" -> Color(0xFFFFD600)
                                    else -> Color(0xFF00E5FF)
                                },
                                modifier = Modifier
                                    .size(10.dp)
                                    .align(Alignment.CenterVertically)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Engine Type: RuleMatcher v4.5 offline",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // Historical Chat Dialogue Ledger
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                if (messages.isEmpty()) {
                    // Futuristic clean empty status
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .testTag("empty_chat_indicator"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Empty Dialogue Card",
                            tint = if (isDarkMode) Color(0xFFFFD600).copy(0.35f) else Color.Gray.copy(0.4f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Dialogue Ledger Unwritten",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "Request system prompts or say \"Hello Master AI\" to wake voice routines offline.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("messages_list"),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { msg ->
                            ChatBubbleItem(
                                message = msg,
                                isDark = isDarkMode,
                                modifier = Modifier.testTag("message_bubble_${msg.id}")
                            )
                        }
                    }
                }
            }

            // Horizontal scrolling panel for rapid micro commands
            Text(
                text = "RAPID CONTROL PANELS",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Monospace,
                color = if (isDarkMode) Color(0xFFFFD600) else Color.DarkGray,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp)
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("quick_commands_chips_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CommandSuggestionChip(
                        label = "Torch On",
                        icon = Icons.Default.Bolt,
                        color = Color(0xFFFFD600),
                        onClick = { viewModel.processTextInput("turn on flashlight", context) },
                        modifier = Modifier.testTag("chip_torch_on")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Torch Off",
                        icon = Icons.Default.Close,
                        color = Color.Red,
                        onClick = { viewModel.processTextInput("turn off flashlight", context) },
                        modifier = Modifier.testTag("chip_torch_off")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Open Youtube",
                        icon = Icons.Default.PlayArrow,
                        color = Color(0xFFFF5252),
                        onClick = { viewModel.processTextInput("open youtube", context) },
                        modifier = Modifier.testTag("chip_youtube")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Battery status",
                        icon = Icons.Default.BatteryChargingFull,
                        color = Color(0xFF00FFCC),
                        onClick = { viewModel.processTextInput("what is the battery status", context) },
                        modifier = Modifier.testTag("chip_battery")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Current Time",
                        icon = Icons.Default.Schedule,
                        color = Color(0xFF00E5FF),
                        onClick = { viewModel.processTextInput("what is the time", context) },
                        modifier = Modifier.testTag("chip_time")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Device settings",
                        icon = Icons.Default.Settings,
                        color = Color(0xFFB0BEC5),
                        onClick = { viewModel.processTextInput("open settings", context) },
                        modifier = Modifier.testTag("chip_settings")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Launch calculator",
                        icon = Icons.Default.Calculate,
                        color = Color(0xFF7C4DFF),
                        onClick = { viewModel.processTextInput("open calculator", context) },
                        modifier = Modifier.testTag("chip_calc")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "System Trivia",
                        icon = Icons.Default.MenuBook,
                        color = Color(0xFFFFAB40),
                        onClick = { viewModel.processTextInput("capabilities", context) },
                        modifier = Modifier.testTag("chip_capabilities")
                    )
                }
                item {
                    CommandSuggestionChip(
                        label = "Tell joke",
                        icon = Icons.Default.SentimentVerySatisfied,
                        color = Color(0xFFE040FB),
                        onClick = { viewModel.processTextInput("tell me a joke", context) },
                        modifier = Modifier.testTag("chip_joke")
                    )
                }
            }

            // Command Deck Input Bar: Text input + Voice speech button
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("input_deck_card"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkMode) Color(0xFF141B29) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.dp,
                    if (isDarkMode) Color(0xFF00E5FF).copy(alpha = 0.2f) else Color.LightGray
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.clearHistory() },
                        modifier = Modifier.testTag("reset_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Sweep memory buffer logs",
                            tint = if (isDarkMode) Color.Red.copy(0.8f) else Color.Red
                        )
                    }

                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = {
                            Text(
                                "Type instruction, Master...",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (textInput.isNotBlank()) {
                                viewModel.processTextInput(textInput, context)
                                textInput = ""
                                keyboardController?.hide()
                            }
                        }),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("text_input_field")
                    )

                    AnimatedVisibility(visible = textInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    viewModel.processTextInput(textInput, context)
                                    textInput = ""
                                    keyboardController?.hide()
                                }
                            },
                            modifier = Modifier.testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send written command",
                                tint = if (isDarkMode) Color(0xFF00FFCC) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Main Speech core micro button
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (isListening) {
                                        listOf(Color(0xFF00FFCC), Color(0xFF00E5FF))
                                    } else {
                                        listOf(Color(0xFF8C52FF), Color(0xFF7C4DFF))
                                    }
                                )
                            )
                            .clickable(enabled = hasRecordPermission) {
                                if (isListening) onStopSpeechRecognizer() else onStartSpeechRecognizer()
                            }
                            .testTag("speech_toggle_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.Mic,
                            contentDescription = "Tap to speak command",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(if (isListening) 1.25f else 1.0f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CyberneticAvatar(
    state: String,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "core_pulse")

    // Slow deep breathing scale animation for ambient life induction
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radius_pulse"
    )

    // Vortex spin animation
    val vortexSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_spin"
    )

    val coreColor = when (state) {
        "listening" -> Color(0xFF00FFCC) // glowing turquoise
        "speaking" -> Color(0xFFFFD600)  // Gold regal glow
        else -> Color(0xFF00E5FF)       // Cyan backup glow
    }

    Box(
        modifier = modifier
            .size(80.dp)
            .scale(if (state == "listening" || state == "speaking") pulseScale else 1.0f),
        contentAlignment = Alignment.Center
    ) {
        // Draw cyber vector rings on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerPoint = size.center
            val radius = size.minDimension / 2.3f

            // 1. Ambient outer aura circle
            drawCircle(
                color = coreColor.copy(alpha = 0.12f),
                radius = radius * pulseScale,
                style = Stroke(width = 4f)
            )

            // 2. Fragmented rotated orbital ring mapping
            drawCircle(
                color = coreColor.copy(alpha = 0.35f),
                radius = radius * 0.85f,
                style = Stroke(width = 3f)
            )

            // 3. Central focus computing reactor core
            drawCircle(
                color = coreColor,
                radius = radius * 0.5f,
                style = Stroke(width = 8f)
            )

            // 4. Inner dense reactor core particle
            drawCircle(
                color = coreColor.copy(alpha = 0.2f),
                radius = radius * 1.3f
            )
            drawCircle(
                color = coreColor,
                radius = radius * 0.28f
            )
        }

        Icon(
            imageVector = when (state) {
                "listening" -> Icons.Default.Hearing
                "speaking" -> Icons.Default.Audiotrack
                else -> Icons.Default.Memory
            },
            contentDescription = "Core State symbol",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun ChatBubbleItem(
    message: ChatMessage,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val isUser = message.sender == "user"
    val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            // Master AI Profile avatar
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF8C52FF), Color(0xFF141B29))
                        )
                    )
                    .align(Alignment.Bottom),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = "AI identifier symbol",
                    tint = Color(0xFF00FFCC),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 2.dp,
                    bottomEnd = if (isUser) 2.dp else 16.dp
                ),
                color = if (isUser) {
                    if (isDark) Color(0xFF8C52FF).copy(0.25f) else Color(0xFF8C52FF).copy(0.12f)
                } else {
                    if (isDark) Color(0xFF141B29) else Color.White
                },
                border = BorderStroke(
                    1.dp,
                    if (isUser) {
                        if (isDark) Color(0xFF8C52FF).copy(alpha = 0.4f) else Color(0xFF8C52FF).copy(0.2f)
                    } else {
                        if (isDark) Color(0xFF00E5FF).copy(alpha = 0.12f) else Color.LightGray.copy(alpha = 0.4f)
                    }
                ),
                tonalElevation = if (isUser) 0.dp else 2.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 19.sp,
                        fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
                    )

                    // If a device command was processed, append hardware telemetry badge
                    if (message.isCommand && message.commandType != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    if (isDark) Color(0xFF090D16) else Color(0xFFF1F5F9),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Active instruction execute telemetry mark",
                                tint = Color(0xFF00FFCC),
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SYSTEM COMMAND: ${message.commandType}",
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF00FFCC) else Color.Gray
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = timeStr,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (isUser) {
            // Master user profile avatar
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFFD600), Color(0xFF141B29))
                        )
                    )
                    .align(Alignment.Bottom),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Master user symbol ID",
                    tint = Color(0xFFFFD600),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun CommandSuggestionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
            .height(38.dp)
            .testTag("suggestion_chip_$label")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$label anchor shortcut",
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
