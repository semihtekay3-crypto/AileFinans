package com.example.data.model

import androidx.annotation.Keep

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AiProviderMode(val label: String, val subtitle: String) {
    BUILTIN_FIREBASE(
        "Yerleşik Gemini AI",
        "AI Studio Firebase AI Logic — ek anahtar gerekmez"
    ),
    CUSTOM_GEMINI(
        "Özel Gemini API",
        "Kendi Google AI Studio API anahtarınızı kullanın"
    ),
    CUSTOM_OPENAI_COMPATIBLE(
        "Özel API (OpenAI Uyumlu)",
        "OpenAI, OpenRouter, Groq veya özel sunucu"
    )
}

data class AiProviderConfig(
    val mode: AiProviderMode = AiProviderMode.BUILTIN_FIREBASE,
    val customApiKey: String = "",
    val customBaseUrl: String = "https://api.openai.com/v1",
    val customModelName: String = "gemini-2.5-flash"
) {
    val activeLabel: String
        get() = when (mode) {
            AiProviderMode.BUILTIN_FIREBASE -> "Yerleşik Gemini"
            AiProviderMode.CUSTOM_GEMINI -> "Özel Gemini (${customModelName.ifBlank { "gemini-2.5-flash" }})"
            AiProviderMode.CUSTOM_OPENAI_COMPATIBLE -> "Özel API (${customModelName.ifBlank { "gpt-4o-mini" }})"
        }
}

enum class ExpenseCategory(val label: String) {
    MARKET("Market & Gıda"),
    KONUT("Konut & Kira"),
    COCUK("Çocuk & Eğitim"),
    ULASIM("Ulaşım & Yakıt"),
    SAGLIK("Sağlık"),
    YASAM("Yaşam & Sosyal"),
    FATURA("Faturalar"),
    DIGER("Diğer");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: DIGER
    }
}

enum class DebtType(val label: String) {
    KREDI_KARTI("Kredi Kartı"),
    IHTIYAC_KREDISI("İhtiyaç Kredisi"),
    KONUT_KREDISI("Konut Kredisi"),
    TAKSIT("Mağaza Taksidi"),
    DIGER_BORC("Diğer Borç");

    companion object {
        fun fromRaw(raw: String?): DebtType =
            entries.firstOrNull { it.name == raw } ?: TAKSIT
    }
}

enum class AssetType(
    val label: String,
    val unitLabel: String,
    val defaultAnnualYieldPct: Double
) {
    TL_NAKIT("TL Nakit", "₺", 0.0),
    ALTIN_GRAM("Gram Altın", "gr", 48.0),
    USD("Amerikan Doları", "$", 28.0),
    EUR("Euro", "€", 30.0),
    MEVDUAT("Vadeli Mevduat", "₺", 44.0),
    FON_HISSE("Yatırım Fonu / Hisse", "₺", 50.0);

    companion object {
        fun fromRaw(raw: String?): AssetType =
            entries.firstOrNull { it.name == raw } ?: TL_NAKIT
    }
}

enum class GoalCategory(val label: String) {
    DIGER("Genel Bütçe"),
    EV("Konut / Ev"),
    OTOMOBIL("Otomobil"),
    ACIL_DURUM("Acil Durum Fonu"),
    EGITIM("Çocuk Eğitimi"),
    TATIL("Aile Tatili");

    companion object {
        fun fromRaw(raw: String?): GoalCategory =
            entries.firstOrNull { it.name == raw } ?: DIGER
    }
}

@Keep
data class FamilyProfile(
    val id: String = "local_family",
    val userId: String = "local",
    val familyName: String = "Ailemiz",
    val memberCount: Long = 3L,
    val primarySalary: Double = 0.0,
    val secondarySalary: Double = 0.0,
    val otherIncome: Double = 0.0,
    val comfortBufferPercent: Double = 15.0,
    val carGoalTitle: String = "Aile Hedef Bütçemiz",
    val carGoalTargetTry: Double = 3_000_000.0,
    val carGoalCurrentTry: Double = 0.0,
    val carAnnualInflationPct: Double = 32.0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val totalMonthlyIncome: Double
        get() = primarySalary + secondarySalary + otherIncome
}

@Keep
data class ExpenseTransaction(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val category: String = ExpenseCategory.MARKET.name,
    val amountTry: Double = 0.0,
    val dateEpochMs: Long = 0L,
    val note: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)
}

@Keep
data class InstallmentDebt(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val debtType: String = DebtType.TAKSIT.name,
    val monthlyPaymentTry: Double = 0.0,
    val totalMonths: Long = 1L,
    val paidMonths: Long = 0L,
    val totalAmountTry: Double = 0.0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val debtTypeEnum: DebtType
        get() = DebtType.fromRaw(debtType)

    val remainingMonths: Long
        get() = (totalMonths - paidMonths).coerceAtLeast(0L)

    val remainingBalanceTry: Double
        get() = remainingMonths * monthlyPaymentTry
}

@Keep
data class FamilyAsset(
    val id: String = "",
    val userId: String = "local",
    val name: String = "",
    val assetType: String = AssetType.TL_NAKIT.name,
    val quantity: Double = 0.0,
    val averageCostTry: Double = 1.0,
    val annualYieldPct: Double = 0.0,
    val forCarGoal: Boolean = true,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val assetTypeEnum: AssetType
        get() = AssetType.fromRaw(assetType)
}

@Keep
data class SavingsGoal(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val category: String = GoalCategory.DIGER.name,
    val targetAmountTry: Double = 100_000.0,
    val currentAmountTry: Double = 0.0,
    val annualPriceInflationPct: Double = 30.0,
    val priority: Long = 2L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val categoryEnum: GoalCategory
        get() = GoalCategory.fromRaw(category)
}

data class MarketIndicators(
    val usdTry: Double = 38.40,
    val eurTry: Double = 41.60,
    val goldGramTry: Double = 3_620.0,
    val xauUsd: Double = 2_930.0,
    val policyRatePct: Double = 42.5,
    val depositNetAnnualPct: Double = 41.0,
    val annualInflationPct: Double = 38.1,
    val monthlyInflationPct: Double = 2.7,
    val expectedGoldAnnualPct: Double = 46.0,
    val expectedUsdAnnualPct: Double = 27.0,
    val expectedEurAnnualPct: Double = 29.0,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    val liveSourceLabel: String = "Referans Verisi"
)

sealed interface PendingAiAction {
    data class AddExpense(
        val title: String,
        val amountTry: Double,
        val category: ExpenseCategory,
        val note: String?
    ) : PendingAiAction

    data class AddInstallment(
        val title: String,
        val totalAmountTry: Double,
        val totalMonths: Int,
        val debtType: DebtType
    ) : PendingAiAction
}

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val pendingAction: PendingAiAction? = null,
    val actionApplied: Boolean = false
)
