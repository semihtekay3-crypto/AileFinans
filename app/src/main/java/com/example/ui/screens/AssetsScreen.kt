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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.TurkishFormatters
import com.example.data.model.AssetType
import com.example.data.model.FinancialSnapshot
import com.example.ui.components.DonutSlice
import com.example.ui.components.FinanceChartPalette
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericHeroStyle
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle

@Composable
fun AssetsScreen(
    snapshot: FinancialSnapshot,
    onAddAsset: () -> Unit,
    onDeleteAsset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current

    val donutSlices = remember(snapshot.assetTypeTotals) {
        snapshot.assetTypeTotals.entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.value }
            .mapIndexed { idx, entry ->
                DonutSlice(
                    label = entry.key.label,
                    value = entry.value,
                    color = FinanceChartPalette[idx % FinanceChartPalette.size]
                )
            }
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
                    Column {
                        Text(
                            text = "Varlıklar & Alım Gücü",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Portföy dağılımı, getiriler ve enflasyon kalkanı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onAddAsset,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("assets_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Varlık")
                    }
                }
            }

            // Purchasing Power Shield Card
            item {
                val realPositive = snapshot.weightedPortfolioRealReturnPct >= 0.0
                val shieldColor = if (realPositive) financeColors.positive else financeColors.negative
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(shieldColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = shieldColor)
                                }
                                Column {
                                    Text(
                                        text = "Alım Gücü Koruma Endeksi",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (realPositive) "Enflasyonun üzerinde korunuyor" else "Enflasyon erimesine açık",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = shieldColor
                                    )
                                }
                            }
                            Text(
                                text = TurkishFormatters.formatPercent(snapshot.weightedPortfolioRealReturnPct),
                                style = NumericLargeStyle,
                                color = shieldColor
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Toplam Portföy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = TurkishFormatters.formatTry(snapshot.totalAssetsTry),
                                    style = NumericMediumStyle
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Yıllık Reel Fark",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = TurkishFormatters.formatTry(snapshot.annualPurchasingPowerDeltaTry),
                                    style = NumericMediumStyle,
                                    color = shieldColor
                                )
                            }
                        }
                    }
                }
            }

            // Portfolio Distribution Donut Chart
            if (donutSlices.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Portföy Dağılımı", style = MaterialTheme.typography.titleMedium)
                            InteractiveDonutChart(
                                slices = donutSlices,
                                centerTitle = "Varlık",
                                centerValue = TurkishFormatters.formatCompactTry(snapshot.totalAssetsTry)
                            )
                        }
                    }
                }
            }

            // Asset Holdings List
            item {
                Text(
                    text = "Birikim ve Yatırımlarınız (${snapshot.valuedAssets.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (snapshot.valuedAssets.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text("Henüz kayıtlı varlık yok", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Gram altın, dolar, euro, vadeli mevduat veya TL nakit birikimlerinizi ekleyerek canlı değerlemeyi izleyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(snapshot.valuedAssets, key = { it.asset.id.ifBlank { it.asset.name } }) { item ->
                    val plPositive = item.profitLossTry >= 0.0
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(item.asset.name, style = MaterialTheme.typography.titleSmall)
                                    if (item.asset.forCarGoal) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flag,
                                                    contentDescription = "Ana hedef bütçesine dahil",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Hedef",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                val qtyStr = when (item.asset.assetTypeEnum) {
                                    AssetType.TL_NAKIT, AssetType.MEVDUAT, AssetType.FON_HISSE ->
                                        TurkishFormatters.formatTry(item.asset.quantity)
                                    else -> "${TurkishFormatters.formatNumber(item.asset.quantity, 2)} ${item.asset.assetTypeEnum.unitLabel}"
                                }
                                Text(
                                    text = "${item.asset.assetTypeEnum.label} • $qtyStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Beklenen Reel: ${TurkishFormatters.formatPercent(item.expectedRealReturnPct)}",
                                    style = NumericSmallStyle,
                                    color = if (item.expectedRealReturnPct >= 0) financeColors.positive else financeColors.negative
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = TurkishFormatters.formatTry(item.currentValueTry),
                                        style = NumericMediumStyle
                                    )
                                    if (item.profitLossTry != 0.0) {
                                        Text(
                                            text = TurkishFormatters.formatPercent(item.profitLossPct),
                                            style = NumericSmallStyle,
                                            color = if (plPositive) financeColors.positive else financeColors.negative
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteAsset(item.asset.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Varlığı sil",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Proactive Anti-Inflation Strategy Recommendation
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
                            text = "Proaktif Enflasyon Kalkanı Modeli",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Yıllık %${TurkishFormatters.formatNumber(snapshot.market.annualInflationPct, 1)} enflasyon ve %${TurkishFormatters.formatNumber(snapshot.market.depositNetAnnualPct, 1)} net mevduat ortamı için önerilen dengeli dağılım:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        snapshot.antiInflationStrategy.forEach { alloc ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(alloc.label, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "%${alloc.recommendedPercent}",
                                        style = NumericSmallStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { alloc.recommendedPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                                Text(
                                    text = alloc.rationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
