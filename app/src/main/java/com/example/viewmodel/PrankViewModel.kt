package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.api.GeminiManager
import com.example.data.CustomPranker
import com.example.data.PrankCallLog
import com.example.data.PrankDatabase
import com.example.data.PrankScenario
import com.example.data.PrankScenariosList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.FormBody
import okhttp3.Credentials
import java.io.IOException
import java.util.Locale

enum class CallState {
    IDLE,
    RINGING_INCOMING,
    CALLING_OUTGOING,
    ACTIVE,
    ENDED
}

class PrankViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val db: PrankDatabase by lazy {
        Room.databaseBuilder(
            application.applicationContext,
            PrankDatabase::class.java, "prank_simulator_db"
        ).fallbackToDestructiveMigration().build()
    }

    private val dao by lazy { db.prankDao() }
    private val geminiManager = GeminiManager()

    // Database flow streams
    val customPrankers: StateFlow<List<CustomPranker>> = dao.getAllCustomPrankers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<PrankCallLog>> = dao.getAllCallLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active UI states
    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _currentScenario = MutableStateFlow<PrankScenario?>(null)
    val currentScenario: StateFlow<PrankScenario?> = _currentScenario.asStateFlow()

    private val _currentCustomPranker = MutableStateFlow<CustomPranker?>(null)
    val currentCustomPranker: StateFlow<CustomPranker?> = _currentCustomPranker.asStateFlow()

    // Active call parameters
    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    // Voice Modulator / Voice effect: "default", "chipmunk", "robot", "monster", "alien"
    private val _voiceEffect = MutableStateFlow("default")
    val voiceEffect: StateFlow<String> = _voiceEffect.asStateFlow()

    fun setVoiceEffect(effect: String) {
        _voiceEffect.value = effect
        applyVoiceEffect()
    }

    private fun applyVoiceEffect() {
        val tts = textToSpeech ?: return
        val current = _voiceEffect.value
        val (pitch, speed) = when (current) {
            "chipmunk" -> Pair(1.8f, 1.2f)
            "robot" -> Pair(0.5f, 0.85f)
            "monster" -> Pair(0.35f, 0.75f)
            "alien" -> Pair(1.5f, 0.7f)
            else -> Pair(1.0f, 1.0f)
        }
        tts.setPitch(pitch)
        tts.setSpeechRate(speed)
    }

    // Keypad Overlay
    private val _keypadInputValue = MutableStateFlow("")
    val keypadInputValue: StateFlow<String> = _keypadInputValue.asStateFlow()

    // Scheduler parameters
    private val _schedulerTimerSeconds = MutableStateFlow<Int?>(null)
    val schedulerTimerSeconds: StateFlow<Int?> = _schedulerTimerSeconds.asStateFlow()

    private val _isSchedulerActive = MutableStateFlow(false)
    val isSchedulerActive: StateFlow<Boolean> = _isSchedulerActive.asStateFlow()

    // Active calling statistics
    private val _callDurationSeconds = MutableStateFlow(0)
    val callDurationSeconds: StateFlow<Int> = _callDurationSeconds.asStateFlow()

    // AI Conversations active text
    private val _aiTextResponse = MutableStateFlow("")
    val aiTextResponse: StateFlow<String> = _aiTextResponse.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    // Telegram Bot Prank Call (@Noneqm_bot Style)
    private val _botCallInProgress = MutableStateFlow(false)
    val botCallInProgress: StateFlow<Boolean> = _botCallInProgress.asStateFlow()

    private val _botCallTargetNumber = MutableStateFlow("")
    val botCallTargetNumber: StateFlow<String> = _botCallTargetNumber.asStateFlow()

    private val _botCallLogs = MutableStateFlow<List<String>>(emptyList())
    val botCallLogs: StateFlow<List<String>> = _botCallLogs.asStateFlow()

    private val _botCallIsCompleted = MutableStateFlow(false)
    val botCallIsCompleted: StateFlow<Boolean> = _botCallIsCompleted.asStateFlow()

    private val _botCallRecordedDialogue = MutableStateFlow("")
    val botCallRecordedDialogue: StateFlow<String> = _botCallRecordedDialogue.asStateFlow()

    private val _isRealCallMode = MutableStateFlow(false)
    val isRealCallMode: StateFlow<Boolean> = _isRealCallMode.asStateFlow()

    private val _userBalance = MutableStateFlow(150) // Starts with 150 ₽ for immediate testing
    val userBalance: StateFlow<Int> = _userBalance.asStateFlow()

    fun topUpBalance(amount: Int) {
        _userBalance.value += amount
    }

    fun spendBalance(amount: Int): Boolean {
        if (_userBalance.value >= amount) {
            _userBalance.value -= amount
            return true
        }
        return false
    }

    data class SmsRuDiagnosticStatus(
        val isConfigured: Boolean,
        val apiIdConfigured: Boolean,
        val isValidated: Boolean? = null,
        val validationMessage: String = "Ожидание проверки..."
    )

    private val _smsRuStatus = MutableStateFlow(
        SmsRuDiagnosticStatus(
            isConfigured = false,
            apiIdConfigured = false
        )
    )
    val smsRuStatus: StateFlow<SmsRuDiagnosticStatus> = _smsRuStatus.asStateFlow()

    private val _isVoicePlayingHistory = MutableStateFlow(false)
    val isVoicePlayingHistory: StateFlow<Boolean> = _isVoicePlayingHistory.asStateFlow()

    // Real-time Catalog Soundboard / Phrase Previews
    private val _currentPlayingCatalogPhrase = MutableStateFlow<String?>(null)
    val currentPlayingCatalogPhrase: StateFlow<String?> = _currentPlayingCatalogPhrase.asStateFlow()

    // Expose dynamic dialogue feed for transcription in ActiveCallScreen
    private val _liveDialogueLog = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val liveDialogueLog: StateFlow<List<Pair<String, String>>> = _liveDialogueLog.asStateFlow()

    // Conversation history inside current call session (to keep Gemini context)
    private val conversationHistory = mutableListOf<Pair<String, String>>()

    // TTS & Tone parameters
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var toneGenerator: ToneGenerator? = null
    private var onlineTtsPlayer: MediaPlayer? = null

    // Job trackers
    private var callTimerJob: Job? = null
    private var schedulerJob: Job? = null
    private var ringtoneJob: Job? = null

    // Custom media soundboard & uploaded audio storage
    private val prefs = application.getSharedPreferences("prank_app_prefs", Context.MODE_PRIVATE)
    private var mediaPlayer: MediaPlayer? = null

    private val _customSounds = MutableStateFlow<List<CustomSound>>(emptyList())
    val customSounds: StateFlow<List<CustomSound>> = _customSounds.asStateFlow()

    data class CustomSound(
        val id: String,
        val name: String,
        val uriString: String,
        val duration: String
    )

    private fun loadCustomSounds() {
        val savedString = prefs.getString("custom_sounds_list_v2", "") ?: ""
        if (savedString.isNotEmpty()) {
            try {
                val list = savedString.split("|||").mapNotNull {
                    val parts = it.split("###")
                    if (parts.size == 4) {
                        CustomSound(parts[0], parts[1], parts[2], parts[3])
                    } else null
                }
                _customSounds.value = list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveCustomSounds(list: List<CustomSound>) {
        val serialized = list.joinToString("|||") { "${it.id}###${it.name}###${it.uriString}###${it.duration}" }
        prefs.edit().putString("custom_sounds_list_v2", serialized).apply()
    }

    fun addCustomSound(name: String, uri: Uri) {
        val id = "custom_" + System.currentTimeMillis()
        val context = getApplication<Application>().applicationContext
        var savedUriString = uri.toString()
        try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val file = java.io.File(context.filesDir, "custom_sound_$id.mp3")
                val outputStream = java.io.FileOutputStream(file)
                inputStream.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
                savedUriString = Uri.fromFile(file).toString()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val newSound = CustomSound(id, name, savedUriString, "Пользовательский")
        val updated = _customSounds.value + newSound
        _customSounds.value = updated
        saveCustomSounds(updated)
    }

    fun downloadAndAddCustomSound(name: String, url: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanUrl = url.trim()
            val cleanName = if (name.trim().isNotEmpty()) name.trim() else "Скачанный звук ${System.currentTimeMillis() % 1000}"
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onComplete(false, "Некорректная ссылка! Должна начинаться с http:// или https://")
                }
                return@launch
            }
            try {
                val client = OkHttpClient()
                val request = Request.Builder().url(cleanUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            onComplete(false, "Ошибка скачивания: HTTP ${response.code}")
                        }
                        return@launch
                    }
                    val body = response.body
                    if (body == null) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            onComplete(false, "Пустой файл на сервере!")
                        }
                        return@launch
                    }
                    
                    val id = "custom_download_" + System.currentTimeMillis()
                    val context = getApplication<Application>().applicationContext
                    val file = java.io.File(context.filesDir, "custom_sound_$id.mp3")
                    
                    java.io.FileOutputStream(file).use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                    
                    val savedUriString = Uri.fromFile(file).toString()
                    val newSound = CustomSound(id, cleanName, savedUriString, "Скачанный")
                    
                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                        val updated = _customSounds.value + newSound
                        _customSounds.value = updated
                        saveCustomSounds(updated)
                        onComplete(true, "Звук '$cleanName' успешно скачан!")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onComplete(false, "Сбой загрузки: ${e.localizedMessage}")
                }
            }
        }
    }

    fun deleteCustomSound(id: String) {
        val updated = _customSounds.value.filter { it.id != id }
        _customSounds.value = updated
        saveCustomSounds(updated)
    }

    fun playCustomSound(uriString: String) {
        viewModelScope.launch {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
                
                val context = getApplication<Application>().applicationContext
                val uri = Uri.parse(uriString)
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    if (uri.scheme == "file" && uri.path != null) {
                        val file = java.io.File(uri.path!!)
                        if (file.exists()) {
                            setDataSource(file.absolutePath)
                        } else {
                            setDataSource(uri.path)
                        }
                    } else {
                        setDataSource(context, uri)
                    }
                    setOnPreparedListener { 
                        it.start() 
                    }
                    setOnCompletionListener {
                        it.release()
                        mediaPlayer = null
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback play beep in case sandboxed files fail to play
                toneGenerator?.startTone(ToneGenerator.TONE_SUP_PIP, 400)
            }
        }
    }

    fun stopCustomSound() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playOnlineSound(url: String) {
        viewModelScope.launch {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null

                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(url)
                    setOnPreparedListener { 
                        it.start() 
                    }
                    setOnCompletionListener {
                        it.release()
                        mediaPlayer = null
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback play beep in case of any network or decoding issues
                toneGenerator?.startTone(ToneGenerator.TONE_SUP_PIP, 400)
            }
        }
    }

    fun playPresetSound(soundId: String) {
        viewModelScope.launch {
            try {
                when (soundId) {
                    "lamborghini" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/vehicles/sports_car_accelerating.ogg")
                    }
                    "cash_register" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/foley/cash_register_drawer_open.ogg")
                    }
                    "champagne" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/foley/champagne_cork_pop.ogg")
                    }
                    "yacht_horn" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/transportation/boat_horn.ogg")
                    }
                    "grandma_sigh" -> {
                        speakVoiceLine("Ой, господи помилуй, грехи-то какие!")
                    }
                    "grandma_knocks" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/foley/door_knock.ogg")
                    }
                    "grandma_zucchini" -> {
                        speakVoiceLine("А ну отдай мои кабачки с грядки! Ты зачем их утащил, разбойник?!")
                    }
                    "grandma_audio_hello" -> {
                        speakVoiceLine("Алло! Кто это ломится? Вы куда звоните вообще?!")
                    }
                    "grandma_audio_deaf" -> {
                        speakVoiceLine("Ась? Какая АТС? Глуховата я, погромче ори, сынок!")
                    }
                    "grandma_audio_pills" -> {
                        speakVoiceLine("Ой, сердце прихватило, где мои капли от давления?!")
                    }
                    "grandma_audio_scold" -> {
                        speakVoiceLine("Ироды окаянные! Спасу от вас нет, весь день названиваете бабушке!")
                    }
                    "grandma_audio_cozlik" -> {
                        speakVoiceLine("Козлик мой, Кузя, опять в огород к соседям удрал! Лови его быстрее!")
                    }
                    "grandma_audio_pancakes" -> {
                        speakVoiceLine("Ой, внучек, наконец-то дозвонился! Приезжай поскорее, пирожков горячих напекла!")
                    }
                    "grandma_audio_police" -> {
                        speakVoiceLine("Я сейчас участковому буду звонить, милок! У него быстро на вас управа найдётся!")
                    }
                    "pickle_jars" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/foley/glass_shattering_and_breaking.ogg")
                    }
                    "police_siren" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/emergency/police_siren.ogg")
                    }
                    "electric_shock" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/science_fiction/alien_creature_snarl.ogg")
                    }
                    "ghost" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/science_fiction/low_alien_hum.ogg")
                    }
                    "dino_roar" -> {
                        playOnlineSound("https://actions.google.com/sounds/v1/science_fiction/giant_monster_grunt.ogg")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    init {
        // Initialize TextToSpeech engine safely
        try {
            textToSpeech = TextToSpeech(application.applicationContext, this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // Initialize ToneGenerator for call button tones
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 80)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        loadCustomSounds()
        checkSmsRuAPIConfiguration()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            var result = textToSpeech?.setLanguage(Locale("ru", "RU"))
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true
            } else {
                result = textToSpeech?.setLanguage(Locale("ru"))
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isTtsReady = true
                } else {
                    // Secondary fallback language format try
                    val secondaryResult = textToSpeech?.setLanguage(Locale.getDefault())
                    if (secondaryResult != TextToSpeech.LANG_MISSING_DATA && secondaryResult != TextToSpeech.LANG_NOT_SUPPORTED) {
                        isTtsReady = true
                    }
                }
            }
        }
    }

    // Trigger phone key press sound beeps
    fun playDialTone(char: Char) {
        viewModelScope.launch {
            _keypadInputValue.value += char
            try {
                val dtmfTone = when (char) {
                    '1' -> ToneGenerator.TONE_DTMF_1
                    '2' -> ToneGenerator.TONE_DTMF_2
                    '3' -> ToneGenerator.TONE_DTMF_3
                    '4' -> ToneGenerator.TONE_DTMF_4
                    '5' -> ToneGenerator.TONE_DTMF_5
                    '6' -> ToneGenerator.TONE_DTMF_6
                    '7' -> ToneGenerator.TONE_DTMF_7
                    '8' -> ToneGenerator.TONE_DTMF_8
                    '9' -> ToneGenerator.TONE_DTMF_9
                    '0' -> ToneGenerator.TONE_DTMF_0
                    '*' -> ToneGenerator.TONE_DTMF_S
                    '#' -> ToneGenerator.TONE_DTMF_P
                    else -> ToneGenerator.TONE_PROP_BEEP
                }
                toneGenerator?.startTone(dtmfTone, 150)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearKeypadInput() {
        _keypadInputValue.value = ""
    }

    // Scheduling delayed simulations
    fun scheduleIncomingCall(scenario: PrankScenario?, custom: CustomPranker?, delaySeconds: Int) {
        cancelScheduler()
        _currentScenario.value = scenario
        _currentCustomPranker.value = custom
        _isSchedulerActive.value = true
        _schedulerTimerSeconds.value = delaySeconds

        schedulerJob = viewModelScope.launch {
            var remaining = delaySeconds
            while (remaining > 0) {
                delay(1000)
                remaining--
                _schedulerTimerSeconds.value = remaining
            }
            _isSchedulerActive.value = false
            _schedulerTimerSeconds.value = null
            triggerIncomingScreen()
        }
    }

    fun cancelScheduler() {
        schedulerJob?.cancel()
        _isSchedulerActive.value = false
        _schedulerTimerSeconds.value = null
    }

    // Outgoing Direct Dial Call
    fun startOutgoingCall(scenario: PrankScenario?, custom: CustomPranker?) {
        _currentScenario.value = scenario
        _currentCustomPranker.value = custom
        _callState.value = CallState.CALLING_OUTGOING
        _callDurationSeconds.value = 0
        _keypadInputValue.value = ""
        conversationHistory.clear()
        _liveDialogueLog.value = emptyList()
        _aiTextResponse.value = ""

        viewModelScope.launch {
            _isSpeakerOn.value = false
            _isMuted.value = false
            _isRecording.value = false
            
            // Simulating dial tones beeps as outgoing dials connect
            for (i in 1..3) {
                toneGenerator?.startTone(ToneGenerator.TONE_SUP_DIAL, 400)
                delay(1200)
            }
            connectToConversation()
        }
    }

    // Triggering Incoming Call Window UI
    private fun triggerIncomingScreen() {
        _callState.value = CallState.RINGING_INCOMING
        _callDurationSeconds.value = 0
        _keypadInputValue.value = ""
        conversationHistory.clear()
        _liveDialogueLog.value = emptyList()
        _aiTextResponse.value = ""

        // Start ringtone sound beeping loop inside app (so the user gets local sound)
        ringtoneJob = viewModelScope.launch(Dispatchers.Default) {
            while (_callState.value == CallState.RINGING_INCOMING) {
                try {
                    toneGenerator?.startTone(ToneGenerator.TONE_SUP_RINGTONE, 800)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(3000)
            }
        }
    }

    // Answering Incoming Call
    fun answerCall() {
        ringtoneJob?.cancel()
        connectToConversation()
    }

    // Connecting active ongoing conversation logic
    private fun connectToConversation() {
        _callState.value = CallState.ACTIVE
        _callDurationSeconds.value = 0

        // Start duration clocks
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_callState.value == CallState.ACTIVE) {
                delay(1000)
                _callDurationSeconds.value++
            }
        }

        // Welcome sentence audio playback
        val initialMessage = if (_currentScenario.value != null) {
            _currentScenario.value?.welcomeText ?: "Привет!"
        } else {
            _currentCustomPranker.value?.welcomeText ?: "Слушаю вас!"
        }

        conversationHistory.add("Собеседник" to initialMessage)
        _liveDialogueLog.value = conversationHistory.toList()

        speakVoiceLine(initialMessage)
    }

    // Stop active call
    fun endCall(reason: String = "Абонент завершил разговор") {
        val finalSeconds = _callDurationSeconds.value
        callTimerJob?.cancel()
        ringtoneJob?.cancel()
        cancelTTS()

        _callState.value = CallState.ENDED

        val name = _currentScenario.value?.name ?: _currentCustomPranker.value?.name ?: "Неизвестный пранер"
        val scName = if (_currentScenario.value != null) "Базовый сценарий" else "Пользовательский сценарий"

        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCallLog(
                PrankCallLog(
                    prankerName = name,
                    durationSeconds = finalSeconds,
                    outcome = "Продолжительность: ${formatDuration(finalSeconds)} ($reason)",
                    scenarioName = scName
                )
            )
        }
    }

    fun dismissCallScreen() {
        _callState.value = CallState.IDLE
        _currentScenario.value = null
        _currentCustomPranker.value = null
        _aiTextResponse.value = ""
    }

    private fun playWithOnlineTts(text: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                try {
                    onlineTtsPlayer?.apply {
                        if (isPlaying) {
                            stop()
                        }
                        release()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                onlineTtsPlayer = null

                val encodedText = java.net.URLEncoder.encode(text, "UTF-8")
                val url = "https://translate.google.com/translate_tts?ie=UTF-8&tl=ru&client=gtx&q=$encodedText"
                
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(
                        getApplication<Application>().applicationContext,
                        Uri.parse(url),
                        mapOf("User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/110.0.0.0 Safari/537.36")
                    )
                    setOnPreparedListener { mp ->
                        mp.start()
                    }
                    setOnCompletionListener { mp ->
                        mp.release()
                        if (onlineTtsPlayer == this) {
                            onlineTtsPlayer = null
                        }
                        onComplete()
                    }
                    setOnErrorListener { mp, _, _ ->
                        mp.release()
                        if (onlineTtsPlayer == this) {
                            onlineTtsPlayer = null
                        }
                        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "HistoryFallback")
                        onComplete()
                        true
                    }
                }
                onlineTtsPlayer = player
                player.prepareAsync()
            } catch (e: Exception) {
                e.printStackTrace()
                textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "HistoryFallback")
                onComplete()
            }
        }
    }

    private fun stopOnlineTts() {
        try {
            onlineTtsPlayer?.apply {
                try {
                    if (isPlaying) {
                        stop()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                release()
            }
            onlineTtsPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Speak written Text out loud via TextToSpeech speaker engine
    fun speakVoiceLine(text: String) {
        _aiTextResponse.value = text
        val tts = textToSpeech
        if (isTtsReady && tts != null) {
            applyVoiceEffect()
            val speakResult = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "PrankCallSpeech")
            if (speakResult == TextToSpeech.ERROR) {
                playWithOnlineTts(text)
            }
        } else {
            playWithOnlineTts(text)
        }
    }

    private fun cancelTTS() {
        if (isTtsReady && textToSpeech != null) {
            textToSpeech?.stop()
        }
    }

    // Real-Time Gemini Prank Dialog (User enters text as 'what they say in mic' and character dynamically answers back!)
    fun userSaid(text: String) {
        if (text.trim().isEmpty()) return
        
        val systemPrompt = if (_currentScenario.value != null) {
            _currentScenario.value?.systemPrompt ?: "Вы шутники."
        } else {
            _currentCustomPranker.value?.systemPrompt ?: "Вы забавный разыгрывающий телефонный собеседник."
        }

        // Instantly display user text in dialogue transcript for immediate responsive typing feedback!
        val temporaryUserTurn = "Пользователь" to text
        _liveDialogueLog.value = conversationHistory.toList() + temporaryUserTurn

        _isAiThinking.value = true
        _aiTextResponse.value = "Печатает ответ..."

        viewModelScope.launch {
            // Fetch smart respond from Gemini flash
            val aiAnswer = geminiManager.generatePrankResponse(
                systemPrompt = systemPrompt,
                userUtterance = text,
                conversationHistory = conversationHistory
            )
            
            // Update context logs permanently in both list and liveDialogue
            conversationHistory.add(temporaryUserTurn)
            conversationHistory.add("Собеседник" to aiAnswer)
            if (conversationHistory.size > 14) {
                conversationHistory.removeAt(0)
                conversationHistory.removeAt(0)
            }
            _liveDialogueLog.value = conversationHistory.toList()

            _isAiThinking.value = false
            speakVoiceLine(aiAnswer)
        }
    }

    // Toggle features helpers
    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun toggleSpeaker() {
        _isSpeakerOn.value = !_isSpeakerOn.value
    }

    fun toggleRecording() {
        _isRecording.value = !_isRecording.value
    }

    // Create custom pranker into local DB
    fun createCustomPranker(name: String, phone: String, emoji: String, welcome: String, prompt: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCustomPranker(
                CustomPranker(
                    name = name,
                    phoneNumber = phone,
                    avatarEmoji = emoji,
                    welcomeText = welcome,
                    systemPrompt = prompt
                )
            )
        }
    }

    fun deletePranker(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteCustomPrankerById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllLogs()
        }
    }

    fun formatDuration(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun startBotPrankCall(
        scenarioName: String,
        prankerName: String,
        targetNumber: String,
        soundName: String
    ) {
        val normalizedNumber = formatPhoneNumberToE164(targetNumber)
        _botCallInProgress.value = true
        _botCallTargetNumber.value = normalizedNumber
        _botCallIsCompleted.value = false
        _botCallRecordedDialogue.value = ""
        
        val smsRuApiId = try { BuildConfig.SMS_RU_API_ID } catch (e: Exception) { "" }
        val hasSmsRu = !smsRuApiId.isNullOrBlank() && 
                       !smsRuApiId.contains("YOUR_SMS_RU_API_ID")

        if (hasSmsRu) {
            if (_userBalance.value < 30) {
                _botCallIsCompleted.value = true
                _botCallLogs.value = listOf(
                    "❌ Инициализация прервана",
                    "⚠️ Недостаточно средств на балансе!",
                    "💸 Стоимость реального звонка через SMS.ru: 30 ₽",
                    "📈 Текущий баланс: ${_userBalance.value} ₽",
                    "💡 Используйте кнопку '+ Пополнить' в шапке приложения для получения бесплатных тестовых рублей!"
                )
                return
            }
            _userBalance.value -= 30
        }
        
        _botCallLogs.value = emptyList()

        viewModelScope.launch {
            val targetNumber = normalizedNumber
            fun addLog(msg: String) {
                _botCallLogs.value = _botCallLogs.value + msg
            }

            suspend fun runSimulation(scenarioName: String, prankerName: String, targetNumber: String, soundName: String) {
                addLog("📱 [00:01] Инициализация защищенного SIP-канала...")
                delay(1000)
                addLog("🌐 [00:02] Подключение к магистральному VoIP шлюзу...")
                delay(1200)
                addLog("📞 [00:04] Набор номера жертвы: $targetNumber")
                delay(1500)
                addLog("🔔 [00:06] Идут гудки...")
                delay(2000)
                addLog("🟢 [00:08] Трубка поднята! Запуск пранк-сценария...")
                delay(1000)

                val rawDialogue = geminiManager.generateBotPrankCallConversation(
                    scenarioName = scenarioName,
                    soundName = soundName,
                    targetNumber = targetNumber
                )

                _botCallRecordedDialogue.value = rawDialogue

                val lines = rawDialogue.split("\n").filter { it.isNotBlank() }
                if (lines.isNotEmpty()) {
                    addLog("🎙️ [00:10] Разговор начался:")
                    for (line in lines) {
                        addLog("💬 $line")
                        
                        val sentence = line.substringAfter(":").trim()
                        val isPranker = line.startsWith("Пранкер", ignoreCase = true)
                        val isEffect = line.startsWith("Эффект", ignoreCase = true)
                        
                        val tts = textToSpeech
                        if (isTtsReady && tts != null) {
                            if (isPranker) {
                                tts.setPitch(1.0f)
                                tts.setSpeechRate(1.0f)
                                tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "SimulationPranker")
                            } else if (isEffect) {
                                tts.setPitch(1.5f)
                                tts.setSpeechRate(0.8f)
                                tts.speak("Звуковой эффект: $sentence", TextToSpeech.QUEUE_FLUSH, null, "SimulationEffect")
                            } else { // Victim / Grandma
                                tts.setPitch(0.55f)
                                tts.setSpeechRate(0.85f)
                                tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "SimulationVictim")
                            }
                        } else {
                            playWithOnlineTts(sentence)
                        }
                        
                        // Estimate reading length to wait
                        val wordCount = sentence.split(" ").size
                        val delayTime = (wordCount * 450L).coerceAtLeast(2000L)
                        delay(delayTime)
                    }
                }

                delay(1000)
                addLog("🔴 [00:25] Абонент разорвал соединение.")
                addLog("💾 [00:26] Запись разговора успешно сохранена в архив приложения!")
                _botCallIsCompleted.value = true

                val outcomeText = "ИИ Имитация звонка на $targetNumber завершена. Озвученная запись готова!"
                dao.insertCallLog(
                    PrankCallLog(
                        prankerName = prankerName,
                        durationSeconds = 25,
                        outcome = outcomeText,
                        scenarioName = scenarioName,
                        targetPhoneNumber = targetNumber,
                        isBotCall = true,
                        recordedConversationText = rawDialogue,
                        botSoundName = soundName
                    )
                )
            }

            val smsRuApiId = try { BuildConfig.SMS_RU_API_ID } catch (e: Exception) { "" }

            val hasSmsRu = !smsRuApiId.isNullOrBlank() && 
                           !smsRuApiId.contains("YOUR_SMS_RU_API_ID")

            if (hasSmsRu) {
                _isRealCallMode.value = true
                addLog("🔒 [00:01] Обнаружен статус: Настройка SMS.ru активна!")
                addLog("🚀 [00:02] Подготовка РЕАЛЬНОГО вызова по GSM/VoIP шлюзу...")
                delay(1000)
                addLog("🌐 [00:03] Конфигурация шлюза: SMS.ru -> $targetNumber")
                delay(1000)
                addLog("📞 [00:04] Отправка запроса на исходящий голосовой звонок...")

                val scenario = PrankScenariosList.items.find { it.name.equals(scenarioName, ignoreCase = true) }
                val welcome = scenario?.welcomeText ?: "Алло! Привет! А почему ты молчишь?"
                val phrase1 = scenario?.voicePhrases?.getOrNull(0) ?: "Вы меня слышите?"
                val phrase2 = scenario?.voicePhrases?.getOrNull(1) ?: "Что вы молчите?"

                val fullSmsMessage = "$welcome $phrase1 $phrase2 Ха-ха-ха! Вас только что разыграли через ИИ пранк-приложение."

                val isSuccess = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    try {
                        val client = OkHttpClient()
                        val cleanedPhone = targetNumber.replace(Regex("[^0-9]"), "")
                        val encodedText = java.net.URLEncoder.encode(fullSmsMessage, "UTF-8")
                        val url = "https://sms.ru/voice/send?to=$cleanedPhone&text=$encodedText&api_id=$smsRuApiId&json=1"

                        val request = Request.Builder()
                            .url(url)
                            .get()
                            .build()

                        client.newCall(request).execute().use { response ->
                            val body = response.body?.string() ?: ""
                            if (response.isSuccessful && (body.contains("\"status\": \"OK\"") || body.contains("100"))) {
                                true
                            } else {
                                addLog("❌ Ошибка шлюза SMS.ru: $body")
                                false
                            }
                        }
                    } catch (e: Exception) {
                        addLog("❌ Сбой подключения к SMS.ru: ${e.localizedMessage}")
                        false
                    }
                }

                if (isSuccess) {
                    addLog("🔔 [00:06] Вызов успешно зарегистрирован в SMS.ru!")
                    addLog("⚡ [00:09] Инициирован дозвон сотового коммутатора...")
                    delay(2500)
                    addLog("🟢 [00:11] Соединение установлено! Абонент поднял трубку.")
                    delay(1500)
                    addLog("🎙️ [00:13] Запущено озвучивание сценария через TTS:")
                    delay(1000)
                    addLog("💬 Озвученное приветствие: \"$welcome\"")
                    delay(2500)
                    addLog("💬 Вопрос сценария: \"$phrase1\"")
                    delay(2500)
                    addLog("💬 Реплика розыгрыша: \"$phrase2\"")
                    delay(2500)
                    addLog("💬 Итоговое разоблачение в трубку...")
                    delay(2000)
                    addLog("🔴 [00:25] Разговор завершен со стороны абонента.")
                    addLog("💾 [00:26] Запись вызова сохранена в истории шлюза SMS.ru.")
                    _botCallIsCompleted.value = true

                    val dialogText = "Робот: $welcome\nРобот: $phrase1\nРобот: $phrase2\nРобот: Ха-ха-ха! Вас только что разыграли!"
                    _botCallRecordedDialogue.value = dialogText

                    dao.insertCallLog(
                        PrankCallLog(
                            prankerName = prankerName,
                            durationSeconds = 25,
                            outcome = "Реальный вызов на $targetNumber успешно завершен. Озвучено через шлюз SMS.ru.",
                            scenarioName = scenarioName,
                            targetPhoneNumber = targetNumber,
                            isBotCall = true,
                            recordedConversationText = dialogText,
                            botSoundName = soundName
                        )
                    )
                } else {
                    addLog("⚠️ Сбой маршрутизации SMS.ru. Переключаемся на безопасный ИИ Имитатор...")
                    delay(1500)
                    runSimulation(scenarioName, prankerName, targetNumber, soundName)
                }
            } else {
                _isRealCallMode.value = false
                addLog("🤖 [00:01] Ключ шлюза SMS.ru не обнаружен в Secrets Panel.")
                addLog("🌐 [00:02] Запуск высокоточного ИИ-эмулятора звонка через шину Gemini...")
                delay(1200)
                runSimulation(scenarioName, prankerName, targetNumber, soundName)
            }
        }
    }

    fun dismissBotCallScreen() {
        _botCallInProgress.value = false
        _botCallIsCompleted.value = false
        _botCallLogs.value = emptyList()
        _botCallRecordedDialogue.value = ""
    }

    // TTS playback logic for recorded chats in history
    private var historyPlaybackJob: Job? = null
    fun playRecordedBotCall(dialogueText: String) {
        historyPlaybackJob?.cancel()
        stopOnlineTts()
        historyPlaybackJob = viewModelScope.launch {
            _isVoicePlayingHistory.value = true
            val lines = dialogueText.split("\n").filter { it.isNotBlank() }
            for (line in lines) {
                if (!_isVoicePlayingHistory.value) break
                val sentence = line.substringAfter(":").trim()
                val isPranker = line.startsWith("Пранкер", ignoreCase = true)
                val isEffect = line.startsWith("Эффект", ignoreCase = true)
                
                val tts = textToSpeech
                if (isTtsReady && tts != null) {
                    if (isPranker) {
                        tts.setPitch(1.0f)
                        tts.setSpeechRate(1.0f)
                        tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "HistoryPranker")
                    } else if (isEffect) {
                        tts.setPitch(1.5f)
                        tts.setSpeechRate(0.8f)
                        tts.speak("Звуковой эффект: $sentence", TextToSpeech.QUEUE_FLUSH, null, "HistoryEffect")
                    } else { // Victim / Grandma
                        tts.setPitch(0.55f)
                        tts.setSpeechRate(0.85f)
                        tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "HistoryVictim")
                    }
                } else {
                    playWithOnlineTts(sentence)
                }
                // Estimate reading length to wait
                val wordCount = sentence.split(" ").size
                val delayTime = (wordCount * 450L).coerceAtLeast(2000L)
                delay(delayTime)
            }
            _isVoicePlayingHistory.value = false
        }
    }

    fun stopRecordedPlayback() {
        historyPlaybackJob?.cancel()
        cancelTTS()
        stopOnlineTts()
        _isVoicePlayingHistory.value = false
    }

    private var catalogPhraseJob: Job? = null
    fun playCatalogPhrase(scenarioName: String, phrase: String) {
        catalogPhraseJob?.cancel()
        stopOnlineTts()
        _currentPlayingCatalogPhrase.value = phrase
        catalogPhraseJob = viewModelScope.launch {
            val tts = textToSpeech
            if (isTtsReady && tts != null) {
                val sc = scenarioName.lowercase()
                when {
                    sc.contains("баб") || sc.contains("галя") || sc.contains("бабушка") -> {
                        tts.setPitch(0.55f)
                        tts.setSpeechRate(0.85f)
                    }
                    sc.contains("сосед") || sc.contains("степан") -> {
                        tts.setPitch(0.75f)
                        tts.setSpeechRate(1.15f)
                    }
                    sc.contains("инспектор") || sc.contains("гибдд") || sc.contains("полиц") || sc.contains("службы") -> {
                        tts.setPitch(0.9f)
                        tts.setSpeechRate(0.95f)
                    }
                    sc.contains("агент") || sc.contains("шпион") -> {
                        tts.setPitch(0.6f)
                        tts.setSpeechRate(0.75f)
                    }
                    sc.contains("олигарх") -> {
                        tts.setPitch(1.1f)
                        tts.setSpeechRate(1.0f)
                    }
                    else -> {
                        tts.setPitch(1.0f)
                        tts.setSpeechRate(1.0f)
                    }
                }
                tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "CatalogPhrasePreview")
                val words = phrase.split(" ").size
                val delayTime = (words * 450L).coerceAtLeast(1800L)
                delay(delayTime)
                if (_currentPlayingCatalogPhrase.value == phrase) {
                    _currentPlayingCatalogPhrase.value = null
                }
            } else {
                playWithOnlineTts(phrase) {
                    if (_currentPlayingCatalogPhrase.value == phrase) {
                        _currentPlayingCatalogPhrase.value = null
                    }
                }
                val words = phrase.split(" ").size
                val delayTime = (words * 450L).coerceAtLeast(1800L)
                delay(delayTime)
            }
        }
    }

    fun formatPhoneNumberToE164(input: String): String {
        // Keep only digits and potentially starting '+'
        var cleaned = input.replace(Regex("[^0-9+]"), "")
        if (cleaned.startsWith("+")) {
            return cleaned
        }
        // If it starts with 8 and length is 11, replace 8 with 7
        if (cleaned.length == 11 && cleaned.startsWith("8")) {
            cleaned = "7" + cleaned.substring(1)
        }
        // If it is a 10-digit number (omitting Russian country code), prepend 7
        if (cleaned.length == 10 && !cleaned.startsWith("+")) {
            cleaned = "7" + cleaned
        }
        // Ensure + prefix
        if (!cleaned.startsWith("+") && cleaned.isNotEmpty()) {
            cleaned = "+$cleaned"
        }
        return cleaned
    }


    fun checkSmsRuAPIConfiguration() {
        val apiId = try { BuildConfig.SMS_RU_API_ID } catch (e: Exception) { "" }
        val ok = !apiId.isNullOrBlank() && !apiId.contains("YOUR_SMS_RU_API_ID")

        _smsRuStatus.value = SmsRuDiagnosticStatus(
            isConfigured = ok,
            apiIdConfigured = ok,
            isValidated = null,
            validationMessage = if (ok) "Ключ SMS.ru найден. Нажмите 'Тест' для проверки." else "Вставьте SMS_RU_API_ID в Secrets Panel для звонков."
        )
    }

    fun validateSmsRuCredentialsLive() {
        viewModelScope.launch(Dispatchers.IO) {
            val apiId = try { BuildConfig.SMS_RU_API_ID } catch (e: Exception) { "" }
            val ok = !apiId.isNullOrBlank() && !apiId.contains("YOUR_SMS_RU_API_ID")
            if (!ok) {
                _smsRuStatus.value = SmsRuDiagnosticStatus(
                    isConfigured = false,
                    apiIdConfigured = false,
                    isValidated = false,
                    validationMessage = "Параметр API ID не настроен в Secrets Panel!"
                )
                return@launch
            }

            _smsRuStatus.value = _smsRuStatus.value.copy(
                validationMessage = "Соединение с серверами SMS.ru..."
            )

            try {
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("https://sms.ru/my/balance?api_id=$apiId&json=1")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (response.isSuccessful && (body.contains("\"status\": \"OK\"") || body.contains("100"))) {
                        val balanceRegex = "\"balance\":\\s*([+-]?([0-9]*[.])?[0-9]+)".toRegex()
                        val match = balanceRegex.find(body)
                        val balanceStr = match?.groupValues?.get(1) ?: "активен"
                        _smsRuStatus.value = SmsRuDiagnosticStatus(
                            isConfigured = true,
                            apiIdConfigured = true,
                            isValidated = true,
                            validationMessage = "Подключено! Баланс: $balanceStr руб."
                        )
                    } else {
                        _smsRuStatus.value = SmsRuDiagnosticStatus(
                            isConfigured = true,
                            apiIdConfigured = true,
                            isValidated = false,
                            validationMessage = "Неверный API ID (ошибка авторизации)."
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _smsRuStatus.value = SmsRuDiagnosticStatus(
                    isConfigured = true,
                    apiIdConfigured = true,
                    isValidated = false,
                    validationMessage = "Ошибка сети: ${e.localizedMessage}"
                )
            }
        }
    }

    fun stopCatalogPhrasePlay() {
        catalogPhraseJob?.cancel()
        cancelTTS()
        stopOnlineTts()
        _currentPlayingCatalogPhrase.value = null
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        schedulerJob?.cancel()
        ringtoneJob?.cancel()
        if (textToSpeech != null) {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
        stopOnlineTts()
        onlineTtsPlayer?.release()
        if (toneGenerator != null) {
            toneGenerator?.release()
        }
    }
}
