package com.example.data.repository

import android.util.Log
import com.example.core.TurkishFormatters
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderMode
import com.example.data.model.DebtType
import com.example.data.model.ExpenseCategory
import com.example.data.model.FinancialSnapshot
import com.example.data.model.PendingAiAction
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiFinanceRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiParsedResponse(
    val displayText: String,
    val action: PendingAiAction?
)

class AiFinanceRepository(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    private fun createFirebaseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(SYSTEM_PROMPT)
            }
        )

    private val primaryFirebaseModel by lazy {
        createFirebaseModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackFirebaseModel by lazy {
        createFirebaseModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runFirebaseWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryFirebaseModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackFirebaseModel) }
    }

    fun buildFamilyContextSummary(snapshot: FinancialSnapshot): String {
        val m = snapshot.market
        val p = snapshot.profile
        val car = snapshot.carGoalProjection
        val assetsLine = if (snapshot.valuedAssets.isEmpty()) {
            "Henüz kayıtlı varlık yok."
        } else {
            snapshot.valuedAssets.joinToString(", ") {
                "${it.asset.name} (${it.asset.assetTypeEnum.label}: ${TurkishFormatters.formatTry(it.currentValueTry)})"
            }
        }
        return buildString {
            appendLine("[AİLE FİNANS ÖZETİ]")
            appendLine("- Aile: ${p.familyName} (${p.memberCount} kişi)")
            appendLine("- Aylık Toplam Gelir: ${TurkishFormatters.formatTry(snapshot.monthlyIncomeTry)}")
            appendLine("- Aylık Harcama: ${TurkishFormatters.formatTry(snapshot.monthlyExpensesTry)} | Aylık Taksitler: ${TurkishFormatters.formatTry(snapshot.monthlyInstallmentsTry)}")
            appendLine("- Yaşam Konfor Tamponu (%${p.comfortBufferPercent.toInt()}): ${TurkishFormatters.formatTry(snapshot.comfortBufferTry)}")
            appendLine("- Güvenli Aylık Birikim Kapasitesi: ${TurkishFormatters.formatTry(snapshot.safeMonthlySavingsTry)}")
            appendLine("- Toplam Varlık: ${TurkishFormatters.formatTry(snapshot.totalAssetsTry)} | Toplam Borç: ${TurkishFormatters.formatTry(snapshot.totalDebtTry)} | Net Servet: ${TurkishFormatters.formatTry(snapshot.netWorthTry)}")
            appendLine("- Portföy Beklenen Reel Getiri: ${TurkishFormatters.formatPercent(snapshot.weightedPortfolioRealReturnPct)}")
            appendLine("- Varlıklar: $assetsLine")
            appendLine("- Ana Hedef Bütçesi (${p.carGoalTitle}): ${TurkishFormatters.formatTry(p.carGoalTargetTry)} | Ayrılan Birikim: ${TurkishFormatters.formatTry(car.currentCarSavingsTry)} | Tahmini Tarih: ${car.estimatedDateLabel}")
            appendLine("- Güncel Ekonomi: USD/TL=${TurkishFormatters.formatNumber(m.usdTry)}, EUR/TL=${TurkishFormatters.formatNumber(m.eurTry)}, Gram Altın=${TurkishFormatters.formatTry(m.goldGramTry)}, Yıllık Enflasyon=%${TurkishFormatters.formatNumber(m.annualInflationPct, 1)}, Net Mevduat=%${TurkishFormatters.formatNumber(m.depositNetAnnualPct, 1)}, TCMB Faiz=%${TurkishFormatters.formatNumber(m.policyRatePct, 1)}")
        }
    }

    suspend fun sendChatMessage(
        userMessage: String,
        historyPairs: List<Pair<Boolean, String>>,
        snapshot: FinancialSnapshot,
        providerConfig: AiProviderConfig,
        onStreamChunk: (String) -> Unit
    ): AiParsedResponse {
        val contextHeader = buildFamilyContextSummary(snapshot)
        val enrichedPrompt = "$contextHeader\nKullanıcı Mesajı: $userMessage"

        val rawResponse = when (providerConfig.mode) {
            AiProviderMode.BUILTIN_FIREBASE -> {
                val fbHistory: List<Content> = historyPairs.takeLast(8).map { (isUser, msg) ->
                    content(if (isUser) "user" else "model") { text(msg) }
                }
                runFirebaseWithFallback { model ->
                    val chat = model.startChat(history = fbHistory)
                    val sb = StringBuilder()
                    chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onStreamChunk(stripActionBlockForDisplay(sb.toString()))
                        }
                    }
                    sb.toString()
                }
            }

            AiProviderMode.CUSTOM_GEMINI -> {
                val result = callCustomGeminiApi(
                    apiKey = providerConfig.customApiKey,
                    modelName = providerConfig.customModelName.ifBlank { "gemini-2.5-flash" },
                    systemPrompt = SYSTEM_PROMPT,
                    historyPairs = historyPairs.takeLast(8),
                    userPrompt = enrichedPrompt
                )
                onStreamChunk(stripActionBlockForDisplay(result))
                result
            }

            AiProviderMode.CUSTOM_OPENAI_COMPATIBLE -> {
                val result = callCustomOpenAiApi(
                    baseUrl = providerConfig.customBaseUrl,
                    apiKey = providerConfig.customApiKey,
                    modelName = providerConfig.customModelName.ifBlank { "gpt-4o-mini" },
                    systemPrompt = SYSTEM_PROMPT,
                    historyPairs = historyPairs.takeLast(8),
                    userPrompt = enrichedPrompt
                )
                onStreamChunk(stripActionBlockForDisplay(result))
                result
            }
        }

        return parseActionFromResponse(rawResponse)
    }

    suspend fun generateMacroBriefing(
        snapshot: FinancialSnapshot,
        providerConfig: AiProviderConfig
    ): String {
        val prompt = buildString {
            appendLine(buildFamilyContextSummary(snapshot))
            appendLine()
            appendLine("Türkiye'nin güncel enflasyon, faiz, döviz ve altın koşullarını dikkate alarak bu 3 kişilik aile için 4 kısa maddelik net ve uygulanabilir bir 'Haftalık Alım Gücü ve Yatırım Stratejisi' özeti yaz. Yatırım tavsiyesi olmadığını kısaca belirt.")
        }
        return when (providerConfig.mode) {
            AiProviderMode.BUILTIN_FIREBASE -> {
                runFirebaseWithFallback { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) sb.append(delta)
                    }
                    sb.toString()
                }
            }

            AiProviderMode.CUSTOM_GEMINI -> callCustomGeminiApi(
                apiKey = providerConfig.customApiKey,
                modelName = providerConfig.customModelName.ifBlank { "gemini-2.5-flash" },
                systemPrompt = SYSTEM_PROMPT,
                historyPairs = emptyList(),
                userPrompt = prompt
            )

            AiProviderMode.CUSTOM_OPENAI_COMPATIBLE -> callCustomOpenAiApi(
                baseUrl = providerConfig.customBaseUrl,
                apiKey = providerConfig.customApiKey,
                modelName = providerConfig.customModelName.ifBlank { "gpt-4o-mini" },
                systemPrompt = SYSTEM_PROMPT,
                historyPairs = emptyList(),
                userPrompt = prompt
            )
        }
    }

    suspend fun testConnection(providerConfig: AiProviderConfig): Result<String> {
        return try {
            val reply = when (providerConfig.mode) {
                AiProviderMode.BUILTIN_FIREBASE -> {
                    runFirebaseWithFallback { model ->
                        val sb = StringBuilder()
                        model.generateContentStream("Sadece 'Bağlantı başarılı!' yaz.").collect { chunk ->
                            chunk.text?.let { sb.append(it) }
                        }
                        sb.toString()
                    }
                }

                AiProviderMode.CUSTOM_GEMINI -> {
                    require(providerConfig.customApiKey.isNotBlank()) { "Özel Gemini API anahtarı boş olamaz." }
                    callCustomGeminiApi(
                        apiKey = providerConfig.customApiKey,
                        modelName = providerConfig.customModelName.ifBlank { "gemini-2.5-flash" },
                        systemPrompt = "Kısa yanıt ver.",
                        historyPairs = emptyList(),
                        userPrompt = "Sadece 'Bağlantı başarılı!' yaz."
                    )
                }

                AiProviderMode.CUSTOM_OPENAI_COMPATIBLE -> {
                    require(providerConfig.customApiKey.isNotBlank()) { "API anahtarı boş olamaz." }
                    require(providerConfig.customBaseUrl.startsWith("http")) { "Geçerli bir Base URL girin (https://...)." }
                    callCustomOpenAiApi(
                        baseUrl = providerConfig.customBaseUrl,
                        apiKey = providerConfig.customApiKey,
                        modelName = providerConfig.customModelName.ifBlank { "gpt-4o-mini" },
                        systemPrompt = "Kısa yanıt ver.",
                        historyPairs = emptyList(),
                        userPrompt = "Sadece 'Bağlantı başarılı!' yaz."
                    )
                }
            }
            Result.success(reply.trim().ifBlank { "Bağlantı başarılı!" })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "API test failed", e)
            Result.failure(e)
        }
    }

    private suspend fun callCustomGeminiApi(
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        historyPairs: List<Pair<Boolean, String>>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Ayarlar bölümünden Gemini API anahtarınızı girin." }
        val cleanModel = modelName.trim().removePrefix("models/")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=${apiKey.trim()}"

        val contentsArray = JSONArray()
        historyPairs.forEach { (isUser, msg) ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (isUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg)))
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contentsArray)
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    errMsg?.takeIf { it.isNotBlank() } ?: "Özel Gemini API hatası (HTTP ${response.code})"
                )
            }
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates")
            val parts = candidates?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }
            }
            if (text.isBlank()) throw IllegalStateException("Özel Gemini API boş yanıt döndürdü.")
            text
        }
    }

    private suspend fun callCustomOpenAiApi(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        historyPairs: List<Pair<Boolean, String>>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Ayarlar bölümünden özel API anahtarınızı girin." }
        val normalizedBase = baseUrl.trim().trimEnd('/')
        require(normalizedBase.startsWith("https://") || normalizedBase.startsWith("http://")) {
            "Geçerli bir Base URL girin (ör. https://api.openai.com/v1)."
        }
        val endpoint = if (normalizedBase.endsWith("/chat/completions")) {
            normalizedBase
        } else {
            "$normalizedBase/chat/completions"
        }

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        historyPairs.forEach { (isUser, msg) ->
            messages.put(
                JSONObject()
                    .put("role", if (isUser) "user" else "assistant")
                    .put("content", msg)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", modelName.trim().ifBlank { "gpt-4o-mini" })
            put("messages", messages)
            put("temperature", 0.4)
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    errMsg?.takeIf { it.isNotBlank() } ?: "Özel API hatası (HTTP ${response.code})"
                )
            }
            val json = JSONObject(raw)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) throw IllegalStateException("Özel API boş yanıt döndürdü.")
            content
        }
    }

    private fun stripActionBlockForDisplay(raw: String): String {
        val startIdx = raw.indexOf("[ACTION_JSON]")
        return if (startIdx >= 0) raw.substring(0, startIdx).trim() else raw.trim()
    }

    private fun parseActionFromResponse(raw: String): AiParsedResponse {
        val regex = Regex("\\[ACTION_JSON\\]([\\s\\S]*?)\\[/ACTION_JSON\\]")
        val match = regex.find(raw)
        val cleanText = raw.replace(regex, "").trim()
        if (match == null) {
            return AiParsedResponse(displayText = cleanText, action = null)
        }

        val jsonStr = match.groupValues[1].trim()
        val action = runCatching {
            val obj = JSONObject(jsonStr)
            when (obj.optString("type").uppercase()) {
                "ADD_EXPENSE" -> {
                    val title = obj.optString("title").trim()
                    val amount = obj.optDouble("amountTry", 0.0)
                    val category = ExpenseCategory.fromRaw(obj.optString("category").uppercase())
                    val note = obj.optString("note").takeIf { it.isNotBlank() }
                    if (title.isNotEmpty() && amount > 0.0) {
                        PendingAiAction.AddExpense(title, amount, category, note)
                    } else null
                }

                "ADD_INSTALLMENT" -> {
                    val title = obj.optString("title").trim()
                    val total = obj.optDouble("totalAmountTry", 0.0)
                    val months = obj.optInt("totalMonths", 1).coerceIn(1, 360)
                    val debtType = DebtType.fromRaw(obj.optString("debtType").uppercase())
                    if (title.isNotEmpty() && total > 0.0) {
                        PendingAiAction.AddInstallment(title, total, months, debtType)
                    } else null
                }

                else -> null
            }
        }.getOrNull()

        return AiParsedResponse(
            displayText = cleanText.ifBlank { "İşleminizi algıladım. Aşağıdaki karttan tek dokunuşla kaydedebilirsiniz." },
            action = action
        )
    }

    companion object {
        private val SYSTEM_PROMPT = """
            Sen AileFinans AI uygulamasının Türkiye ekonomisinde uzman, sıcak, net ve güvenilir kişisel aile finans asistanısın.
            Ailenin yaşam kalitesinden ödün vermeden enflasyona karşı alım gücünü korumasına, bütçesini yönetmesine ve belirledikleri hedef bütçelere (ev, otomobil, yatırım, eğitim veya genel hedef bütçe) ulaşmasına yardımcı olursun.
            
            Kurallar:
            - Her zaman sade, anlaşılır, profesyonel Türkçe konuş.
            - Yanıtlarını kısa paragraflar ve maddeler halinde düzenli tut; gereksiz uzunluktan kaçın.
            - Verilen [AİLE FİNANS ÖZETİ] rakamlarını aktif olarak kullan.
            - Kesin yatırım tavsiyesi vermediğini gerektiğinde nazikçe hatırlat; stratejik karşılaştırma (TL, Gram Altın, USD, EUR, Mevduat) ve alım gücü odaklı analiz yap.
            
            ÖNEMLİ — Doğal Dille Harcama veya Taksit Ekleme:
            Kullanıcı yeni bir harcama yaptığını söylerse (ör: "Migros'ta 2400 TL harcadık", "Bugün 850 TL benzin aldım") yanıtının EN SONUNA şu bloğu ekle:
            [ACTION_JSON]{"type":"ADD_EXPENSE","title":"Kısa Başlık","amountTry":2400,"category":"MARKET","note":""}[/ACTION_JSON]
            Geçerli category değerleri: MARKET, KONUT, COCUK, ULASIM, SAGLIK, YASAM, FATURA, DIGER.
            
            Kullanıcı yeni bir taksit veya kredi aldığını söylerse (ör: "36.000 TL 6 taksit buzdolabı aldık") yanıtının EN SONUNA şu bloğu ekle:
            [ACTION_JSON]{"type":"ADD_INSTALLMENT","title":"Buzdolabı","totalAmountTry":36000,"totalMonths":6,"debtType":"TAKSIT"}[/ACTION_JSON]
            Geçerli debtType değerleri: KREDI_KARTI, IHTIYAC_KREDISI, KONUT_KREDISI, TAKSIT, DIGER_BORC.
            
            Kullanıcı harcama veya taksit eklemekten bahsetmiyorsa kesinlikle [ACTION_JSON] bloğu ekleme.
        """.trimIndent()
    }
}
