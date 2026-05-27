package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.PrankViewModel
import kotlinx.coroutines.launch

@Composable
fun BotCallProgressScreen(viewModel: PrankViewModel) {
    val targetNumber by viewModel.botCallTargetNumber.collectAsState()
    val botLogs by viewModel.botCallLogs.collectAsState()
    val isCompleted by viewModel.botCallIsCompleted.collectAsState()
    val recordedDialogue by viewModel.botCallRecordedDialogue.collectAsState()
    val isPlayingVoice by viewModel.isVoicePlayingHistory.collectAsState()
    val isRealCall by viewModel.isRealCallMode.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Auto scroll terminal logs to the bottom
    LaunchedEffect(botLogs.size) {
        if (botLogs.isNotEmpty()) {
            listState.animateScrollToItem(botLogs.size - 1)
        }
    }

    // Call animation
    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14).copy(alpha = 0.98f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .statusBarsPadding()
                .wrapContentHeight()
                .shadow(24.dp, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1524)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Color(0xFF00FFCC).copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with bot logo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isCompleted) Color(0xFF00FFCC) else Color(0xFFFF5252))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Telegram Prank-Bot (@Noneqm_bot)",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color(0xFF00FFCC)
                    )
                }

                // Subtitle
                Text(
                    text = "Инициация реального автозвонка жертве",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Call Mode Status indicator badge
                Surface(
                    color = if (isRealCall) Color(0xFF1B3D2B) else Color(0xFF1F293D),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isRealCall) Color(0xFF2E7D32) else Color(0xFF42A5F5)),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isRealCall) "🟢 РЕАЛЬНЫЙ GSM ВЫЗОВ (SMS.ru VOIP)" else "🤖 ИИ СИМУЛЯЦИЯ (Gemini)",
                        color = if (isRealCall) Color(0xFF81C784) else Color(0xFF90CAF9),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Direction card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF172036)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "📞 НАПРАВЛЕНИЕ ЗВОНКА",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8FA3C7)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = targetNumber.ifEmpty { "Неизвестный номер" },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Pulsing animation indicator
                Box(
                    modifier = Modifier
                        .size(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isCompleted) {
                        Box(
                            modifier = Modifier
                                .size(50.dp * pulseScale)
                                .clip(CircleShape)
                                .background(Color(0xFF00FFCC).copy(alpha = 0.15f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF00FFCC), Color(0xFF00A287))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompleted) "✅" else "📞",
                            fontSize = 22.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Live status text
                Text(
                    text = if (isCompleted) "Пранк-звонок успешно выполнен!" else "Робот осуществляет вызов...",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isCompleted) Color(0xFF00FFCC) else Color.White
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Terminal window containing logs
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF050810)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF24304D))
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(botLogs) { log ->
                            Text(
                                text = log,
                                color = if (log.contains("🔴") || log.contains("Ошибка")) Color(0xFFFF5252)
                                        else if (log.contains("🟢") || log.contains("💾") || log.contains("💬 Пранкер")) Color(0xFF00FFCC)
                                        else if (log.contains("💬 Абонент")) Color(0xFFBACADB)
                                        else Color(0xFF8FA3C7),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action buttons spacing
                if (isCompleted) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Play Record Button
                        Button(
                            onClick = {
                                if (isPlayingVoice) {
                                    viewModel.stopRecordedPlayback()
                                } else {
                                    viewModel.playRecordedBotCall(recordedDialogue)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlayingVoice) Color(0xFFFF5252) else Color(0xFF00FFCC),
                                contentColor = Color.Black
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlayingVoice) Icons.Default.Close else Icons.Default.PlayArrow,
                                    contentDescription = "Плеер",
                                    tint = Color.Black
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPlayingVoice) "Остановить прослушивание" else "🔊 Прослушать запись звонка",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Close button
                        OutlinedButton(
                            onClick = {
                                viewModel.stopRecordedPlayback()
                                viewModel.dismissBotCallScreen()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF24304D)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                "Закрыть консоль",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    // Stop or Force cancel calling SIP
                    Button(
                        onClick = {
                            viewModel.dismissBotCallScreen()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF5252),
                            contentColor = Color.White
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Отмена",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Отменить вызов бота",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
