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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.TurkishFormatters
import com.example.data.model.ExpenseTransaction
import com.example.data.model.FinancialSnapshot
import com.example.data.model.InstallmentDebt
import com.example.ui.components.DonutSlice
import com.example.ui.components.FinanceChartPalette
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle

@Composable
fun BudgetScreen(
    snapshot: FinancialSnapshot,
    transactions: List<ExpenseTransaction>,
    installments: List<InstallmentDebt>,
    onEditIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onDeleteExpense: (String) -> Unit,
    onAddInstallment: () -> Unit,
    onMarkInstallmentPaid: (InstallmentDebt) -> Unit,
    onDeleteInstallment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Harcamalar, 1 = Taksitler & Borçlar
    val financeColors = LocalFinanceColors.current

    val donutSlices = remember(snapshot.categoryTotals) {
        snapshot.categoryTotals.entries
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
                            text = "Aile Bütçesi",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Yaşam masrafları, harcamalar ve taksit planı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onEditIncome,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("budget_edit_income_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gelirler")
                    }
                }
            }

            // Monthly Summary Metrics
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BudgetMetric("Toplam Gelir", TurkishFormatters.formatTry(snapshot.monthlyIncomeTry), financeColors.positive)
                            BudgetMetric("Harcamalar", TurkishFormatters.formatTry(snapshot.monthlyExpensesTry), financeColors.negative)
                            BudgetMetric("Taksitler", TurkishFormatters.formatTry(snapshot.monthlyInstallmentsTry), financeColors.warning)
                        }
                        val totalOutflow = snapshot.monthlyExpensesTry + snapshot.monthlyInstallmentsTry
                        val usageFraction = if (snapshot.monthlyIncomeTry > 0.0) {
                            (totalOutflow / snapshot.monthlyIncomeTry).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { usageFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (usageFraction > 0.85f) financeColors.negative else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Konfor Tamponu: ${TurkishFormatters.formatTry(snapshot.comfortBufferTry)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Birikim: ${TurkishFormatters.formatTry(snapshot.safeMonthlySavingsTry)}",
                                style = NumericSmallStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Expense Category Breakdown Chart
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
                            Text(
                                text = "Harcama Dağılımı",
                                style = MaterialTheme.typography.titleMedium
                            )
                            InteractiveDonutChart(
                                slices = donutSlices,
                                centerTitle = "Toplam",
                                centerValue = TurkishFormatters.formatCompactTry(snapshot.monthlyExpensesTry)
                            )
                        }
                    }
                }
            }

            // Tab Switcher + Action Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = { Text("Harcamalar (${transactions.size})") },
                            modifier = Modifier.testTag("tab_expenses")
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("Taksitler (${installments.size})") },
                            modifier = Modifier.testTag("tab_installments")
                        )
                    }
                    Button(
                        onClick = { if (selectedTab == 0) onAddExpense() else onAddInstallment() },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("budget_add_item_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedTab == 0) "Ekle" else "Taksit")
                    }
                }
            }

            if (selectedTab == 0) {
                if (transactions.isEmpty()) {
                    item {
                        EmptyBudgetCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Henüz harcama kaydı yok",
                            subtitle = "Günlük market, fatura veya yaşam harcamalarınızı ekleyin ya da AI Asistan'a yazarak kaydedin."
                        )
                    }
                } else {
                    items(transactions, key = { it.id.ifBlank { "${it.title}_${it.dateEpochMs}" } }) { tx ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${tx.categoryEnum.label} • ${TurkishFormatters.formatDate(tx.dateEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!tx.note.isNullOrBlank()) {
                                        Text(
                                            text = tx.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "-${TurkishFormatters.formatTry(tx.amountTry)}",
                                        style = NumericMediumStyle,
                                        color = financeColors.negative
                                    )
                                    IconButton(onClick = { onDeleteExpense(tx.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Harcamayı sil",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (installments.isEmpty()) {
                    item {
                        EmptyBudgetCard(
                            icon = Icons.Rounded.CreditCard,
                            title = "Aktif taksit veya borç kaydı yok",
                            subtitle = "Kredi kartı taksitlerinizi ve kredilerinizi ekleyerek aylık borç yükünüzü ve kalan vadeyi takip edin."
                        )
                    }
                } else {
                    items(installments, key = { it.id.ifBlank { it.title } }) { inst ->
                        val progress = if (inst.totalMonths > 0) {
                            (inst.paidMonths.toFloat() / inst.totalMonths.toFloat()).coerceIn(0f, 1f)
                        } else 1f
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inst.title,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${inst.debtTypeEnum.label} • ${inst.paidMonths}/${inst.totalMonths} Taksit Ödendi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${TurkishFormatters.formatTry(inst.monthlyPaymentTry)}/ay",
                                        style = NumericMediumStyle,
                                        color = financeColors.warning
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kalan Borç: ${TurkishFormatters.formatTry(inst.remainingBalanceTry)}",
                                        style = NumericSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (inst.remainingMonths > 0) {
                                            FilledTonalButton(
                                                onClick = { onMarkInstallmentPaid(inst) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircleOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("+1 Ödendi", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteInstallment(inst.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Taksiti sil",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun BudgetMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = NumericMediumStyle,
            color = color
        )
    }
}

@Composable
private fun EmptyBudgetCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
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
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
