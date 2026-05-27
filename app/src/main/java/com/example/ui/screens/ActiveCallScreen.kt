package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.CallState
import com.example.viewmodel.PrankViewModel

@Composable
fun ActiveCallScreen(
    viewModel: PrankViewModel,
    modifier: Modifier = Modifier
) {
    val callState by viewModel.callState.collectAsState()
    val scenario by viewModel.currentScenario.collectAsState()
    val customPranker by viewModel.currentCustomPranker.collectAsState()

    val isMuted by viewModel.isMuted.collectAsState()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val durationSeconds by viewModel.callDurationSeconds.collectAsState()
    val aiResponseText by viewModel.aiTextResponse.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val keypadInputValue by viewModel.keypadInputValue.collectAsState()

    val callerName = scenario?.name ?: customPranker?.name ?: "Неизвестный Пранкер"
    val callerPhone = scenario?.phoneNumber ?: customPranker?.phoneNumber ?: "Скрытый номер"
    val callerEmoji = scenario?.emoji ?: customPranker?.avatarEmoji ?: "👤"
    val quickPhrases = scenario?.voicePhrases ?: listOf(
        "Алло, кто это?", "Вы ошиблись номером!", "Давай до свидания!", "Я вызываю полицию!", "Перезвоните попозже."
    )

    var isKeypadVisible by remember { mutableStateOf(false) }
    var isSoundboardVisible by remember { mutableStateOf(false) }

    // Pulsing avatar circle ring animation
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    // Deep Black & Prussian blue gradient to look incredibly realistic, like native system backgrounds!
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF131c30),
                        Color(0xFF070a10)
                    )
                )
            )
            .padding(top = 28.dp)
            .testTag("active_call_view")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Upper Header Status Indicators
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                // Pulse Container for Avatar
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(160.dp)
                ) {
                    if (callState == CallState.RINGING_INCOMING || callState == CallState.ACTIVE) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.dp,
                                    color = Color.Green.copy(alpha = pulseAlpha),
                                    shape = CircleShape
                                )
                                .align(Alignment.Center)
                        )
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
                                    shape = CircleShape
                                )
                                .align(Alignment.Center)
                        )
                    }

                    // Main central avatar emoji box
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .background(Color(0xFF1c2438), shape = CircleShape)
                            .border(2.dp, Color(0xFF334366), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = callerEmoji, fontSize = 56.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = callerName,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = callerPhone,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF00FFCC), CircleShape)
                    )
                    Text(
                        text = "Защищенный VoIP-канал | Proxy @Noneqm_bot",
                        color = Color(0xFF00FFCC).copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Connection and timeline counter text
                val statusText = when (callState) {
                    CallState.RINGING_INCOMING -> "Входящий вызов..."
                    CallState.CALLING_OUTGOING -> "Исходящий вызов..."
                    CallState.ACTIVE -> viewModel.formatDuration(durationSeconds)
                    CallState.ENDED -> "Разговор завершен"
                    else -> ""
                }
                val statusColor = when (callState) {
                    CallState.RINGING_INCOMING -> Color.Green
                    CallState.CALLING_OUTGOING -> Color.Cyan
                    CallState.ACTIVE -> Color.White
                    CallState.ENDED -> Color.Red
                    else -> Color.White
                }

                Text(
                    text = statusText,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Interactive panels during call
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (callState) {
                    CallState.RINGING_INCOMING -> {
                        // Big Ringing accepts slide panels row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Decline
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { viewModel.endCall("Вызов отклонен") }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(Color.Red, shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = "Сбросить",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Отклонить", color = Color.White, fontSize = 12.sp)
                            }

                            // Answer
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { viewModel.answerCall() }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(Color.Green, shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = "Принять",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Принять", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }

                    CallState.CALLING_OUTGOING, CallState.ACTIVE -> {
                        // Handle keyboards and text generators
                        if (isKeypadVisible) {
                            // Render active numerical keypad pad block
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF131c30).copy(alpha = 0.9f), RoundedCornerShape(24.dp))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = keypadInputValue.ifEmpty { "Введите номер" },
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.clearKeypadInput() }) {
                                        Text("Стереть", color = Color.Red, fontSize = 12.sp)
                                    }
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.height(200.dp)
                                ) {
                                    val keys = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#')
                                    items(keys) { key ->
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color(0xFF24304d), shape = CircleShape)
                                                .clickable { viewModel.playDialTone(key) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = key.toString(),
                                                color = Color.White,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { isKeypadVisible = false },
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Text("Скрыть клавиатуру", color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                        } else {
                            // Main controls console
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Live animated equalizer connecting line
                                VoiceEqualizerWaveform(
                                    isSpeaking = isAiThinking || (aiResponseText.isNotEmpty() && aiResponseText != "Печатает ответ...")
                                )

                                // Beautiful transcription log displaying dialogue lines
                                val liveDialogueLog by viewModel.liveDialogueLog.collectAsState()

                                if (liveDialogueLog.isNotEmpty() || isAiThinking) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 140.dp)
                                            .padding(horizontal = 8.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A2D)),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color(0xFF24304D).copy(alpha = 0.8f))
                                    ) {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(bottom = 8.dp)
                                        ) {
                                            items(liveDialogueLog) { (role, txt) ->
                                                val isUser = role == "Пользователь"
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(bottom = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = if (isUser) "Вы" else callerName,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isUser) Color(0xFF00FFCC) else Color(0xFF9D4EDD)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(
                                                                RoundedCornerShape(
                                                                    topStart = 12.dp,
                                                                    topEnd = 12.dp,
                                                                    bottomStart = if (isUser) 12.dp else 2.dp,
                                                                    bottomEnd = if (isUser) 2.dp else 12.dp
                                                                )
                                                            )
                                                            .background(if (isUser) Color(0xFF1C2D3D) else Color(0xFF231D3D))
                                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                                    ) {
                                                        Text(
                                                            text = txt,
                                                            color = Color.White,
                                                            fontSize = 12.sp,
                                                            lineHeight = 15.sp
                                                        )
                                                    }
                                                }
                                            }

                                            if (isAiThinking) {
                                                item {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(12.dp),
                                                            strokeWidth = 1.5.dp,
                                                            color = Color(0xFF00FFCC)
                                                        )
                                                        Text(
                                                            text = "ИИ печатает...",
                                                            color = Color.White.copy(alpha = 0.5f),
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive Quick Phrases soundboard list
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131c30).copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "🔊 Сборник быстрых фраз пранкера",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            quickPhrases.take(4).forEach { phr ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFF24304d), RoundedCornerShape(8.dp))
                                                        .clickable { viewModel.speakVoiceLine(phr) }
                                                        .padding(8.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(text = phr, color = Color.White, fontSize = 12.sp)
                                                        Text(text = "▶️", fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Custom Real-Time Voice Changer Filter
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131c30).copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "🗣️ Эффект изменения голоса",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val voiceEffect by viewModel.voiceEffect.collectAsState()

                                            val voiceOptions = listOf(
                                                Triple("default", "Обычный", "👤"),
                                                Triple("chipmunk", "Бурундук", "🐿️"),
                                                Triple("robot", "Робот", "🤖"),
                                                Triple("monster", "Монстр", "👹"),
                                                Triple("alien", "НЛО", "👽")
                                            )

                                            voiceOptions.forEach { (id, label, emoji) ->
                                                val isSelected = voiceEffect == id
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(horizontal = 2.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF1c2438))
                                                        .clickable { viewModel.setVoiceEffect(id) }
                                                        .padding(vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(text = emoji, fontSize = 16.sp)
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = label, 
                                                            color = Color.White, 
                                                            fontSize = 9.sp, 
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Live Soundboard Panel inside ongoing call!
                                if (isSoundboardVisible) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131c30).copy(alpha = 0.95f)),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color(0xFF00FFCC).copy(alpha = 0.6f))
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "🔊 LIVE-ДЕКА ЭФФЕКТОВ",
                                                    color = Color(0xFF00FFCC),
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.sp
                                                )
                                                Text(
                                                    text = "✕",
                                                    color = Color.Red,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clickable { isSoundboardVisible = false }
                                                        .padding(horizontal = 6.dp)
                                                )
                                            }
                                            
                                            Spacer(modifier = Modifier.height(8.dp))
                                            
                                            // Predefined sounds row
                                            val livePresets = listOf(
                                                "lamborghini" to "🏎️ Ламба",
                                                "cash_register" to "💰 Касса",
                                                "champagne" to "🍾 Брызги",
                                                "yacht_horn" to "🛥️ Яхта",
                                                "grandma_sigh" to "👵 Ой-ой",
                                                "grandma_zucchini" to "🗣️ Кабачки",
                                                "grandma_audio_hello" to "👵 Алло!",
                                                "grandma_audio_deaf" to "👵 Ась?",
                                                "grandma_audio_pills" to "👵 Сердце",
                                                "grandma_audio_scold" to "👵 Ироды",
                                                "grandma_audio_cozlik" to "👵 Кузя",
                                                "grandma_audio_pancakes" to "👵 Пирожки",
                                                "grandma_audio_police" to "👵 Копы",
                                                "grandma_knocks" to "🚪 Стук",
                                                "police_siren" to "🚨 ДПС",
                                                "electric_shock" to "⚡ Шок",
                                                "ghost" to "👻 Призрак"
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                items(livePresets) { (id, label) ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFF24304d))
                                                            .clickable { viewModel.playPresetSound(id) }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            
                                            // Users custom recorded files!
                                            val customSounds by viewModel.customSounds.collectAsState()
                                            if (customSounds.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "Загруженные аудиодорожки:",
                                                    color = Color.White.copy(alpha = 0.6f),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    items(customSounds) { sound ->
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(Color(0xFF1F3D2F))
                                                                .clickable { viewModel.playCustomSound(sound.uriString) }
                                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            Text(text = "🎵 ${sound.name}", color = Color(0xFF00FFCC), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Вы пока не загрузили свои файлы в Медиатеке.",
                                                    color = Color.White.copy(alpha = 0.35f),
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                // Action buttons row (Mute, Keyboard, Soundboard, Speaker, Record)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    // Mute
                                    CallActionButton(
                                        isActive = isMuted,
                                        charEmoji = if (isMuted) "🔇" else "🎙️",
                                        label = if (isMuted) "Мут" else "Микрофон",
                                        onClick = { viewModel.toggleMute() }
                                    )

                                    // Keypad
                                    CallActionButton(
                                        isActive = isKeypadVisible,
                                        charEmoji = "⌨️",
                                        label = "Клавиатура",
                                        onClick = { isKeypadVisible = true }
                                    )

                                    // Soundboard live launcher!
                                    CallActionButton(
                                        isActive = isSoundboardVisible,
                                        charEmoji = "🔊",
                                        label = "Дека",
                                        onClick = { isSoundboardVisible = !isSoundboardVisible }
                                    )

                                    // Speaker
                                    CallActionButton(
                                        isActive = isSpeakerOn,
                                        charEmoji = if (isSpeakerOn) "🔊" else "🔈",
                                        label = "Динамик",
                                        onClick = { viewModel.toggleSpeaker() }
                                    )

                                    // Record
                                    CallActionButton(
                                        isActive = isRecording,
                                        charEmoji = if (isRecording) "🔴" else "⏺️",
                                        label = if (isRecording) "Запись..." else "Запись",
                                        onClick = { viewModel.toggleRecording() }
                                    )
                                }
                            }
                        }
                    }

                    CallState.ENDED -> {
                        // Call summary card details info
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131c30)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🎉 Звонок завершен!",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Общая продолжительность: ${viewModel.formatDuration(durationSeconds)}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Запись и лог сохранены в Истории",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = { viewModel.dismissCallScreen() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Назад в ПРАНИУМ")
                                }
                            }
                        }
                    }
                    else -> {}
                }
            }

            // Lower Bar (Input Microphone Text field or Red End Call Button)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (callState == CallState.ACTIVE && !isKeypadVisible) {
                    // Speech simulator typed prompt message row
                    var userTypedSaidText by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = userTypedSaidText,
                            onValueChange = { userTypedSaidText = it },
                            placeholder = { Text("Скажите фразой в микрофон...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.4f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.Cyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedContainerColor = Color(0xFF070a10).copy(alpha = 0.6f),
                                unfocusedContainerColor = Color(0xFF070a10).copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )

                        IconButton(
                            onClick = {
                                if (userTypedSaidText.trim().isNotEmpty()) {
                                    viewModel.userSaid(userTypedSaidText)
                                    userTypedSaidText = ""
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color.Cyan, shape = CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Интерактивный ответ",
                                tint = Color.Black
                            )
                        }
                    }
                }

                if (callState == CallState.ACTIVE || callState == CallState.CALLING_OUTGOING) {
                    // Big red decline circle button centered
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(Color.Red, shape = CircleShape)
                            .clickable { viewModel.endCall("Разговор завершен") }
                            .testTag("end_call_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone, // Rotates to point downwards inside UI
                            contentDescription = "Завершить вызов",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CallActionButton(
    isActive: Boolean,
    charEmoji: String,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(
                    if (isActive) Color.White else Color(0xFF24304d).copy(alpha = 0.8f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = charEmoji,
                fontSize = 22.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VoiceEqualizerWaveform(
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val barCount = 15
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            // Animating heights of equalizer lines randomly if isSpeaking is true
            val heightPercent by if (isSpeaking) {
                infiniteTransition.animateFloat(
                    initialValue = 0.15f,
                    targetValue = 0.95f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 250 + (i * 35) % 200,
                            easing = FastOutSlowInEasing
                        ),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bar_$i"
                )
            } else {
                infiniteTransition.animateFloat(
                    initialValue = 0.08f,
                    targetValue = 0.18f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600 + i * 40, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bar_idle_$i"
                )
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(4.dp)
                    .fillMaxHeight(heightPercent)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Cyan,
                                Color(0xFFD0BCFF),
                                Color(0xFF6750A4)
                            )
                        ),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

