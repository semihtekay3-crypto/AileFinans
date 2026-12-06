package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TurkishFormatters
import com.example.data.model.FinancialAnalytics
import com.example.data.model.FinancialSnapshot
import com.example.ui.components.RealReturnComparisonChart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.viewmodel.MacroBriefingState
import kotlin.math.roundToInt

@Composable
fun EconomyScreen(
    snapshot: FinancialSnapshot,
    isRefreshingMarket: Boolean,
    macroBriefing: MacroBriefingState,
    onRefreshMarket: () -> Unit,
    onEditMacroRates: () -> Unit,
    onGenerateMacroBriefing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val market = snapshot.market
    val financeColors = LocalFinanceColors.current

    var horizonMonths by remember { mutableIntStateOf(12) }
    var compareAmount by remember { mutableFloatStateOf(250_000f) }

    val comparisons = remember(compareAmount, horizonMonths, market) {
        FinancialAnalytics.compareInstruments(
            amountTry = compareAmount.toDouble(),
            horizonMonths = horizonMonths,
            market = market
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Türkiye Ekonomisi",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "${market.liveSourceLabel} • ${TurkishFormatters.formatTime(market.lastUpdatedMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onEditMacroRates,
                            modifier = Modifier.testTag("edit_macro_rates_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Makro oranları düzenle")
                        }
                        IconButton(
                            onClick = onRefreshMarket,
                            enabled = !isRefreshingMarket,
                            modifier = Modifier.testTag("refresh_market_button")
                        ) {
                            if (isRefreshingMarket) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Piyasayı yenile")
                            }
                        }
                    }
                }
            }

            // Live FX & Gold Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MarketRateCard(
                        title = "Gram Altın",
                        value = TurkishFormatters.formatTry(market.goldGramTry),
                        sub = "Ons: $${market.xauUsd.roundToInt()}",
                        accent = financeColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                    MarketRateCard(
                        title = "USD / TL",
                        value = "₺${TurkishFormatters.formatNumber(market.usdTry)}",
                        sub = "Dolar Kuru",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MarketRateCard(
                        title = "EUR / TL",
                        value = "₺${TurkishFormatters.formatNumber(market.eurTry)}",
                        sub = "Euro Kuru",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Macro Inflation & Interest Rates Strip
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("Yıllık TÜFE", "%${TurkishFormatters.formatNumber(market.annualInflationPct, 1)}", financeColors.negative)
                        MacroPill("Aylık TÜFE", "%${TurkishFormatters.formatNumber(market.monthlyInflationPct, 1)}", financeColors.warning)
                        MacroPill("TCMB Faiz", "%${TurkishFormatters.formatNumber(market.policyRatePct, 1)}", MaterialTheme.colorScheme.primary)
                        MacroPill("Net Mevduat", "%${TurkishFormatters.formatNumber(market.depositNetAnnualPct, 1)}", financeColors.positive)
                    }
                }
            }

            // Investment Instrument Comparison Lab
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TL, Altın, Döviz ve Mevduat Karşılaştırması",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 6, 12).forEach { months ->
                                FilterChip(
                                    selected = horizonMonths == months,
                                    onClick = { horizonMonths = months },
                                    label = { Text("$months Ay") },
                                    modifier = Modifier.testTag("horizon_${months}_months")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Karşılaştırma Tutarı",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = TurkishFormatters.formatTry(compareAmount.toDouble()),
                                style = NumericMediumStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = compareAmount,
                            onValueChange = { compareAmount = (it / 25_000f).roundToInt() * 25_000f },
                            valueRange = 50_000f..1_000_000f
                        )

                        RealReturnComparisonChart(items = comparisons)
                    }
                }
            }

            // Detailed Pros & Risks per Instrument
            items(comparisons) { item ->
                val realPositive = item.realReturnPct >= 0.0
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Risk: ${item.riskLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TurkishFormatters.formatTry(item.projectedNominalTry),
                                    style = NumericMediumStyle
                                )
                                Text(
                                    text = "Reel: ${TurkishFormatters.formatPercent(item.realReturnPct)}",
                                    style = NumericSmallStyle,
                                    color = if (realPositive) financeColors.positive else financeColors.negative
                                )
                            }
                        }
                        Text(
                            text = "Avantaj: ${item.advantage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Risk: ${item.risk}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Gemini Macroeconomic AI Briefing Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Yapay Zekâ Ekonomi & Strateji Özeti",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        when {
                            macroBriefing.isLoading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Ailenizin portföyüne göre Türkiye ekonomisi analiz ediliyor...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            macroBriefing.errorMessage != null -> {
                                Text(
                                    text = macroBriefing.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            macroBriefing.content != null -> {
                                Text(
                                    text = macroBriefing.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            else -> {
                                Text(
                                    text = "Güncel enflasyon, altın, döviz ve mevduat oranlarına göre aileniz için haftalık alım gücü stratejisi oluşturun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Button(
                            onClick = onGenerateMacroBriefing,
                            enabled = !macroBriefing.isLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("generate_macro_briefing_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (macroBriefing.content == null) "Strateji Özeti Oluştur" else "Özeti Yenile")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MarketRateCard(
    title: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .height(3.dp)
                    .width(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = NumericMediumStyle,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MacroPill(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = color.copy(alpha = 0.12f)
        ) {
            Text(
                text = value,
                style = NumericSmallStyle,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
