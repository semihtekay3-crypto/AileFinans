package com.example.data.model

import com.example.core.TurkishFormatters
import kotlin.math.pow
import kotlin.math.roundToInt

enum class AlertSeverity {
    CRITICAL, WARNING, POSITIVE, INFO
}

data class FinancialAlert(
    val title: String,
    val message: String,
    val severity: AlertSeverity
)

data class ValuedAsset(
    val asset: FamilyAsset,
    val currentValueTry: Double,
    val costBasisTry: Double,
    val profitLossTry: Double,
    val profitLossPct: Double,
    val expectedRealReturnPct: Double
)

data class InstrumentComparison(
    val assetType: AssetType,
    val title: String,
    val nominalReturnPct: Double,
    val realReturnPct: Double,
    val projectedNominalTry: Double,
    val projectedRealTry: Double,
    val riskLevel: String,
    val advantage: String,
    val risk: String
)

data class CarProjectionPoint(
    val monthIndex: Int,
    val projectedSavingsTry: Double,
    val projectedCarPriceTry: Double
)

data class CarGoalProjection(
    val currentCarSavingsTry: Double,
    val currentTargetTry: Double,
    val progressFraction: Float,
    val monthsToGoal: Int?,
    val estimatedDateLabel: String,
    val projectedFinalCarPriceTry: Double,
    val monthlySavingsUsedTry: Double,
    val annualPortfolioReturnPct: Double,
    val annualCarInflationPct: Double,
    val isInflationOutpacing: Boolean,
    val points: List<CarProjectionPoint>
)

data class StrategyAllocation(
    val label: String,
    val assetType: AssetType,
    val recommendedPercent: Int,
    val rationale: String
)

data class FinancialSnapshot(
    val profile: FamilyProfile,
    val market: MarketIndicators,
    val valuedAssets: List<ValuedAsset>,
    val totalAssetsTry: Double,
    val totalDebtTry: Double,
    val netWorthTry: Double,
    val monthlyIncomeTry: Double,
    val monthlyExpensesTry: Double,
    val monthlyInstallmentsTry: Double,
    val comfortBufferTry: Double,
    val rawMonthlySurplusTry: Double,
    val safeMonthlySavingsTry: Double,
    val savingsRatePct: Double,
    val weightedPortfolioNominalReturnPct: Double,
    val weightedPortfolioRealReturnPct: Double,
    val annualPurchasingPowerDeltaTry: Double,
    val carGoalProjection: CarGoalProjection,
    val categoryTotals: Map<ExpenseCategory, Double>,
    val assetTypeTotals: Map<AssetType, Double>,
    val alerts: List<FinancialAlert>,
    val antiInflationStrategy: List<StrategyAllocation>
)

object FinancialAnalytics {

    fun unitPriceInTry(assetType: AssetType, market: MarketIndicators): Double = when (assetType) {
        AssetType.TL_NAKIT -> 1.0
        AssetType.ALTIN_GRAM -> market.goldGramTry
        AssetType.USD -> market.usdTry
        AssetType.EUR -> market.eurTry
        AssetType.MEVDUAT -> 1.0
        AssetType.FON_HISSE -> 1.0
    }

    fun expectedAnnualNominalPct(asset: FamilyAsset, market: MarketIndicators): Double {
        if (asset.annualYieldPct > 0.0) return asset.annualYieldPct
        return when (asset.assetTypeEnum) {
            AssetType.TL_NAKIT -> 0.0
            AssetType.ALTIN_GRAM -> market.expectedGoldAnnualPct
            AssetType.USD -> market.expectedUsdAnnualPct
            AssetType.EUR -> market.expectedEurAnnualPct
            AssetType.MEVDUAT -> market.depositNetAnnualPct
            AssetType.FON_HISSE -> (market.depositNetAnnualPct + 8.0).coerceAtMost(75.0)
        }
    }

    fun calculateRealReturnPct(nominalPct: Double, inflationPct: Double): Double {
        val nominalFactor = 1.0 + (nominalPct / 100.0)
        val inflationFactor = 1.0 + (inflationPct / 100.0)
        if (inflationFactor <= 0.0) return nominalPct
        return ((nominalFactor / inflationFactor) - 1.0) * 100.0
    }

    fun computeSnapshot(
        profile: FamilyProfile,
        transactions: List<ExpenseTransaction>,
        installments: List<InstallmentDebt>,
        assets: List<FamilyAsset>,
        market: MarketIndicators
    ): FinancialSnapshot {
        val valuedAssets = assets.map { asset ->
            val unitPrice = unitPriceInTry(asset.assetTypeEnum, market)
            val currentVal = asset.quantity * unitPrice
            val costUnit = if (asset.averageCostTry > 0.0) asset.averageCostTry else unitPrice
            val costBasis = asset.quantity * costUnit
            val plTry = currentVal - costBasis
            val plPct = if (costBasis > 0.0) (plTry / costBasis) * 100.0 else 0.0
            val expectedNominal = expectedAnnualNominalPct(asset, market)
            val expectedReal = calculateRealReturnPct(expectedNominal, market.annualInflationPct)
            ValuedAsset(
                asset = asset,
                currentValueTry = currentVal,
                costBasisTry = costBasis,
                profitLossTry = plTry,
                profitLossPct = plPct,
                expectedRealReturnPct = expectedReal
            )
        }

        val totalAssets = valuedAssets.sumOf { it.currentValueTry }
        val totalDebt = installments.sumOf { it.remainingBalanceTry }
        val netWorth = totalAssets - totalDebt

        val monthlyIncome = profile.totalMonthlyIncome
        val monthlyExpenses = transactions.sumOf { it.amountTry }
        val monthlyInstallments = installments
            .filter { it.remainingMonths > 0 }
            .sumOf { it.monthlyPaymentTry }

        val rawSurplus = monthlyIncome - monthlyExpenses - monthlyInstallments
        val comfortBuffer = if (rawSurplus > 0.0) {
            rawSurplus * (profile.comfortBufferPercent.coerceIn(0.0, 50.0) / 100.0)
        } else {
            0.0
        }
        val safeMonthlySavings = (rawSurplus - comfortBuffer).coerceAtLeast(0.0)
        val savingsRate = if (monthlyIncome > 0.0) (safeMonthlySavings / monthlyIncome) * 100.0 else 0.0

        val weightedNominalReturn = if (totalAssets > 0.0) {
            valuedAssets.sumOf { va ->
                val weight = va.currentValueTry / totalAssets
                weight * expectedAnnualNominalPct(va.asset, market)
            }
        } else {
            market.depositNetAnnualPct * 0.5 + market.expectedGoldAnnualPct * 0.5
        }

        val weightedRealReturn = calculateRealReturnPct(
            weightedNominalReturn,
            market.annualInflationPct
        )
        val purchasingPowerDelta = totalAssets * (weightedRealReturn / 100.0)

        val carAssetsTry = valuedAssets
            .filter { it.asset.forCarGoal }
            .sumOf { it.currentValueTry }
        val effectiveCarSavings = maxOf(profile.carGoalCurrentTry, carAssetsTry)

        val carProjection = simulateCarGoal(
            currentSavingsTry = effectiveCarSavings,
            targetCarPriceTry = profile.carGoalTargetTry.coerceAtLeast(10_000.0),
            monthlyContributionTry = safeMonthlySavings,
            annualPortfolioReturnPct = weightedNominalReturn,
            annualCarInflationPct = profile.carAnnualInflationPct
        )

        val categoryTotals = transactions
            .groupBy { it.categoryEnum }
            .mapValues { (_, list) -> list.sumOf { it.amountTry } }

        val assetTypeTotals = valuedAssets
            .groupBy { it.asset.assetTypeEnum }
            .mapValues { (_, list) -> list.sumOf { it.currentValueTry } }

        val alerts = buildAlerts(
            profile = profile,
            market = market,
            totalAssets = totalAssets,
            monthlyIncome = monthlyIncome,
            monthlyExpenses = monthlyExpenses,
            monthlyInstallments = monthlyInstallments,
            safeMonthlySavings = safeMonthlySavings,
            weightedRealReturn = weightedRealReturn,
            assetTypeTotals = assetTypeTotals,
            carProjection = carProjection
        )

        val strategy = buildAntiInflationStrategy(market)

        return FinancialSnapshot(
            profile = profile,
            market = market,
            valuedAssets = valuedAssets,
            totalAssetsTry = totalAssets,
            totalDebtTry = totalDebt,
            netWorthTry = netWorth,
            monthlyIncomeTry = monthlyIncome,
            monthlyExpensesTry = monthlyExpenses,
            monthlyInstallmentsTry = monthlyInstallments,
            comfortBufferTry = comfortBuffer,
            rawMonthlySurplusTry = rawSurplus,
            safeMonthlySavingsTry = safeMonthlySavings,
            savingsRatePct = savingsRate,
            weightedPortfolioNominalReturnPct = weightedNominalReturn,
            weightedPortfolioRealReturnPct = weightedRealReturn,
            annualPurchasingPowerDeltaTry = purchasingPowerDelta,
            carGoalProjection = carProjection,
            categoryTotals = categoryTotals,
            assetTypeTotals = assetTypeTotals,
            alerts = alerts,
            antiInflationStrategy = strategy
        )
    }

    fun simulateCarGoal(
        currentSavingsTry: Double,
        targetCarPriceTry: Double,
        monthlyContributionTry: Double,
        annualPortfolioReturnPct: Double,
        annualCarInflationPct: Double,
        maxMonths: Int = 120
    ): CarGoalProjection {
        val progress = if (targetCarPriceTry > 0.0) {
            (currentSavingsTry / targetCarPriceTry).toFloat().coerceIn(0f, 1f)
        } else 0f

        if (currentSavingsTry >= targetCarPriceTry) {
            return CarGoalProjection(
                currentCarSavingsTry = currentSavingsTry,
                currentTargetTry = targetCarPriceTry,
                progressFraction = 1f,
                monthsToGoal = 0,
                estimatedDateLabel = "Hedefe Ulaşıldı",
                projectedFinalCarPriceTry = targetCarPriceTry,
                monthlySavingsUsedTry = monthlyContributionTry,
                annualPortfolioReturnPct = annualPortfolioReturnPct,
                annualCarInflationPct = annualCarInflationPct,
                isInflationOutpacing = false,
                points = listOf(
                    CarProjectionPoint(0, currentSavingsTry, targetCarPriceTry),
                    CarProjectionPoint(1, currentSavingsTry, targetCarPriceTry)
                )
            )
        }

        val monthlyReturn = (1.0 + annualPortfolioReturnPct / 100.0).pow(1.0 / 12.0) - 1.0
        val monthlyCarInf = (1.0 + annualCarInflationPct / 100.0).pow(1.0 / 12.0) - 1.0

        var savings = currentSavingsTry
        var carPrice = targetCarPriceTry
        val points = mutableListOf(CarProjectionPoint(0, savings, carPrice))
        var reachedMonth: Int? = null
        var finalCarPrice = carPrice

        for (month in 1..maxMonths) {
            savings = savings * (1.0 + monthlyReturn) + monthlyContributionTry
            carPrice *= (1.0 + monthlyCarInf)
            points.add(CarProjectionPoint(month, savings, carPrice))
            if (savings >= carPrice && reachedMonth == null) {
                reachedMonth = month
                finalCarPrice = carPrice
                // Add up to 3 extra points for visual clarity after intersection
                if (month >= 6) break
            }
        }

        val displayPoints = if (reachedMonth != null) {
            points
        } else {
            points.take(37) // Show 36-month forecast curve if unreachable within 10 years
        }

        val inflationOutpacing = reachedMonth == null
        val label = when {
            reachedMonth != null -> TurkishFormatters.formatFutureMonthYear(reachedMonth)
            monthlyContributionTry <= 0.0 -> "Aylık Birikim Girin"
            else -> "10+ Yıl (Enflasyon Baskısı)"
        }

        return CarGoalProjection(
            currentCarSavingsTry = currentSavingsTry,
            currentTargetTry = targetCarPriceTry,
            progressFraction = progress,
            monthsToGoal = reachedMonth,
            estimatedDateLabel = label,
            projectedFinalCarPriceTry = if (reachedMonth != null) finalCarPrice else displayPoints.last().projectedCarPriceTry,
            monthlySavingsUsedTry = monthlyContributionTry,
            annualPortfolioReturnPct = annualPortfolioReturnPct,
            annualCarInflationPct = annualCarInflationPct,
            isInflationOutpacing = inflationOutpacing,
            points = displayPoints
        )
    }

    fun compareInstruments(
        amountTry: Double,
        horizonMonths: Int,
        market: MarketIndicators
    ): List<InstrumentComparison> {
        val years = horizonMonths / 12.0
        val periodInflationFactor = (1.0 + market.annualInflationPct / 100.0).pow(years)

        fun buildItem(
            type: AssetType,
            title: String,
            annualNominalPct: Double,
            riskLevel: String,
            advantage: String,
            risk: String
        ): InstrumentComparison {
            val nominalFactor = (1.0 + annualNominalPct / 100.0).pow(years)
            val periodNominalPct = (nominalFactor - 1.0) * 100.0
            val periodRealPct = ((nominalFactor / periodInflationFactor) - 1.0) * 100.0
            val projectedNominal = amountTry * nominalFactor
            val projectedReal = projectedNominal / periodInflationFactor
            return InstrumentComparison(
                assetType = type,
                title = title,
                nominalReturnPct = periodNominalPct,
                realReturnPct = periodRealPct,
                projectedNominalTry = projectedNominal,
                projectedRealTry = projectedReal,
                riskLevel = riskLevel,
                advantage = advantage,
                risk = risk
            )
        }

        return listOf(
            buildItem(
                type = AssetType.ALTIN_GRAM,
                title = "Gram Altın",
                annualNominalPct = market.expectedGoldAnnualPct,
                riskLevel = "Orta",
                advantage = "Hem ons hem kur artışı ile enflasyona karşı güçlü tarihsel kalkan.",
                risk = "Kısa vadede küresel ons dalgalanmaları ve alım-satım makası."
            ),
            buildItem(
                type = AssetType.MEVDUAT,
                title = "TL Vadeli Mevduat (Net)",
                annualNominalPct = market.depositNetAnnualPct,
                riskLevel = "Düşük",
                advantage = "Yüksek faiz döneminde öngörülebilir aylık nakit akışı ve düşük oynaklık.",
                risk = "Ani kur sıçramalarında döviz bazlı alım gücü kaybı ve stopaj."
            ),
            buildItem(
                type = AssetType.EUR,
                title = "Euro (EUR)",
                annualNominalPct = market.expectedEurAnnualPct,
                riskLevel = "Orta",
                advantage = "İthal ürün, konut ve büyük alım hedeflerine karşı doğal döviz koruması.",
                risk = "Düşük faiz ortamında tek başına TL enflasyonunun gerisinde kalabilir."
            ),
            buildItem(
                type = AssetType.USD,
                title = "Amerikan Doları (USD)",
                annualNominalPct = market.expectedUsdAnnualPct,
                riskLevel = "Orta",
                advantage = "Yüksek likidite ve küresel kriz anlarında güvenli liman özelliği.",
                risk = "Reel kur değerlenmesinde TL mevduatın getirisinin altında kalma riski."
            ),
            buildItem(
                type = AssetType.TL_NAKIT,
                title = "Vadesiz TL Nakit",
                annualNominalPct = 0.0,
                riskLevel = "Yüksek (Erime)",
                advantage = "Anında harcanabilir tam likidite (acil durumlar için gerekli).",
                risk = "Yıllık %${market.annualInflationPct.roundToInt()} enflasyonda alım gücü hızla erir."
            )
        )
    }

    private fun buildAntiInflationStrategy(market: MarketIndicators): List<StrategyAllocation> {
        val depositBeatsInflation = market.depositNetAnnualPct > market.annualInflationPct
        return if (depositBeatsInflation) {
            listOf(
                StrategyAllocation(
                    label = "Gram Altın (Enflasyon Kalkanı)",
                    assetType = AssetType.ALTIN_GRAM,
                    recommendedPercent = 40,
                    rationale = "Uzun vadeli hedef bütçenizi ve aile servetini kur + enflasyon şoklarından korur."
                ),
                StrategyAllocation(
                    label = "TL Vadeli Mevduat / Para Piyasası Fonu",
                    assetType = AssetType.MEVDUAT,
                    recommendedPercent = 35,
                    rationale = "Net %${market.depositNetAnnualPct.roundToInt()} getiri ile reel pozitif faizden faydalanır."
                ),
                StrategyAllocation(
                    label = "Döviz Sepeti (EUR + USD)",
                    assetType = AssetType.EUR,
                    recommendedPercent = 20,
                    rationale = "Dövize endeksli büyük aile hedeflerinde kur artışına karşı denge sağlar."
                ),
                StrategyAllocation(
                    label = "Acil Likidite (TL)",
                    assetType = AssetType.TL_NAKIT,
                    recommendedPercent = 5,
                    rationale = "Günlük aile nakit akışı için yalnızca minimum düzeyde nakit tutulur."
                )
            )
        } else {
            listOf(
                StrategyAllocation(
                    label = "Gram Altın (Ana Koruma)",
                    assetType = AssetType.ALTIN_GRAM,
                    recommendedPercent = 50,
                    rationale = "Negatif reel faiz ortamında alım gücünü en istikrarlı koruyan varlık."
                ),
                StrategyAllocation(
                    label = "Euro & Dolar Sepeti",
                    assetType = AssetType.EUR,
                    recommendedPercent = 25,
                    rationale = "Büyük bütçeli hedeflerdeki kur geçişkenliğine karşı dengeleyici."
                ),
                StrategyAllocation(
                    label = "Yatırım Fonu / Mevduat",
                    assetType = AssetType.MEVDUAT,
                    recommendedPercent = 20,
                    rationale = "Kısa vadeli fırsatlar ve likit getiri için esnek ağırlık."
                ),
                StrategyAllocation(
                    label = "Vadesiz TL",
                    assetType = AssetType.TL_NAKIT,
                    recommendedPercent = 5,
                    rationale = "Enflasyon erimesini önlemek için nakit oranı %5 ile sınırlanır."
                )
            )
        }
    }

    private fun buildAlerts(
        profile: FamilyProfile,
        market: MarketIndicators,
        totalAssets: Double,
        monthlyIncome: Double,
        monthlyExpenses: Double,
        monthlyInstallments: Double,
        safeMonthlySavings: Double,
        weightedRealReturn: Double,
        assetTypeTotals: Map<AssetType, Double>,
        carProjection: CarGoalProjection
    ): List<FinancialAlert> {
        val list = mutableListOf<FinancialAlert>()

        if (monthlyIncome <= 0.0) {
            list.add(
                FinancialAlert(
                    title = "Aile Gelirlerinizi Ekleyin",
                    message = "Aile bütçenizi ve ${TurkishFormatters.formatCompactTry(profile.carGoalTargetTry)} hedef bütçenize ulaşma tarihinizi hesaplamamız için aylık maaşlarınızı girin.",
                    severity = AlertSeverity.INFO
                )
            )
            return list
        }

        val cashTry = assetTypeTotals[AssetType.TL_NAKIT] ?: 0.0
        if (totalAssets > 0.0 && (cashTry / totalAssets) > 0.20) {
            val pct = ((cashTry / totalAssets) * 100.0).roundToInt()
            val annualLoss = cashTry * (market.annualInflationPct / 100.0)
            list.add(
                FinancialAlert(
                    title = "Vadesiz TL Enflasyon Erimesi Riski",
                    message = "Birikimlerinizin %$pct kadarı vadesiz TL'de. Mevcut enflasyonda yıllık yaklaşık ${TurkishFormatters.formatTry(annualLoss)} alım gücü kaybı yaşanabilir.",
                    severity = AlertSeverity.CRITICAL
                )
            )
        }

        val installmentRatio = if (monthlyIncome > 0.0) (monthlyInstallments / monthlyIncome) * 100.0 else 0.0
        if (installmentRatio > 30.0) {
            list.add(
                FinancialAlert(
                    title = "Yüksek Taksit Yükü (%${installmentRatio.roundToInt()})",
                    message = "Aylık taksitleriniz gelirin %30'unu aşıyor. Yeni taksit eklemeden önce mevcut borçları azaltmanız yaşam kalitenizi korur.",
                    severity = AlertSeverity.WARNING
                )
            )
        }

        if (totalAssets > 0.0) {
            if (weightedRealReturn >= 0.0) {
                list.add(
                    FinancialAlert(
                        title = "Alım Gücünüz Enflasyonun Üzerinde",
                        message = "Portföyünüz yıllık beklenen ${TurkishFormatters.formatPercent(weightedRealReturn)} reel getiri ile enflasyon kalkanı oluşturuyor.",
                        severity = AlertSeverity.POSITIVE
                    )
                )
            } else {
                list.add(
                    FinancialAlert(
                        title = "Portföy Enflasyonun Gerisinde",
                        message = "Mevcut dağılımınız enflasyona göre ${TurkishFormatters.formatPercent(weightedRealReturn)} reel kayıp riski taşıyor. Altın ve yüksek faizli mevduat dengesini inceleyin.",
                        severity = AlertSeverity.WARNING
                    )
                )
            }
        }

        if (carProjection.isInflationOutpacing && monthlyIncome > 0.0) {
            list.add(
                FinancialAlert(
                    title = "Fiyat Artışı Birikim Hızını Aşıyor",
                    message = "Aylık ${TurkishFormatters.formatTry(safeMonthlySavings)} birikim ile ${profile.carGoalTitle} için enflasyonu yakalamak zorlaşıyor. Hedefler sekmesinde bütçe veya portföy simülasyonu deneyin.",
                    severity = AlertSeverity.CRITICAL
                )
            )
        } else if (carProjection.monthsToGoal != null && carProjection.monthsToGoal > 0) {
            list.add(
                FinancialAlert(
                    title = "${profile.carGoalTitle}: ${carProjection.estimatedDateLabel}",
                    message = "Yaşam konfor tamponu (%${profile.comfortBufferPercent.roundToInt()}) korunarak yaklaşık ${carProjection.monthsToGoal} ayda ${TurkishFormatters.formatCompactTry(carProjection.currentTargetTry)} hedef bütçenize ulaşabilirsiniz.",
                    severity = AlertSeverity.POSITIVE
                )
            )
        }

        if ((monthlyExpenses + monthlyInstallments) > monthlyIncome) {
            list.add(
                FinancialAlert(
                    title = "Aylık Bütçe Açığı Oluştu",
                    message = "Toplam harcama ve taksitler aylık aile gelirini ${TurkishFormatters.formatTry((monthlyExpenses + monthlyInstallments) - monthlyIncome)} aşıyor.",
                    severity = AlertSeverity.CRITICAL
                )
            )
        }

        return list
    }
}
