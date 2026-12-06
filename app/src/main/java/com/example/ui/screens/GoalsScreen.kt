package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TurkishFormatters
import com.example.data.model.FinancialAnalytics
import com.example.data.model.FinancialSnapshot
import com.example.data.model.SavingsGoal
import com.example.ui.components.CarGoalProjectionChart
import com.example.ui.theme.GoldSecondaryDark
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericHeroStyle
import com.example.ui.theme.NumericSmallStyle
import kotlin.math.abs
import kotlin.math.roundToInt

private fun isCarGoalTitle(title: String): Boolean {
    val lower = title.lowercase()
    return lower.contains("otomobil") || lower.contains("araba") || lower.contains("araç") || lower.contains("suv")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    snapshot: FinancialSnapshot,
    goals: List<SavingsGoal>,
    onEditPrimaryBudget: () -> Unit,
    onQuickUpdatePrimaryBudget: (title: String, targetTry: Double, currentTry: Double, inflationPct: Double) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val baseProjection = snapshot.carGoalProjection

    // Allow simulating either the primary target budget (null) or any secondary family goal (goal.id)
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    val activeSecondaryGoal = remember(selectedGoalId, goals) {
        goals.firstOrNull { it.id == selectedGoalId }
    }

    val activeTitle = activeSecondaryGoal?.title ?: snapshot.profile.carGoalTitle
    val activeTargetTry = activeSecondaryGoal?.targetAmountTry ?: baseProjection.currentTargetTry
    val activeCurrentSavingsTry = activeSecondaryGoal?.currentAmountTry ?: baseProjection.currentCarSavingsTry
    val activeBaseInflationPct = activeSecondaryGoal?.annualPriceInflationPct ?: snapshot.profile.carAnnualInflationPct
    val activeProgressFraction = if (activeTargetTry > 0.0) {
        (activeCurrentSavingsTry / activeTargetTry).toFloat().coerceIn(0f, 1f)
    } else 0f

    // Interactive What-If Economic Simulator state
    var extraMonthlyTry by remember { mutableFloatStateOf(0f) }
    var simulatedInflationPct by remember(selectedGoalId, activeBaseInflationPct) {
        mutableFloatStateOf(activeBaseInflationPct.toFloat().coerceIn(5f, 65f))
    }
    var strategyPreset by remember { mutableIntStateOf(0) } // 0: Mevcut, 1: Sadece TL, 2: Mevduat, 3: Altın+Mevduat Kalkanı

    val simulatedPortfolioReturnPct = when (strategyPreset) {
        1 -> 0.0
        2 -> snapshot.market.depositNetAnnualPct
        3 -> (snapshot.market.expectedGoldAnnualPct * 0.55 + snapshot.market.depositNetAnnualPct * 0.45)
        else -> snapshot.weightedPortfolioNominalReturnPct
    }

    val simulatedProjection = remember(
        activeCurrentSavingsTry,
        activeTargetTry,
        snapshot.safeMonthlySavingsTry,
        extraMonthlyTry,
        simulatedPortfolioReturnPct,
        simulatedInflationPct
    ) {
        FinancialAnalytics.simulateCarGoal(
            currentSavingsTry = activeCurrentSavingsTry,
            targetCarPriceTry = activeTargetTry,
            monthlyContributionTry = (snapshot.safeMonthlySavingsTry + extraMonthlyTry.toDouble()).coerceAtLeast(0.0),
            annualPortfolioReturnPct = simulatedPortfolioReturnPct,
            annualCarInflationPct = simulatedInflationPct.toDouble()
        )
    }

    val quickBudgets = remember {
        listOf(
            "₺1 Mn" to 1_000_000.0,
            "₺2 Mn" to 2_000_000.0,
            "₺3 Mn" to 3_000_000.0,
            "₺4 Mn" to 4_000_000.0,
            "₺5 Mn" to 5_000_000.0,
            "₺7,5 Mn" to 7_500_000.0
        )
    }

    val showCarArtwork = isCarGoalTitle(activeTitle)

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
                        Text("Hedef Bütçelerimiz", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "İstediğiniz bütçeyi belirleyin, enflasyona göre takip edin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onEditPrimaryBudget,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("edit_primary_budget_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bütçe Gir")
                    }
                }
            }

            // Dynamic Target Budget Hero Banner Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                        .clip(RoundedCornerShape(26.dp))
                ) {
                    Image(
                        painter = painterResource(
                            id = if (showCarArtwork) {
                                R.drawable.img_car_goal_hero_1796561034987
                            } else {
                                R.drawable.img_auth_hero_1796561034287
                            }
                        ),
                        contentDescription = "Hedef bütçe görseli",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Black.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showCarArtwork) Icons.Rounded.DirectionsCar else Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = GoldSecondaryDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = activeTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldSecondaryDark.copy(alpha = 0.28f)
                            ) {
                                Text(
                                    text = "%${(activeProgressFraction * 100).roundToInt()}",
                                    style = NumericSmallStyle,
                                    color = GoldSecondaryDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = TurkishFormatters.formatTry(activeTargetTry),
                                style = NumericHeroStyle,
                                color = Color.White
                            )
                            LinearProgressIndicator(
                                progress = { activeProgressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = GoldSecondaryDark,
                                trackColor = Color.White.copy(alpha = 0.24f),
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Mevcut: ${TurkishFormatters.formatTry(activeCurrentSavingsTry)}",
                                    style = NumericSmallStyle,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = "Hedef Tarih: ${simulatedProjection.estimatedDateLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldSecondaryDark
                                )
                            }
                        }
                    }
                }
            }

            // Quick Target Budget Switcher Card (1-Tap 1M..7.5M + Custom Amount)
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hızlı Hedef Bütçe Seçimi",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Tek dokunuşla hedef bütçeyi değiştirin veya özel tutar girin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onEditPrimaryBudget,
                                modifier = Modifier.testTag("custom_budget_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Özel bütçe tutarı gir",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickBudgets.forEach { (label, amount) ->
                                val isCurrentPrimary = selectedGoalId == null &&
                                    abs(snapshot.profile.carGoalTargetTry - amount) < 1_000.0
                                FilterChip(
                                    selected = isCurrentPrimary,
                                    onClick = {
                                        selectedGoalId = null
                                        onQuickUpdatePrimaryBudget(
                                            snapshot.profile.carGoalTitle,
                                            amount,
                                            snapshot.profile.carGoalCurrentTry,
                                            snapshot.profile.carAnnualInflationPct
                                        )
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("quick_budget_${amount.toLong()}")
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = onEditPrimaryBudget,
                                label = { Text("Özel Tutar...", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("quick_budget_custom")
                            )
                        }

                        // Switch active simulator between primary budget and any added goal
                        if (goals.isNotEmpty()) {
                            Text(
                                text = "Simülatörde İncelenen Hedef",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = selectedGoalId == null,
                                    onClick = { selectedGoalId = null },
                                    label = {
                                        Text(
                                            text = snapshot.profile.carGoalTitle,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                                goals.forEach { goal ->
                                    FilterChip(
                                        selected = selectedGoalId == goal.id,
                                        onClick = { selectedGoalId = goal.id },
                                        label = {
                                            Text(
                                                text = "${goal.title} (${TurkishFormatters.formatCompactTry(goal.targetAmountTry)})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Target Budget Economic Scenario Simulator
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
                        Column {
                            Text(
                                text = "Dinamik Hedef Simülatörü",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$activeTitle için enflasyon ve portföy getirisi analizi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Result KPI banner
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Tahmini Ulaşım Tarihi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = simulatedProjection.estimatedDateLabel,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (simulatedProjection.isInflationOutpacing) financeColors.negative else MaterialTheme.colorScheme.primary
                                    )
                                    if (simulatedProjection.monthsToGoal != null && simulatedProjection.monthsToGoal > 0) {
                                        Text(
                                            text = "${simulatedProjection.monthsToGoal} ay sonra • Enflasyonlu hedef tutar: ${TurkishFormatters.formatCompactTry(simulatedProjection.projectedFinalCarPriceTry)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Projection Dual Curve Canvas Chart
                        CarGoalProjectionChart(
                            points = simulatedProjection.points,
                            reachedMonth = simulatedProjection.monthsToGoal
                        )

                        Text(
                            text = "Birikim Stratejisi Senaryosu",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val labels = listOf(
                                "Mevcut (%${snapshot.weightedPortfolioNominalReturnPct.roundToInt()})",
                                "Sadece TL (%0)",
                                "Mevduat (%${snapshot.market.depositNetAnnualPct.roundToInt()})",
                                "Altın + Mevduat (%${((snapshot.market.expectedGoldAnnualPct * 0.55 + snapshot.market.depositNetAnnualPct * 0.45)).roundToInt()})"
                            )
                            labels.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = strategyPreset == idx,
                                    onClick = { strategyPreset = idx },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        // Extra Monthly Contribution Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Aylık Ek Birikim", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "+${TurkishFormatters.formatTry(extraMonthlyTry.toDouble())}/ay",
                                style = NumericSmallStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = extraMonthlyTry,
                            onValueChange = { extraMonthlyTry = (it / 2_500f).roundToInt() * 2_500f },
                            valueRange = 0f..60_000f
                        )

                        // Target Budget Annual Inflation Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Yıllık Hedef Fiyat Artışı", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "%${simulatedInflationPct.roundToInt()}",
                                style = NumericSmallStyle,
                                color = financeColors.warning
                            )
                        }
                        Slider(
                            value = simulatedInflationPct,
                            onValueChange = { simulatedInflationPct = it.roundToInt().toFloat() },
                            valueRange = 5f..65f
                        )
                    }
                }
            }

            // Secondary Family Goals Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Diğer Aile Hedefleri (${goals.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Button(
                        onClick = onAddGoal,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_goal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hedef Ekle")
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Ev peşinatı, otomobil, yatırım fonu, acil durum fonu veya eğitim bütçesi gibi istediğiniz kadar ek hedef ekleyip simüle edebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(goals, key = { it.id.ifBlank { it.title } }) { goal ->
                    val frac = if (goal.targetAmountTry > 0.0) {
                        (goal.currentAmountTry / goal.targetAmountTry).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val isSelected = selectedGoalId == goal.id
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedGoalId = if (isSelected) null else goal.id
                            }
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(goal.title, style = MaterialTheme.typography.titleSmall)
                                        if (isSelected) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "Simülatörde",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${goal.categoryEnum.label} • Yıllık %${goal.annualPriceInflationPct.roundToInt()} artış",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onEditGoal(goal) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Hedefi düzenle",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (selectedGoalId == goal.id) selectedGoalId = null
                                            onDeleteGoal(goal.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hedefi sil",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = TurkishFormatters.formatTry(goal.currentAmountTry),
                                    style = NumericSmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = TurkishFormatters.formatTry(goal.targetAmountTry),
                                    style = NumericSmallStyle,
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
