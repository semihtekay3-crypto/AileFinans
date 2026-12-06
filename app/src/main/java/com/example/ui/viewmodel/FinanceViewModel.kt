package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.TurkishFormatters
import com.example.data.model.AiProviderConfig
import com.example.data.model.AssetType
import com.example.data.model.ChatMessage
import com.example.data.model.DebtType
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.FamilyAsset
import com.example.data.model.FamilyProfile
import com.example.data.model.FinancialAnalytics
import com.example.data.model.FinancialSnapshot
import com.example.data.model.GoalCategory
import com.example.data.model.InstallmentDebt
import com.example.data.model.MarketIndicators
import com.example.data.model.PendingAiAction
import com.example.data.model.SavingsGoal
import com.example.data.model.ThemeMode
import com.example.data.repository.AiFinanceRepository
import com.example.data.repository.FamilyFinanceRepository
import com.example.data.repository.MacroOverrides
import com.example.data.repository.MarketDataRepository
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "FinanceViewModel"

sealed interface FinanceUiState {
    data object Loading : FinanceUiState
    data class Ready(
        val snapshot: FinancialSnapshot,
        val transactions: List<ExpenseTransaction>,
        val installments: List<InstallmentDebt>,
        val assets: List<FamilyAsset>,
        val goals: List<SavingsGoal>
    ) : FinanceUiState

    data class Error(val message: String) : FinanceUiState
}

data class AiChatUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isFromUser = false,
            text = "Merhaba! Ben AileFinans AI asistanınız. Ailenizin maaş, bütçe, varlık ve belirlediğiniz hedef bütçeleri Türkiye ekonomisinin güncel verilerine göre analiz ediyorum.\n\nDoğal dilde harcama veya taksit ekleyebilirsiniz (ör. \"Bugün Migros'ta 2.350 TL harcadık\" veya \"36.000 TL 6 taksit klima aldık\"). Nasıl yardımcı olabilirim?"
        )
    ),
    val isResponding: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null
)

data class MacroBriefingState(
    val isLoading: Boolean = false,
    val content: String? = null,
    val errorMessage: String? = null
)

data class ApiTestState(
    val isTesting: Boolean = false,
    val resultMessage: String? = null,
    val isSuccess: Boolean = false
)

class FinanceViewModel(
    private val financeRepository: FamilyFinanceRepository,
    private val settingsRepository: SettingsRepository,
    private val marketRepository: MarketDataRepository,
    private val aiRepository: AiFinanceRepository
) : ViewModel() {

    private val _marketIndicators = MutableStateFlow(MarketIndicators())
    val marketIndicators: StateFlow<MarketIndicators> = _marketIndicators.asStateFlow()

    private val _isRefreshingMarket = MutableStateFlow(false)
    val isRefreshingMarket: StateFlow<Boolean> = _isRefreshingMarket.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _chatState = MutableStateFlow(AiChatUiState())
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _macroBriefing = MutableStateFlow(MacroBriefingState())
    val macroBriefing: StateFlow<MacroBriefingState> = _macroBriefing.asStateFlow()

    private val _apiTestState = MutableStateFlow(ApiTestState())
    val apiTestState: StateFlow<ApiTestState> = _apiTestState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val aiProviderConfig: StateFlow<AiProviderConfig> = settingsRepository.aiProviderConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AiProviderConfig())

    val macroOverrides: StateFlow<MacroOverrides> = settingsRepository.macroOverridesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MacroOverrides())

    private val localDataBundleFlow = combine(
        financeRepository.observeProfile(),
        financeRepository.observeTransactions(),
        financeRepository.observeInstallments(),
        financeRepository.observeAssets(),
        financeRepository.observeGoals()
    ) { profile, transactions, installments, assets, goals ->
        LocalFinanceBundle(profile, transactions, installments, assets, goals)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        localDataBundleFlow,
        _marketIndicators
    ) { bundle, market ->
        val snapshot = FinancialAnalytics.computeSnapshot(
            profile = bundle.profile,
            transactions = bundle.transactions,
            installments = bundle.installments,
            assets = bundle.assets,
            market = market
        )
        FinanceUiState.Ready(
            snapshot = snapshot,
            transactions = bundle.transactions,
            installments = bundle.installments,
            assets = bundle.assets,
            goals = bundle.goals
        ) as FinanceUiState
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing local finance streams", error)
        emit(
            FinanceUiState.Error(
                error.localizedMessage ?: "Finans verileri yüklenirken hata oluştu."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinanceUiState.Loading
    )

    init {
        viewModelScope.launch {
            financeRepository.ensureProfileExists()
        }
        refreshMarketData()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshMarketData() {
        viewModelScope.launch {
            _isRefreshingMarket.value = true
            try {
                val overrides = settingsRepository.macroOverridesFlow.first()
                val updated = marketRepository.fetchLiveMarketIndicators(
                    macro = overrides,
                    previous = _marketIndicators.value
                )
                _marketIndicators.value = updated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Market refresh failed", e)
            } finally {
                _isRefreshingMarket.value = false
            }
        }
    }

    fun updateMacroOverrides(
        annualInflationPct: Double,
        monthlyInflationPct: Double,
        policyRatePct: Double,
        depositNetAnnualPct: Double
    ) {
        viewModelScope.launch {
            val overrides = MacroOverrides(
                annualInflationPct = annualInflationPct,
                monthlyInflationPct = monthlyInflationPct,
                policyRatePct = policyRatePct,
                depositNetAnnualPct = depositNetAnnualPct
            )
            settingsRepository.saveMacroOverrides(overrides)
            _marketIndicators.update { current ->
                current.copy(
                    annualInflationPct = overrides.annualInflationPct,
                    monthlyInflationPct = overrides.monthlyInflationPct,
                    policyRatePct = overrides.policyRatePct,
                    depositNetAnnualPct = overrides.depositNetAnnualPct,
                    expectedGoldAnnualPct = (overrides.annualInflationPct + 8.0).coerceIn(25.0, 90.0),
                    expectedUsdAnnualPct = (overrides.annualInflationPct * 0.72).coerceIn(12.0, 75.0),
                    expectedEurAnnualPct = (overrides.annualInflationPct * 0.76).coerceIn(14.0, 78.0),
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
            _snackbarMessage.value = "Makro ekonomik oranlar güncellendi."
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun saveAiProviderConfig(config: AiProviderConfig) {
        viewModelScope.launch {
            settingsRepository.saveAiProviderConfig(config)
            _apiTestState.value = ApiTestState()
            _snackbarMessage.value = "Yapay zekâ sağlayıcı ayarları kaydedildi."
        }
    }

    fun resetAiProviderToBuiltin() {
        viewModelScope.launch {
            settingsRepository.resetAiProviderToBuiltin()
            _apiTestState.value = ApiTestState()
            _snackbarMessage.value = "Yerleşik Gemini AI varsayılanına dönüldü."
        }
    }

    fun testAiProvider(config: AiProviderConfig) {
        viewModelScope.launch {
            _apiTestState.value = ApiTestState(isTesting = true)
            val result = aiRepository.testConnection(config)
            result.fold(
                onSuccess = { reply ->
                    _apiTestState.value = ApiTestState(
                        isTesting = false,
                        isSuccess = true,
                        resultMessage = "Bağlantı doğrulandı: ${reply.take(80)}"
                    )
                },
                onFailure = { error ->
                    _apiTestState.value = ApiTestState(
                        isTesting = false,
                        isSuccess = false,
                        resultMessage = error.localizedMessage ?: "Bağlantı başarısız."
                    )
                }
            )
        }
    }

    fun saveFamilyProfile(
        familyName: String,
        memberCount: Int,
        primarySalary: Double,
        secondarySalary: Double,
        otherIncome: Double,
        comfortBufferPercent: Double,
        carGoalTitle: String,
        carGoalTargetTry: Double,
        carGoalCurrentTry: Double,
        carAnnualInflationPct: Double
    ) {
        viewModelScope.launch {
            val result = financeRepository.saveFamilyProfile(
                familyName = familyName,
                memberCount = memberCount,
                primarySalary = primarySalary,
                secondarySalary = secondarySalary,
                otherIncome = otherIncome,
                comfortBufferPercent = comfortBufferPercent,
                carGoalTitle = carGoalTitle,
                carGoalTargetTry = carGoalTargetTry,
                carGoalCurrentTry = carGoalCurrentTry,
                carAnnualInflationPct = carAnnualInflationPct
            )
            result.fold(
                onSuccess = { _snackbarMessage.value = "Aile profili ve hedef bilgileri kaydedildi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Profil kaydedilemedi." }
            )
        }
    }

    fun addTransaction(
        title: String,
        category: ExpenseCategory,
        amountTry: Double,
        note: String?
    ) {
        viewModelScope.launch {
            val result = financeRepository.addTransaction(title, category, amountTry, note)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Harcama eklendi: ${TurkishFormatters.formatTry(amountTry)}" },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Harcama eklenemedi." }
            )
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            val result = financeRepository.deleteTransaction(id)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Harcama silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Harcama silinemedi." }
            )
        }
    }

    fun addInstallment(
        title: String,
        debtType: DebtType,
        totalAmountTry: Double,
        totalMonths: Int,
        paidMonths: Int
    ) {
        viewModelScope.launch {
            val result = financeRepository.addInstallment(
                title = title,
                debtType = debtType,
                totalAmountTry = totalAmountTry,
                totalMonths = totalMonths,
                paidMonths = paidMonths
            )
            result.fold(
                onSuccess = { _snackbarMessage.value = "Taksit / borç planı eklendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Taksit eklenemedi." }
            )
        }
    }

    fun markInstallmentPaid(installment: InstallmentDebt) {
        viewModelScope.launch {
            val result = financeRepository.incrementInstallmentPaid(installment)
            result.fold(
                onSuccess = { _snackbarMessage.value = "1 taksit ödendi olarak işaretlendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Taksit güncellenemedi." }
            )
        }
    }

    fun deleteInstallment(id: String) {
        viewModelScope.launch {
            val result = financeRepository.deleteInstallment(id)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Taksit kaydı silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Taksit silinemedi." }
            )
        }
    }

    fun addAsset(
        name: String,
        assetType: AssetType,
        quantity: Double,
        averageCostTry: Double,
        annualYieldPct: Double,
        forCarGoal: Boolean
    ) {
        viewModelScope.launch {
            val result = financeRepository.addAsset(
                name = name,
                assetType = assetType,
                quantity = quantity,
                averageCostTry = averageCostTry,
                annualYieldPct = annualYieldPct,
                forCarGoal = forCarGoal
            )
            result.fold(
                onSuccess = { _snackbarMessage.value = "Varlık portföyünüze eklendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Varlık eklenemedi." }
            )
        }
    }

    fun deleteAsset(id: String) {
        viewModelScope.launch {
            val result = financeRepository.deleteAsset(id)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Varlık silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Varlık silinemedi." }
            )
        }
    }

    fun addGoal(
        title: String,
        category: GoalCategory,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualPriceInflationPct: Double
    ) {
        viewModelScope.launch {
            val result = financeRepository.addGoal(
                title = title,
                category = category,
                targetAmountTry = targetAmountTry,
                currentAmountTry = currentAmountTry,
                annualPriceInflationPct = annualPriceInflationPct
            )
            result.fold(
                onSuccess = { _snackbarMessage.value = "Yeni aile hedefi eklendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hedef eklenemedi." }
            )
        }
    }

    fun updatePrimaryGoalBudget(
        title: String,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualInflationPct: Double
    ) {
        viewModelScope.launch {
            val result = financeRepository.updatePrimaryGoalBudget(
                title = title,
                targetAmountTry = targetAmountTry,
                currentAmountTry = currentAmountTry,
                annualInflationPct = annualInflationPct
            )
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Hedef bütçe güncellendi: ${TurkishFormatters.formatTry(targetAmountTry)}"
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hedef bütçe güncellenemedi." }
            )
        }
    }

    fun updateGoal(
        goalId: String,
        title: String,
        category: GoalCategory,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualPriceInflationPct: Double
    ) {
        viewModelScope.launch {
            val result = financeRepository.updateGoal(
                goalId = goalId,
                title = title,
                category = category,
                targetAmountTry = targetAmountTry,
                currentAmountTry = currentAmountTry,
                annualPriceInflationPct = annualPriceInflationPct
            )
            result.fold(
                onSuccess = { _snackbarMessage.value = "Hedef güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hedef güncellenemedi." }
            )
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            val result = financeRepository.deleteGoal(id)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Hedef silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hedef silinemedi." }
            )
        }
    }

    fun requestMacroBriefing() {
        val currentState = uiState.value as? FinanceUiState.Ready ?: return
        viewModelScope.launch {
            _macroBriefing.value = MacroBriefingState(isLoading = true)
            try {
                val config = aiProviderConfig.value
                val text = aiRepository.generateMacroBriefing(currentState.snapshot, config)
                _macroBriefing.value = MacroBriefingState(isLoading = false, content = text.trim())
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Macro briefing timed out", e)
                _macroBriefing.value = MacroBriefingState(
                    isLoading = false,
                    errorMessage = "Yapay zekâ yanıtı zaman aşımına uğradı. Tekrar deneyin."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Macro briefing failed", e)
                _macroBriefing.value = MacroBriefingState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Ekonomi özeti alınamadı."
                )
            }
        }
    }

    fun sendChatPrompt(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty()) return
        val currentState = uiState.value as? FinanceUiState.Ready ?: return
        if (_chatState.value.isResponding) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isFromUser = true,
            text = trimmed
        )

        val historyPairs = _chatState.value.messages
            .filter { it.id != "welcome" }
            .map { it.isFromUser to it.text }

        _chatState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                isResponding = true,
                streamingText = "",
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val config = aiProviderConfig.value
                val parsed = aiRepository.sendChatMessage(
                    userMessage = trimmed,
                    historyPairs = historyPairs,
                    snapshot = currentState.snapshot,
                    providerConfig = config,
                    onStreamChunk = { partial ->
                        _chatState.update { it.copy(streamingText = partial) }
                    }
                )
                val botMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = parsed.displayText,
                    pendingAction = parsed.action
                )
                _chatState.update { state ->
                    state.copy(
                        messages = state.messages + botMsg,
                        isResponding = false,
                        streamingText = ""
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatState.update {
                    it.copy(
                        isResponding = false,
                        streamingText = "",
                        errorMessage = "Yanıt zaman aşımına uğradı. Lütfen tekrar deneyin."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatState.update {
                    it.copy(
                        isResponding = false,
                        streamingText = "",
                        errorMessage = e.localizedMessage ?: "Asistan yanıtı alınamadı."
                    )
                }
            }
        }
    }

    fun applyPendingAiAction(messageId: String, action: PendingAiAction) {
        viewModelScope.launch {
            val result = when (action) {
                is PendingAiAction.AddExpense -> financeRepository.addTransaction(
                    title = action.title,
                    category = action.category,
                    amountTry = action.amountTry,
                    note = action.note
                )

                is PendingAiAction.AddInstallment -> financeRepository.addInstallment(
                    title = action.title,
                    debtType = action.debtType,
                    totalAmountTry = action.totalAmountTry,
                    totalMonths = action.totalMonths,
                    paidMonths = 0
                )
            }
            result.fold(
                onSuccess = {
                    _chatState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == messageId) msg.copy(actionApplied = true) else msg
                            }
                        )
                    }
                    _snackbarMessage.value = when (action) {
                        is PendingAiAction.AddExpense -> "Harcama bütçenize eklendi: ${action.title}"
                        is PendingAiAction.AddInstallment -> "Taksit planı eklendi: ${action.title}"
                    }
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "İşlem kaydedilemedi."
                }
            )
        }
    }

    private data class LocalFinanceBundle(
        val profile: FamilyProfile,
        val transactions: List<ExpenseTransaction>,
        val installments: List<InstallmentDebt>,
        val assets: List<FamilyAsset>,
        val goals: List<SavingsGoal>
    )
}
