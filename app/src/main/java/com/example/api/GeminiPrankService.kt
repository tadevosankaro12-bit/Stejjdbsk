package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class MoshiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class MoshiContent(
    val parts: List<MoshiPart>
)

@JsonClass(generateAdapter = true)
data class MoshiGenerationConfig(
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val topK: Int = 40,
    val maxOutputTokens: Int = 100
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<MoshiContent>,
    val systemInstruction: MoshiContent? = null,
    val generationConfig: MoshiGenerationConfig? = MoshiGenerationConfig()
)

@JsonClass(generateAdapter = true)
data class MoshiCandidate(
    val content: MoshiContent?
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<MoshiCandidate>?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val apiService: GeminiApiService by lazy {
        retrofit.create(GeminiApiService::class.java)
    }
}

class GeminiManager {
    suspend fun generatePrankResponse(systemPrompt: String, userUtterance: String, conversationHistory: List<Pair<String, String>> = emptyList()): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Safe simulated fallback if client has no API key entered yet! Keep UI running beautifully!
            return getSimulatedFallback(systemPrompt, userUtterance)
        }

        // Construct conversation turns
        val contentList = mutableListOf<MoshiContent>()
        
        // Feed historical logs for context context: P1 user, P2 assistant
        conversationHistory.forEach { (role, txt) ->
            contentList.add(MoshiContent(parts = listOf(MoshiPart(text = "$role: $txt"))))
        }
        
        // Add current conversational turn
        contentList.add(MoshiContent(parts = listOf(MoshiPart(text = "Пользователь сказал: $userUtterance"))))

        val requestBody = GeminiRequest(
            contents = contentList,
            systemInstruction = MoshiContent(parts = listOf(MoshiPart(text = systemPrompt))),
            generationConfig = MoshiGenerationConfig()
        )

        return try {
            val response = RetrofitClient.apiService.generateContent(apiKey, requestBody)
            val generatedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            cleanUpResponse(generatedText ?: getSimulatedFallback(systemPrompt, userUtterance))
        } catch (e: Exception) {
            e.printStackTrace()
            getSimulatedFallback(systemPrompt, userUtterance)
        }
    }

    private fun cleanUpResponse(raw: String): String {
        // Just remove asterisks, hash marks, code blocks, md formatting, etc.
        return raw.replace(Regex("[*#_`]"), "").trim()
    }

    private fun getSimulatedFallback(systemPrompt: String, userUtterance: String): String {
        // Highly amusing localized context fallbacks in Russian based on keys inside the system prompt!
        val prompt = systemPrompt.lowercase()
        return when {
            prompt.contains("сосед") -> {
                val phrases = listOf(
                    "Так, мне некогда ваши сказки слушать! Либо вы выключаете перфоратор, либо я иду за участковым!",
                    "Да ладно вам отмазываться! Я прекрасно слышу, как у меня штукатурка сыпется прямо в кофе!",
                    "Какие соседи? Я живу прямо под вами! Перекройте вентиль немедленно!",
                    "У меня хрустальная люстра звенит, как будильник! Прекратите бегать!"
                )
                phrases.random()
            }
            prompt.contains("курьер") || prompt.contains("самокат") -> {
                val phrases = listOf(
                    "Ничего не знаю, в заказе написано: доставить прямо под дверь! Пожалуйста, продиктуйте код домофона.",
                    "Тут двадцать коробок! Если вы не заберёте, меня оштрафуют, а коты съедят всю ветчину!",
                    "Ой, а это не Сиреневый бульвар дом 5? А где я тогда нахожусь у какого подъезда?",
                    "Ладно, кушайте тогда пиццу, она же остынет! Я оставляю у консьержа."
                )
                phrases.random()
            }
            prompt.contains("радио") || prompt.contains("лотере") -> {
                val phrases = listOf(
                    "Ха-ха-ха! Отличный ответ, наши слушатели в восторге! Но давайте серьезно: готовы забрать ключи?",
                    "Внимание, вопрос на засыпку: сколько иголок у розового дикобраза? Подумайте хорошенько!",
                    "Потрясающе! Вы выиграли сертификат на годовой запас мятных пряников и уши от осла! Рады?",
                    "Оставайтесь на линии, звукорежиссер оформляет ваши паспортные данные для получения машины!"
                )
                phrases.random()
            }
            prompt.contains("инспектор") || prompt.contains("гибдд") -> {
                val phrases = listOf(
                    "Гражданин, ваши объяснения к протоколу не пришьешь. Почему ехали по тротуару задом наперед?",
                    "Так, ваши документы на кота предъявите. Почему он гуляет по проезжей части без номеров и шлема?",
                    "Я вижу выпитый чай в вашем голосе! Прошу пройти проверку на милость!",
                    "Штраф составит три мешка сушек и пакет корма. Согласны на месте урегулировать?"
                )
                phrases.random()
            }
            prompt.contains("шпион") || prompt.contains("агент") -> {
                val phrases = listOf(
                    "Слушайте меня внимательно. Печенька с черникой уничтожена. Код красный! Срочно бегите в лопухи!",
                    "Вас ведут пять шпионов под прикрытием бабушек. Сделайте вид, что покупаете кефир у дома!",
                    "Секретная фраза принята. Отправляю почтового голубя с дальнейшими инструкциями.",
                    "Если вас спросят, то коробка под диваном — это просто стратегический запас макарон!"
                )
                phrases.random()
            }
            else -> {
                val general = listOf(
                    "Алло! Да-да, вас плохо слышно! Кто это говорит вообще?",
                    "Так, подождите минутку, у меня тут суп убегает... Ну так что вы там рассказывали?",
                    "Да вы что! Невероятно! Ну-ка повторите еще раз погромче!",
                    "Ахаха, классный ответ! Но мы так дела не решим, давайте по существу!"
                )
                general.random()
            }
        }
    }

    suspend fun generateBotPrankCallConversation(
        scenarioName: String,
        soundName: String,
        targetNumber: String
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val cleanSoundName = if (soundName.isEmpty()) "без спецэффектов" else soundName
        val systemPrompt = """
            Вы — креативный сценарист пранков. Сгенерируйте смешной, уморительный и очень реалистичный диалог телефонного пранка на русском языке.
            Звонок совершается пранк-ботом на номер $targetNumber.
            Один из участников — Пранкер (сценарий: '$scenarioName'). 
            Также в разговоре используется звуковой эффект: '$cleanSoundName'.
            Второй участник — Жертва по имени Абонент (или Бабушка, если сценарий 'Баба Галя').
            Каждая сторона должна сказать по 4-5 коротких, живых реплик.
            Диалог должен звучать очень естественно, с паузами, удивлением, недопониманием и юмором.
            Выведите результат строго в виде списка реплик, где каждая строка начинается строго с 'Пранкер: ' или 'Абонент: ' или 'Эффект: [$cleanSoundName]'. Каждую фразу пишите с новой строки. Не пишите никаких вступлений или заключений, только реплики!
        """.trimIndent()

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return getSimulatedBotCall(scenarioName, cleanSoundName, targetNumber)
        }

        val contentList = listOf(
            MoshiContent(parts = listOf(MoshiPart(text = "Создай пранк-диалог для сценария: $scenarioName, звук: $cleanSoundName, номер: $targetNumber")))
        )

        val requestBody = GeminiRequest(
            contents = contentList,
            systemInstruction = MoshiContent(parts = listOf(MoshiPart(text = systemPrompt))),
            generationConfig = MoshiGenerationConfig(maxOutputTokens = 350, temperature = 0.8f)
        )

        return try {
            val response = RetrofitClient.apiService.generateContent(apiKey, requestBody)
            val generatedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            cleanUpResponse(generatedText ?: getSimulatedBotCall(scenarioName, cleanSoundName, targetNumber))
        } catch (e: Exception) {
            e.printStackTrace()
            getSimulatedBotCall(scenarioName, cleanSoundName, targetNumber)
        }
    }

    private fun getSimulatedBotCall(scenarioName: String, soundName: String, targetNumber: String): String {
        val sc = scenarioName.lowercase()
        val s = soundName
        return when {
            sc.contains("лидия") || sc.contains("иван") || sc.contains("требует") || sc.contains("бабка_требует_бабки") -> """
                Пранкер: Алло! Ты когда мне деньги вернешь, петушара?! Это Лидия Иванна! Ты забыл что ли?!
                Абонент: Здравствуйте... Какие деньги? Какая Лидия Ивановна? Вы ошиблись!
                Пранкер: Я тебе 3 тыщи на прошлой неделе отдала из пенсии! На лекарства брал, обормотка! Слушай этот звук моей разбитой копилки!
                Эффект: [$s]
                Абонент: Бабушка, я вас не знаю, никакой я не обормот, перестаньте кричать!
                Пранкер: Дурачка мне тут включать не надо! У меня всё в ежедневнике помечено! Отдавай бабки по-хорошему!
                Абонент: Я сейчас полицию вызову за вымогательство! Что вы ко мне пристали!
                Пранкер: Я твой телефон у ЖЭКа узнала! Всё, лопается моё терпение! Завтра со сковородкой приду!
            """.trimIndent()

            sc.contains("баб") || sc.contains("галя") -> """
                Пранкер: Алло! Бабушка Галя? Это Кузя! Мемекаю тут у вас под окнами!
                Абонент: Ой, батюшки! Кузенька, золотой мой! Куда ж ты пропадал, я все кабачки перерыла!
                Пранкер: Бабуль, я тут на новом супер-транспорте рассекаю! Зацени звук мотора!
                Эффект: [$s]
                Абонент: Ась?! Что за грохот, милок? Это у тебя коза так ревёт или таз медный упал? Алло!
                Пранкер: Козлик вырос и стал гоночным! Приеду за кабачками на вертолёте!
                Абонент: Ой, господи боже мой, грехи-то какие! Кузя, ты ли это?! Возвращайся домой, оладушек напекла!
            """.trimIndent()

            sc.contains("сосед") || sc.contains("квартир") -> """
                Пранкер: Алло! Это из пятой квартиры беспокоят! Вы почему у себя в коридоре бассейн устроили?
                Абонент: Какой бассейн? У нас сухо, мы чай пьём с сушками!
                Пранкер: Не врите мне! Я слышу, как у меня шторм шумит под потолком! Слушайте!
                Эффект: [$s]
                Абонент: Мужчина, вы с ума сошли? Это у вас в голове шторм или трубы гудят!
                Пранкер: Всё, вызываю МЧС и водолазов! Будем ваш шкаф штурмом брать!
                Абонент: Да идите вы со своими водолазами! Натяжной потолок сначала у себя проверьте, шутник!
            """.trimIndent()

            sc.contains("курьер") || sc.contains("доставк") || sc.contains("самокат") -> """
                Пранкер: Желаю здравствовать! Я курьер, стою на лестничной клетке. Несу вам 20 кг кабачковой икры!
                Абонент: Какая икра, мы ничего не заказывали! Вы ошиблись адресом!
                Пранкер: Как это ошиблись? Тут написано: 'Для любимой бабули на весь год'. Оплачено золотой картой! Слышите этот элитный звук оплаты?
                Эффект: [$s]
                Абонент: О боже... Неужели внучок прислал? Но 20 килограмм — мы ж лопнем!
                Пранкер: Ничего, кабачки укрепляют дух! Открывайте дверь, а то икра замерзнет на коврике!
                Абонент: Ой, сейчас-сейчас открываю... Ну надо же, сынок, спасибо большое!
            """.trimIndent()

            sc.contains("олигарх") || sc.contains("золотой") || sc.contains("рублев") -> """
                Пранкер: Алло! Слушай, это Артур Золотой с Рублёвки звонит. Хочу купить твою старую табуретку за миллион евро!
                Абонент: Что за бред? Какую табуретку, молодой человек?
                Пранкер: Обычную, деревянную! Я поставлю её на палубу своей яхты. Перевожу деньги, слушай звон монет!
                Эффект: [$s]
                Абонент: Алло, это какой-то розыгрыш? Миллион евро за стул? Вы шутите?
                Пранкер: Никаких шуток, я уже выслал личный вертолёт прямо на твой балкон! Встречай!
                Абонент: Да у нас и балкона-то приличного нет... Вертолёт он выслал, господи прости!
            """.trimIndent()

            else -> """
                Пранкер: Алло, приветствую! Звоним вам из службы хорошего настроения! Слушайте наш фирменный сигнал!
                Эффект: [$s]
                Абонент: Алло? Да-да, кто это? Что за звуки странные у вас?
                Пранкер: Это звук того, что ваш день прямо сейчас становится супер-весёлым!
                Абонент: Ха-ха, ну спасибо, конечно! А то я тут со скуки помираю!
                Пранкер: Не скучайте! Пранк-бот на связи! Всего доброго, улыбайтесь чаще!
            """.trimIndent()
        }
    }
}
