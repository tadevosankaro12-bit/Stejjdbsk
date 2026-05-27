package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomPranker
import com.example.data.PrankCallLog
import com.example.data.PrankScenario
import com.example.data.PrankScenariosList
import com.example.viewmodel.PrankViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: PrankViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Каталог", "Конструктор", "Звуки", "История")

    val customPrankers by viewModel.customPrankers.collectAsState()
    val callLogs by viewModel.callLogs.collectAsState()
    val isSchedulerActive by viewModel.isSchedulerActive.collectAsState()
    val schedulerSeconds by viewModel.schedulerTimerSeconds.collectAsState()
    val currentScenario by viewModel.currentScenario.collectAsState()
    val currentCustom by viewModel.currentCustomPranker.collectAsState()
    val userBalance by viewModel.userBalance.collectAsState()

    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF090D1A) // Enforce deep cyber canvas
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .background(Color(0xFF090D1A))
        ) {
            // Beautiful custom top bar instead of Material defaults!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D1324))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "🎭 ПРАНИУМ PRO",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = Color(0xFF00FFCC)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0xFF2A9D8F), CircleShape)
                        )
                        Text(
                            text = "Защищенный ИИ-Шлюз: Активен",
                            fontSize = 10.sp,
                            color = Color(0xFF8FA3C7),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Balance and Status Badges
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Balance indicator with click-to-get-more action
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF131A2D))
                            .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                            .clickable { 
                                viewModel.topUpBalance(150)
                                Toast.makeText(context, "Баланс успешно пополнен на +150 ₽!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "💰 $userBalance ₽",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00FFCC)
                        )
                        Text(
                            text = "+",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF00FFCC)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF131A2D))
                            .border(1.dp, Color(0xFF24304D), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "@Noneqm_bot v1.5",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF9D4EDD)
                        )
                    }
                }
            }

            // Active scheduler card overlay if active
            if (isSchedulerActive) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF131A2D)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "⏳ Запущен таймер розыгрыша",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00FFCC),
                                fontSize = 14.sp
                            )
                            val targetName = currentScenario?.name ?: currentCustom?.name ?: "Пранкер"
                            Text(
                                text = "Звонок от: $targetName через ${schedulerSeconds ?: 0} сек",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Button(
                            onClick = { viewModel.cancelScheduler() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE63946),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Отмена", fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // Tabs Selector - Premium Pill Slider!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .background(Color(0xFF131A2D), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF24304D).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF00FFCC) else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = if (isSelected) Color.Black else Color(0xFF8FA3C7)
                        )
                    }
                }
            }

            // Tab Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF090D1A))
            ) {
                when (selectedTab) {
                    0 -> CatalogTab(
                        viewModel = viewModel,
                        customPrankers = customPrankers
                    )
                    1 -> CreatorTab(viewModel = viewModel) {
                        selectedTab = 0 // Switch to Catalog to see created pranker!
                    }
                    2 -> SoundsTab(viewModel = viewModel)
                    3 -> HistoryTab(
                        viewModel = viewModel,
                        logs = callLogs
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogTab(
    viewModel: PrankViewModel,
    customPrankers: List<CustomPranker>
) {
    val context = LocalContext.current
    val predefined = PrankScenariosList.items
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }
    val categories = listOf("Все", "👵 Бабушка", "🚓 Полиция", "📦 Доставка", "🚪 Бытовые", "💎 Роскошь", "🎁 Друзья")
    
    val currentPlayingPhrase by viewModel.currentPlayingCatalogPhrase.collectAsState()

    var activeTimerDialogScenario by remember { mutableStateOf<PrankScenario?>(null) }
    var activeTimerDialogCustom by remember { mutableStateOf<CustomPranker?>(null) }
    var selectDelaySeconds by remember { mutableStateOf(5f) }

    var activeBotDialogScenario by remember { mutableStateOf<PrankScenario?>(null) }
    var activeBotDialogCustom by remember { mutableStateOf<CustomPranker?>(null) }
    var victimPhoneNumber by remember { mutableStateOf("") }
    
    val customSounds by viewModel.customSounds.collectAsState()
    val soundPresets = listOf("Без звука", "🏎️ Рёв Ламборгини", "💰 Звон Кэша", "👵 Оханье Бабы Гали", "🥫 Падение банок огурцов", "🚨 Сирена ДПС", "⚡ Электрошокер", "👻 Спектральное Привидение")
    var selectedSoundEffectName by remember { mutableStateOf("Без звука") }
    var showSoundSelectorDropdown by remember { mutableStateOf(false) }

    val filteredPredefined = predefined.filter {
        val mappedCat = when (selectedCategory) {
            "👵 Бабушка" -> "Бабка"
            "🚓 Полиция" -> "Службы"
            "📦 Доставка" -> "Доставка"
            "🚪 Бытовые" -> "Бытовые"
            "💎 Роскошь" -> "Роскошь"
            "🎁 Друзья" -> "Друзья"
            else -> "Все"
        }
        (selectedCategory == "Все" || it.category == mappedCat) &&
        (it.name.contains(searchQuery, ignoreCase = true) || 
         it.description.contains(searchQuery, ignoreCase = true) ||
         it.category.contains(searchQuery, ignoreCase = true))
    }

    val filteredCustom = customPrankers.filter {
        it.name.contains(searchQuery, ignoreCase = true) || 
        it.welcomeText.contains(searchQuery, ignoreCase = true) ||
        it.phoneNumber.contains(searchQuery)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("catalog_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search bar at the top of the Catalog
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск сценария или пранкера...", fontSize = 14.sp, color = Color(0xFF8FA3C7)) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Поиск", tint = Color(0xFF00FFCC)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Очистить", tint = Color.White)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00FFCC),
                    unfocusedBorderColor = Color(0xFF24304D),
                    focusedContainerColor = Color(0xFF131A2D),
                    unfocusedContainerColor = Color(0xFF131A2D),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true
            )
        }

        // Horizontal Category Row Filters
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                items(categories) { cat ->
                    val isSel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) Color(0xFF00FFCC) else Color(0xFF131A2D))
                            .border(1.dp, if (isSel) Color(0xFF00FFCC) else Color(0xFF334366).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isSel) Color.Black else Color(0xFF8FA3C7)
                        )
                    }
                }
            }
        }

        // Predefined Catalog Title
        item {
            Text(
                text = if (searchQuery.isNotEmpty() || selectedCategory != "Все") "🔍 Результаты поиска (${filteredPredefined.size})" else "🔥 Готовые сценарии",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color(0xFF00FFCC),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (filteredPredefined.isEmpty() && filteredCustom.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🤷‍♂️", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ничего не найдено",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Попробуйте изменить поисковый запрос",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }

        items(filteredPredefined) { scenario ->
            ScenarioCard(
                name = scenario.name,
                phone = scenario.phoneNumber,
                description = scenario.description,
                emoji = scenario.emoji,
                category = scenario.category,
                onDirectCall = {
                    activeBotDialogScenario = scenario
                    activeBotDialogCustom = null
                    victimPhoneNumber = ""
                    selectedSoundEffectName = "Без звука"
                },
                onScheduleCall = {
                    activeTimerDialogScenario = scenario
                    activeTimerDialogCustom = null
                    selectDelaySeconds = 10f
                },
                voicePhrases = scenario.voicePhrases,
                currentPlayingPhrase = currentPlayingPhrase,
                onPlayPhrase = { phrase -> viewModel.playCatalogPhrase(scenario.name, phrase) },
                onStopPhrase = { viewModel.stopCatalogPhrasePlay() }
            )
        }

        // Custom Prankers Section if any existed
        if (customPrankers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (searchQuery.isNotEmpty()) "🛠️ Найденные пранкеры (${filteredCustom.size})" else "🛠️ Ваши созданные пранкеры",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            if (filteredCustom.isNotEmpty()) {
                items(filteredCustom) { pranker ->
                    ScenarioCard(
                        name = pranker.name,
                        phone = pranker.phoneNumber,
                        description = "Пользовательский пранкер. Стартовая реплика: \"${pranker.welcomeText}\"",
                        emoji = pranker.avatarEmoji,
                        category = "Ваш герой",
                        onDirectCall = {
                            activeBotDialogCustom = pranker
                            activeBotDialogScenario = null
                            victimPhoneNumber = ""
                            selectedSoundEffectName = "Без звука"
                        },
                        onScheduleCall = {
                            activeTimerDialogCustom = pranker
                            activeTimerDialogScenario = null
                            selectDelaySeconds = 10f
                        },
                        isCustom = true,
                        onDelete = { viewModel.deletePranker(pranker.id) },
                        voicePhrases = if (pranker.welcomeText.isNotBlank()) listOf(pranker.welcomeText) else emptyList(),
                        currentPlayingPhrase = currentPlayingPhrase,
                        onPlayPhrase = { phrase -> viewModel.playCatalogPhrase(pranker.name, phrase) },
                        onStopPhrase = { viewModel.stopCatalogPhrasePlay() }
                    )
                }
            } else if (searchQuery.isEmpty()) {
                item {
                    Text(
                        text = "Нет пользовательских героев",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }

    // Custom Delay Alarm timer bottom sheets helper
    if (activeTimerDialogScenario != null || activeTimerDialogCustom != null) {
        val targetName = activeTimerDialogScenario?.name ?: activeTimerDialogCustom?.name ?: ""
        AlertDialog(
            onDismissRequest = {
                activeTimerDialogScenario = null
                activeTimerDialogCustom = null
            },
            title = {
                Text(
                    text = "Запланировать звонок",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Близкий виртуальный входящий звонок от: $targetName. Отличный повод в шутку покинуть скучную беседу!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Задержка перед звонком: ${selectDelaySeconds.toInt()} секунд",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Slider(
                        value = selectDelaySeconds,
                        onValueChange = { selectDelaySeconds = it },
                        valueRange = 5f..60f,
                        steps = 11
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 15, 30).forEach { sec ->
                            OutlinedButton(
                                onClick = { selectDelaySeconds = sec.toFloat() },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text("$sec с", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.scheduleIncomingCall(
                            activeTimerDialogScenario,
                            activeTimerDialogCustom,
                            selectDelaySeconds.toInt()
                        )
                        activeTimerDialogScenario = null
                        activeTimerDialogCustom = null
                    }
                ) {
                    Text("Запуск")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activeTimerDialogScenario = null
                        activeTimerDialogCustom = null
                    }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    if (activeBotDialogScenario != null || activeBotDialogCustom != null) {
        val targetName = activeBotDialogScenario?.name ?: activeBotDialogCustom?.name ?: ""
        val targetScenario = activeBotDialogScenario?.name ?: "Пользовательский герой"
        var isCallBotMode by remember { mutableStateOf(true) }
        val smsRuStatus by viewModel.smsRuStatus.collectAsState()

        AlertDialog(
            onDismissRequest = {
                activeBotDialogScenario = null
                activeBotDialogCustom = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🎭 Инициация пранка")
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Выберите режим совершения звонка для героя $targetName:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Mode selections: Local play vs Telegram Call-Bot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { isCallBotMode = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCallBotMode) Color(0xFF00FFCC) else Color(0xFF1F293D),
                                contentColor = if (isCallBotMode) Color.Black else Color.White
                            )
                        ) {
                            Text("🤖 Bot Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { isCallBotMode = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isCallBotMode) Color(0xFF00FFCC) else Color(0xFF1F293D),
                                contentColor = if (!isCallBotMode) Color.Black else Color.White
                            )
                        ) {
                            Text("📞 Локально", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isCallBotMode) {
                        Text(
                            text = "Введите номер бабушки или друга:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF00FFCC)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = victimPhoneNumber,
                            onValueChange = { victimPhoneNumber = it },
                            placeholder = { Text("+7 (999) 123-45-67", fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00FFCC),
                                unfocusedBorderColor = Color(0xFF334366),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Security and safety info card for calls
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF14223C)),
                            border = BorderStroke(1.dp, Color(0xFF00FFCC).copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "🔒 Безопасность и Реальные Звонки",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00FFCC)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Для совершения РЕАЛЬНЫХ звонков настройте шлюз в Secrets Panel. Мы добавили поддержку популярного отечественного шлюза SMS.ru (регистрация занимает 10 секунд на сайте sms.ru, где вы мгновенно получаете API_ID). Если ключи не настроены, активируется безопасный высокоточный ИИ-симулятор звонка.",
                                    fontSize = 10.sp,
                                    color = Color.LightGray,
                                    lineHeight = 13.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Divider(color = Color(0xFF24304D), thickness = 1.dp)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Шлюз SMS.ru VoIP:",
                                             fontSize = 11.sp,
                                             fontWeight = FontWeight.Bold,
                                             color = Color.White
                                         )
                                         Spacer(modifier = Modifier.height(2.dp))
                                         Text(
                                             text = smsRuStatus.validationMessage,
                                             fontSize = 10.sp,
                                             color = if (smsRuStatus.isValidated == true) Color(0xFF00FFCC) else if (smsRuStatus.isValidated == false) Color(0xFFFF5252) else Color(0xFF8FA3C7)
                                         )
                                    }

                                    Button(
                                        onClick = { viewModel.validateSmsRuCredentialsLive() },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF24304D),
                                            contentColor = Color(0xFF00FFCC)
                                        ),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Тест", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Audio Soundboard selector for bot call
                        Text(
                            text = "Сопроводительный аудиоэффект:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF00FFCC)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showSoundSelectorDropdown = true },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, Color(0xFF334366)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(selectedSoundEffectName, fontSize = 13.sp)
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Выбор")
                                }
                            }

                            DropdownMenu(
                                expanded = showSoundSelectorDropdown,
                                onDismissRequest = { showSoundSelectorDropdown = false },
                                modifier = Modifier.background(Color(0xFF0E1629)).border(1.dp, Color(0xFF24304D))
                            ) {
                                soundPresets.forEach { sound ->
                                    DropdownMenuItem(
                                        text = { Text(sound, color = Color.White) },
                                        onClick = {
                                            selectedSoundEffectName = sound
                                            showSoundSelectorDropdown = false
                                        }
                                    )
                                }
                                customSounds.forEach { cs ->
                                    DropdownMenuItem(
                                        text = { Text("🎵 " + cs.name, color = Color.White) },
                                        onClick = {
                                            selectedSoundEffectName = cs.name
                                            showSoundSelectorDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Локальная интерактивная симуляция звонка от $targetName. Собеседник будет общаться с вами голосом ИИ, а вы сможете говорить в микрогон и шутить в реальном времени!",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isCallBotMode && victimPhoneNumber.isBlank()) {
                            Toast.makeText(context, "Пожалуйста, введите номер телефона получателя!", Toast.LENGTH_SHORT).show()
                        } else {
                            if (isCallBotMode) {
                                viewModel.startBotPrankCall(
                                    scenarioName = targetScenario,
                                    prankerName = targetName,
                                    targetNumber = victimPhoneNumber,
                                    soundName = selectedSoundEffectName
                                )
                            } else {
                                // Local call
                                viewModel.startOutgoingCall(activeBotDialogScenario, activeBotDialogCustom)
                            }
                            activeBotDialogScenario = null
                            activeBotDialogCustom = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00FFCC),
                        contentColor = Color.Black
                    )
                ) {
                    Text("Запуск", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activeBotDialogScenario = null
                        activeBotDialogCustom = null
                    }
                ) {
                    Text("Отмена", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
fun ScenarioCard(
    name: String,
    phone: String,
    description: String,
    emoji: String,
    category: String,
    onDirectCall: () -> Unit,
    onScheduleCall: () -> Unit,
    isCustom: Boolean = false,
    onDelete: () -> Unit = {},
    voicePhrases: List<String> = emptyList(),
    currentPlayingPhrase: String? = null,
    onPlayPhrase: (String) -> Unit = {},
    onStopPhrase: () -> Unit = {}
) {
    // Highly engaging realistic parameters to make the prototype feel alive/authentic
    val successRate = when (name) {
        "Злой Сосед" -> "94%"
        "Курьер Самоката" -> "89%"
        "Радио Розыгрыш" -> "91%"
        "Инспектор ГИБДД" -> "95%"
        "Секретный Агент" -> "86%"
        "Баба Галя" -> "96%"
        "Олигарх Рублёвский" -> "93%"
        else -> "92%"
    }
    val difficulty = when (name) {
        "Злой Сосед", "Инспектор ГИБДД" -> "Сложный"
        else -> "Средний"
    }
    val diffColor = when (difficulty) {
        "Сложный" -> Color(0xFFFF4D4D)
        else -> Color(0xFFFFB703)
    }
    val rating = when (name) {
        "Злой Сосед" -> "⭐ 4.9"
        "Курьер Самоката" -> "⭐ 4.7"
        "Радио Розыгрыш" -> "⭐ 4.8"
        "Инспектор ГИБДД" -> "⭐ 4.9"
        "Секретный Агент" -> "⭐ 4.6"
        "Баба Галя" -> "⭐ 5.0"
        "Олигарх Рублёвский" -> "⭐ 4.8"
        else -> "⭐ 4.8"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF24304D).copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .testTag("scenario_card_$name"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF131A2D).copy(alpha = 0.85f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Glowy Emoji block avatar
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1C2438), Color(0xFF0F1424))
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(1.dp, Color(0xFF334366), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 26.sp)
                }

                // Name and Phone details info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0xFF00FFCC), CircleShape)
                        )
                        Text(
                            text = phone,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF8FA3C7)
                        )
                    }
                }

                // Action category tag chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1B2438))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = category,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF00FFCC)
                    )
                }

                if (isCustom) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFF2C1B2B), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Удалить герой",
                            tint = Color(0xFFE63946),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Realistic metrics layout row to make the app feel extremely genuine and detail-oriented
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D1222).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rating,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "🎯 Успех: $successRate",
                    color = Color(0xFF00FFCC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "🔥 $difficulty",
                    color = diffColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                fontSize = 12.sp,
                color = Color(0xFFBACADB),
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Audio soundboard expandable section
            var isSoundboardExpanded by remember { mutableStateOf(false) }

            if (voicePhrases.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { isSoundboardExpanded = !isSoundboardExpanded },
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    border = BorderStroke(1.dp, Color(0xFF24304D)),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSoundboardExpanded) Color(0xFF0F1629) else Color.Transparent,
                        contentColor = if (isSoundboardExpanded) Color(0xFF00FFCC) else Color(0xFFBACADB)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSoundboardExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSoundboardExpanded) Color(0xFF00FFCC) else Color(0xFFBACADB)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSoundboardExpanded) "Скрыть звуки" else "🔊 Послушать озвучку (${voicePhrases.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (isSoundboardExpanded) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B101D), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF1F2A45), RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "💬 Примеры слов ИИ-персонажа:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8FA3C7),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )

                        voicePhrases.forEach { phrase ->
                            val isPlaying = currentPlayingPhrase == phrase

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isPlaying) Color(0xFF0D2421) else Color(0xFF131A2D))
                                    .border(1.dp, if (isPlaying) Color(0xFF00FFCC).copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isPlaying) {
                                            onStopPhrase()
                                        } else {
                                            onPlayPhrase(phrase)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(
                                            if (isPlaying) Color(0xFF00FFCC) else Color(0xFF24304D),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Остановить" else "Воспроизвести",
                                        modifier = Modifier.size(12.dp),
                                        tint = if (isPlaying) Color.Black else Color.White
                                    )
                                }

                                Text(
                                    text = phrase,
                                    fontSize = 11.sp,
                                    color = if (isPlaying) Color(0xFF00FFCC) else Color.White,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Normal
                                )

                                if (isPlaying) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val infiniteTransition = rememberInfiniteTransition(label = "eq")
                                        val h1 by infiniteTransition.animateFloat(
                                            initialValue = 4f,
                                            targetValue = 16f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(450, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "h1"
                                        )
                                        val h2 by infiniteTransition.animateFloat(
                                            initialValue = 12f,
                                            targetValue = 4f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(350, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "h2"
                                        )
                                        val h3 by infiniteTransition.animateFloat(
                                            initialValue = 6f,
                                            targetValue = 14f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(550, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "h3"
                                        )

                                        Box(modifier = Modifier.width(2.dp).height(h1.dp).background(Color(0xFF00FFCC)))
                                        Box(modifier = Modifier.width(2.dp).height(h2.dp).background(Color(0xFF00FFCC)))
                                        Box(modifier = Modifier.width(2.dp).height(h3.dp).background(Color(0xFF00FFCC)))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Premium visual buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDirectCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00FFCC),
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Прямой звонок",
                            modifier = Modifier.size(15.dp),
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Позвонить",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                OutlinedButton(
                    onClick = onScheduleCall,
                    border = BorderStroke(1.5.dp, Color(0xFF334366)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Запланировать входящий",
                            modifier = Modifier.size(15.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Запланировать",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorTab(viewModel: PrankViewModel, onCreatedSuccessfully: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("🤡") }
    var welcomeText by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }

    val emojis = listOf("🤡", "👮", "👵", "🧟", "👽", "🦄", "🦹", "🤵", "🤖", "🎅", "👻", "🐯")
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creator_tab")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 90.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "🛠️ ИИ-Конструктор Сценария",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color(0xFF00FFCC)
                )
                Text(
                    text = "Постройте уникального персонажа, укажите его поведение, и искусственный интеллект Gemini воплотит его в реальность!",
                    fontSize = 12.sp,
                    color = Color(0xFFBACADB),
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя персонажа (например: Бабуля Галя)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00FFCC),
                        unfocusedBorderColor = Color(0xFF24304D),
                        focusedContainerColor = Color(0xFF131A2D),
                        unfocusedContainerColor = Color(0xFF131A2D),
                        focusedLabelColor = Color(0xFF00FFCC),
                        unfocusedLabelColor = Color(0xFF8FA3C7),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            item {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Отображаемый номер (+7 (999) 555-44-33)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00FFCC),
                        unfocusedBorderColor = Color(0xFF24304D),
                        focusedContainerColor = Color(0xFF131A2D),
                        unfocusedContainerColor = Color(0xFF131A2D),
                        focusedLabelColor = Color(0xFF00FFCC),
                        unfocusedLabelColor = Color(0xFF8FA3C7),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            item {
                Text(
                    text = "Аватарка-эмодзи персонажа:", 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 13.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    emojis.forEach { emoji ->
                        val isSel = selectedEmoji == emoji
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (isSel) Color(0xFF00FFCC) else Color(0xFF131A2D),
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSel) Color(0xFF00FFCC) else Color(0xFF24304D),
                                    shape = CircleShape
                                )
                                .clickable { selectedEmoji = emoji }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 20.sp)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = welcomeText,
                    onValueChange = { welcomeText = it },
                    label = { Text("Стартовая реплика при звонке") },
                    placeholder = { Text("Например: Алло! Куда пропал кефир из холодильника?!") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00FFCC),
                        unfocusedBorderColor = Color(0xFF24304D),
                        focusedContainerColor = Color(0xFF131A2D),
                        unfocusedContainerColor = Color(0xFF131A2D),
                        focusedLabelColor = Color(0xFF00FFCC),
                        unfocusedLabelColor = Color(0xFF8FA3C7),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color(0xFF8FA3C7).copy(alpha = 0.5f),
                        unfocusedPlaceholderColor = Color(0xFF8FA3C7).copy(alpha = 0.3f)
                    )
                )
            }

            item {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Инструкция поведения для AI Gemini") },
                    placeholder = { Text("Например: Вы — обиженная бабушка, которая уверена, что звонит её внук-бездельник...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00FFCC),
                        unfocusedBorderColor = Color(0xFF24304D),
                        focusedContainerColor = Color(0xFF131A2D),
                        unfocusedContainerColor = Color(0xFF131A2D),
                        focusedLabelColor = Color(0xFF00FFCC),
                        unfocusedLabelColor = Color(0xFF8FA3C7),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color(0xFF8FA3C7).copy(alpha = 0.5f),
                        unfocusedPlaceholderColor = Color(0xFF8FA3C7).copy(alpha = 0.3f)
                    )
                )
            }
        }

        // Stick floating submit create button at bottom of window
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1324)),
            border = BorderStroke(1.dp, Color(0xFF24304D)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Button(
                onClick = {
                    if (name.trim().isEmpty() || welcomeText.trim().isEmpty() || prompt.trim().isEmpty()) {
                        Toast.makeText(context, "Заполните обязательные поля (Имя, Реплику и AI инструкцию)", Toast.LENGTH_LONG).show()
                    } else {
                        val finalPhone = if (phoneNumber.trim().isEmpty()) "+7 (---) --- -- --" else phoneNumber
                        viewModel.createCustomPranker(
                            name = name,
                            phone = finalPhone,
                            emoji = selectedEmoji,
                            welcome = welcomeText,
                            prompt = prompt
                        )
                        Toast.makeText(context, "Персонаж $name сохранен в истории!", Toast.LENGTH_SHORT).show()
                        onCreatedSuccessfully()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_pranker_submit"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00FFCC),
                    contentColor = Color.Black
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check, 
                        contentDescription = "Создать персонаж",
                        tint = Color.Black
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Создать ИИ-Пранкера", 
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryTab(viewModel: PrankViewModel, logs: List<PrankCallLog>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("history_tab")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📊 ИИ-История Звонков",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color(0xFF00FFCC)
            )

            if (logs.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearHistory() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE63946))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Очистить историю", modifier = Modifier.size(16.dp), tint = Color(0xFFE63946))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Очистить все", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE63946))
                    }
                }
            }
        }

        if (logs.isNotEmpty()) {
            // Stats Row Container card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF131A2D)
                ),
                border = BorderStroke(1.dp, Color(0xFF24304D)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalCalls = logs.size
                    val successfulPranks = logs.count { it.durationSeconds >= 10 }
                    val totalDuration = logs.sumOf { it.durationSeconds }
                    val avgDuration = if (totalCalls > 0) totalDuration / totalCalls else 0

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "📞 Вызовы", 
                            fontSize = 11.sp, 
                            color = Color(0xFF8FA3C7)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = totalCalls.toString(), 
                            fontWeight = FontWeight.Black, 
                            fontSize = 20.sp, 
                            color = Color(0xFF00FFCC)
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFF24304D)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🏆 Розыгрыши", 
                            fontSize = 11.sp, 
                            color = Color(0xFF8FA3C7)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$successfulPranks", 
                            fontWeight = FontWeight.Black, 
                            fontSize = 20.sp, 
                            color = Color(0xFF2E7D32)
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFF24304D)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "⏳ Среднее", 
                            fontSize = 11.sp, 
                            color = Color(0xFF8FA3C7)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${avgDuration}с", 
                            fontWeight = FontWeight.Black, 
                            fontSize = 20.sp, 
                            color = Color(0xFF9D4EDD)
                        )
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📭", fontSize = 48.sp)
                    Text(
                        text = "История пуста",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8FA3C7)
                    )
                    Text(
                        text = "Совершите первый шуточный звонок или запланируйте розыгрыш прямо сейчас!",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF8FA3C7).copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            val expandedConversations = remember { mutableStateMapOf<Int, Boolean>() }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs) { log ->
                    val isExpanded = expandedConversations[log.id] ?: false
                    val isPlayingVoice by viewModel.isVoicePlayingHistory.collectAsState()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF131A2D)
                        ),
                        border = BorderStroke(1.dp, if (log.isBotCall) Color(0xFF00FFCC).copy(alpha = 0.4f) else Color(0xFF1F2A45)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (log.isBotCall) Color(0xFF0D2421) else Color(0xFF1C2438),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (log.isBotCall) Color(0xFF00FFCC).copy(alpha = 0.6f) else Color(0xFF24304D),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (log.isBotCall) "🤖" else "📞", fontSize = 18.sp)
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = log.prankerName,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = Color.White
                                        )
                                        if (log.isBotCall && log.targetPhoneNumber.isNotBlank()) {
                                            Text(
                                                text = log.targetPhoneNumber,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = Color(0xFF00FFCC),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = log.outcome,
                                        fontSize = 12.sp,
                                        color = Color(0xFFBACADB)
                                    )
                                    if (log.botSoundName.isNotBlank() && log.botSoundName != "Без звука") {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "🔊 Спецэффект: ${log.botSoundName}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFB703),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Тип: ${log.scenarioName}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (log.isBotCall) Color(0xFF00FFCC) else Color(0xFF9D4EDD)
                                    )
                                }
                            }

                            if (log.isBotCall && log.recordedConversationText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Divider(color = Color(0xFF1F2A45))
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { expandedConversations[log.id] = !isExpanded },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF8FA3C7)),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Расшифровка",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isExpanded) "Скрыть расшифровку" else "Показать чат разговора",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (isPlayingVoice) {
                                                viewModel.stopRecordedPlayback()
                                            } else {
                                                viewModel.playRecordedBotCall(log.recordedConversationText)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPlayingVoice) Color(0xFFFF5252) else Color(0xFF00FFCC),
                                            contentColor = Color.Black
                                        ),
                                        modifier = Modifier.height(32.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (isPlayingVoice) Icons.Default.Close else Icons.Default.PlayArrow,
                                                contentDescription = "Озвучка",
                                                modifier = Modifier.size(14.dp),
                                                tint = Color.Black
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isPlayingVoice) "Стоп" else "🔊 Прослушать",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B101D)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF1F2A45))
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            log.recordedConversationText.split("\n")
                                                .filter { it.isNotBlank() }.forEach { line ->
                                                    Text(
                                                        text = line,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = if (line.startsWith("Пранкер", ignoreCase = true)) Color(0xFF00FFCC)
                                                                else if (line.startsWith("Эффект", ignoreCase = true)) Color(0xFFFFB703)
                                                                else Color(0xFFBACADB),
                                                        modifier = Modifier.padding(vertical = 2.dp)
                                                    )
                                                }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SoundsTab(viewModel: PrankViewModel) {
    val customSounds by viewModel.customSounds.collectAsState()
    var selectedCategory by remember { mutableStateOf("Все") }
    val categories = listOf("Все", "Роскошь", "Бабка", "Розыгрыши", "Мои звуки")

    var uploadSoundName by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Register activity file picker for audio/mp3!
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val finalName = if (uploadSoundName.trim().isNotEmpty()) uploadSoundName.trim() else "Импорт звук ${System.currentTimeMillis() % 1000}"
            viewModel.addCustomSound(finalName, uri)
            uploadSoundName = ""
            Toast.makeText(context, "Аудиофайл '$finalName' добавлен!", Toast.LENGTH_SHORT).show()
        }
    }

    val presetSounds = listOf(
        Triple("lamborghini", "🏎️ Рёв Ламборгини", "Роскошь"),
        Triple("cash_register", "💰 Звон Кэша", "Роскошь"),
        Triple("champagne", "🍾 Элитное Шампанское", "Роскошь"),
        Triple("yacht_horn", "🛥️ Гудок Супер-Яхты", "Роскошь"),
        
        Triple("grandma_sigh", "👵 Оханье Бабы Гали", "Бабка"),
        Triple("grandma_zucchini", "🗣️ Голос: 'Где кабачки?!'", "Бабка"),
        Triple("grandma_knocks", "🚪 Стук швабры в потолок", "Бабка"),
        Triple("pickle_jars", "🥫 Падение банок огурцов", "Бабка"),
        Triple("grandma_audio_hello", "👵 Аудио: 'Алло! Кто это ломится?'", "Бабка"),
        Triple("grandma_audio_deaf", "👵 Аудио: 'Какая АТС? Глуховата я'", "Бабка"),
        Triple("grandma_audio_pills", "👵 Аудио: 'Сердце прихватило, таблетки!'", "Бабка"),
        Triple("grandma_audio_scold", "👵 Аудио: 'Ироды окаянные, звонят!'", "Бабка"),
        Triple("grandma_audio_cozlik", "👵 Аудио: 'Кузя козлик удрал в огород!'", "Бабка"),
        Triple("grandma_audio_pancakes", "👵 Аудио: 'Приезжай в гости на пирожки!'", "Бабка"),
        Triple("grandma_audio_police", "👵 Аудио: 'Я заявляю в полицию!'", "Бабка"),
        
        Triple("police_siren", "🚨 Сирена ДПС", "Розыгрыши"),
        Triple("electric_shock", "⚡ Электрошокер", "Розыгрыши"),
        Triple("ghost", "👻 Спектральное Привидение", "Розыгрыши"),
        Triple("dino_roar", "🦖 Рык Динозавра", "Розыгрыши")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 90.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Main Title
        item {
            Text(
                text = "💎 Премиум Аудиодека",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color(0xFF00FFCC)
            )
            Text(
                text = "Запускайте забавные звуковые эффекты в реальном времени или загружайте свои собственные аудиоклипы устройства!",
                color = Color(0xFFBACADB),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Horizontal Category Switcher
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { cat ->
                    val isSel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) Color(0xFF00FFCC) else Color(0xFF131A2D))
                            .border(1.dp, if (isSel) Color(0xFF00FFCC) else Color(0xFF334366).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isSel) Color.Black else Color(0xFF8FA3C7)
                        )
                    }
                }
            }
        }

        // Tactile Sound Uploader Card
        if (selectedCategory == "Все" || selectedCategory == "Мои звуки") {
            item {
                var downloadUrl by remember { mutableStateOf("") }
                var isDownloading by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A2D)),
                    border = BorderStroke(1.dp, Color(0xFF00FFCC).copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "📤 Добавить свой звук в медиатеку",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF00FFCC)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Выберите локальный файл со смартфона или укажите прямую ссылку на MP3 для моментального скачивания в приложение!",
                            color = Color(0xFF8FA3C7),
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = uploadSoundName,
                            onValueChange = { uploadSoundName = it },
                            label = { Text("Название звука (необязательно)", fontSize = 11.sp) },
                            placeholder = { Text("Например: Крик кота") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00FFCC),
                                unfocusedBorderColor = Color(0xFF24304D),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Selection/Download methods
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Method 1: Local File
                            Button(
                                onClick = { audioPickerLauncher.launch("audio/*") },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF24304D),
                                    contentColor = Color.White
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = "Выбрать файл", tint = Color(0xFF00FFCC), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Выбрать файл на устройстве", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }

                            // Visual "OR" divider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Divider(modifier = Modifier.weight(1f), color = Color(0xFF24304D), thickness = 0.5.dp)
                                Text("ИЛИ СКАЧАТЬ ПО ССЫЛКЕ", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8FA3C7), modifier = Modifier.padding(horizontal = 8.dp))
                                Divider(modifier = Modifier.weight(1f), color = Color(0xFF24304D), thickness = 0.5.dp)
                            }

                            // Method 2: Link Downloader
                            OutlinedTextField(
                                value = downloadUrl,
                                onValueChange = { downloadUrl = it },
                                label = { Text("Прямая веб-ссылка на MP3 файл", fontSize = 11.sp) },
                                placeholder = { Text("https://example.com/sound.mp3") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF00FFCC),
                                    unfocusedBorderColor = Color(0xFF24304D),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = {
                                    if (downloadUrl.trim().isEmpty()) {
                                        Toast.makeText(context, "Пожалуйста, введите корректную ссылку!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isDownloading = true
                                    viewModel.downloadAndAddCustomSound(uploadSoundName, downloadUrl) { success, message ->
                                        isDownloading = false
                                        if (success) {
                                            uploadSoundName = ""
                                            downloadUrl = ""
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    }
                                },
                                enabled = !isDownloading,
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00FFCC),
                                    contentColor = Color.Black,
                                    disabledContainerColor = Color(0xFF131A2D),
                                    disabledContentColor = Color.DarkGray
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (isDownloading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Идет скачивание...", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    } else {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Скачать", tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Скачать и импортировать в Мои звуки", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Soundboard Presets title
        if (selectedCategory != "Мои звуки") {
            item {
                Text(
                    text = "🔔 Доступные пресеты (${presetSounds.filter { selectedCategory == "Все" || it.third == selectedCategory }.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }

            // Grid or list of presets
            val filteredPresets = presetSounds.filter { selectedCategory == "Все" || it.third == selectedCategory }
            items(filteredPresets) { (id, title, cat) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1324)),
                    border = BorderStroke(1.dp, Color(0xFF1F2A45)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Категория: $cat",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF00FFCC)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Test Play Button
                            IconButton(
                                onClick = { viewModel.playPresetSound(id) },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF131A2D))
                                    .border(1.dp, Color(0xFF24304D), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Прослушать эффект",
                                    tint = Color(0xFF00FFCC)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom uploads list
        if (selectedCategory == "Все" || selectedCategory == "Мои звуки") {
            item {
                Text(
                    text = "📁 Ваши загруженные файлы (${customSounds.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (customSounds.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF131A2D), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFF1F2A45), RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Список пуст",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8FA3C7)
                            )
                            Text(
                                text = "Загрузите свой первый аудиофайл выше!",
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = Color(0xFF8FA3C7).copy(alpha = 0.6f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            } else {
                items(customSounds) { sound ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1324)),
                        border = BorderStroke(1.dp, Color(0xFF1F2A45)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🎵 ${sound.name}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "URI: " + sound.uriString.takeLast(32),
                                    fontSize = 9.sp,
                                    color = Color(0xFFBACADB).copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Play Custom Sound
                                IconButton(
                                    onClick = { viewModel.playCustomSound(sound.uriString) },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF131A2D))
                                        .border(1.dp, Color(0xFF24304D), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Воспроизвести",
                                        tint = Color(0xFF00FFCC)
                                    )
                                }

                                // Delete sound item
                                IconButton(
                                    onClick = { 
                                        viewModel.stopCustomSound()
                                        viewModel.deleteCustomSound(sound.id) 
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF211319))
                                        .border(1.dp, Color(0xFF3A1A22), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Удалить звук",
                                        tint = Color(0xFFE63946)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
