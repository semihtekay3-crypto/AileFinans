package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetType
import com.example.data.model.DebtType
import com.example.data.model.ExpenseCategory
import com.example.data.model.FamilyProfile
import com.example.data.model.GoalCategory
import com.example.data.model.MarketIndicators
import com.example.data.model.SavingsGoal
import com.example.data.repository.MacroOverrides

private fun parseTurkishDouble(raw: String): Double? {
    val cleaned = raw.trim().replace(" ", "").replace(",", ".")
    return cleaned.toDoubleOrNull()
}

@Composable
fun FamilyProfileDialog(
    profile: FamilyProfile,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var familyName by remember { mutableStateOf(profile.familyName) }
    var membersText by remember { mutableStateOf(profile.memberCount.toString()) }
    var primarySalaryText by remember { mutableStateOf(if (profile.primarySalary > 0) profile.primarySalary.toLong().toString() else "") }
    var secondarySalaryText by remember { mutableStateOf(if (profile.secondarySalary > 0) profile.secondarySalary.toLong().toString() else "") }
    var otherIncomeText by remember { mutableStateOf(if (profile.otherIncome > 0) profile.otherIncome.toLong().toString() else "") }
    var comfortBufferText by remember { mutableStateOf(profile.comfortBufferPercent.toInt().toString()) }
    var carTitle by remember { mutableStateOf(profile.carGoalTitle) }
    var carTargetText by remember { mutableStateOf(profile.carGoalTargetTry.toLong().toString()) }
    var carCurrentText by remember { mutableStateOf(if (profile.carGoalCurrentTry > 0) profile.carGoalCurrentTry.toLong().toString() else "") }
    var carInfText by remember { mutableStateOf(profile.carAnnualInflationPct.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aile Geliri ve Hedef Profili") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text("Aile Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = membersText,
                        onValueChange = { membersText = it.filter(Char::isDigit) },
                        label = { Text("Kişi Sayısı") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = comfortBufferText,
                        onValueChange = { comfortBufferText = it.filter(Char::isDigit) },
                        label = { Text("Konfor Payı %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = primarySalaryText,
                    onValueChange = { primarySalaryText = it },
                    label = { Text("1. Maaş (Aylık Net ₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("primary_salary_input")
                )
                OutlinedTextField(
                    value = secondarySalaryText,
                    onValueChange = { secondarySalaryText = it },
                    label = { Text("2. Maaş (Aylık Net ₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = otherIncomeText,
                    onValueChange = { otherIncomeText = it },
                    label = { Text("Ek Gelirler (Prim, Kira vb. ₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ana Hedef Bütçesi",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = carTitle,
                    onValueChange = { carTitle = it },
                    label = { Text("Hedef Başlığı") },
                    placeholder = { Text("Örn. Aile Hedef Bütçemiz, Ev Peşinatı, Yatırım") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = carTargetText,
                    onValueChange = { carTargetText = it },
                    label = { Text("Hedef Bütçe Tutarı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carCurrentText,
                        onValueChange = { carCurrentText = it },
                        label = { Text("Mevcut Hedef Birikimi (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carInfText,
                        onValueChange = { carInfText = it },
                        label = { Text("Yıllık Hedef Artışı %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        familyName.ifBlank { "Ailemiz" },
                        membersText.toIntOrNull()?.coerceIn(1, 12) ?: 3,
                        parseTurkishDouble(primarySalaryText) ?: 0.0,
                        parseTurkishDouble(secondarySalaryText) ?: 0.0,
                        parseTurkishDouble(otherIncomeText) ?: 0.0,
                        parseTurkishDouble(comfortBufferText)?.coerceIn(0.0, 50.0) ?: 15.0,
                        carTitle.ifBlank { "Aile Hedef Bütçemiz" },
                        parseTurkishDouble(carTargetText)?.coerceAtLeast(1000.0) ?: 3_000_000.0,
                        parseTurkishDouble(carCurrentText) ?: 0.0,
                        parseTurkishDouble(carInfText)?.coerceIn(0.0, 200.0) ?: 32.0
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, category: ExpenseCategory, amountTry: Double, note: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.MARKET) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Harcama Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Harcama Açıklaması") },
                    placeholder = { Text("Örn. Haftalık Market Alışverişi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; validationError = null },
                    label = { Text("Tutar (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Not (İsteğe Bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmount = parseTurkishDouble(amountText)
                    when {
                        title.isBlank() -> validationError = "Lütfen harcama açıklaması girin."
                        parsedAmount == null || parsedAmount <= 0.0 -> validationError = "Geçerli bir TL tutarı girin."
                        else -> {
                            onSave(title.trim(), selectedCategory, parsedAmount, note.takeIf { it.isNotBlank() })
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddInstallmentDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, debtType: DebtType, totalAmountTry: Double, totalMonths: Int, paidMonths: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var monthsText by remember { mutableStateOf("6") }
    var paidText by remember { mutableStateOf("0") }
    var selectedType by remember { mutableStateOf(DebtType.TAKSIT) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Taksit / Borç Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Başlık") },
                    placeholder = { Text("Örn. Kredi Kartı / Beyaz Eşya") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it; validationError = null },
                    label = { Text("Toplam Tutar (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthsText,
                        onValueChange = { monthsText = it.filter(Char::isDigit) },
                        label = { Text("Toplam Taksit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it.filter(Char::isDigit) },
                        label = { Text("Ödenen") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Borç Türü", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DebtType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseTurkishDouble(totalText)
                    val totalMonths = monthsText.toIntOrNull() ?: 0
                    val paidMonths = paidText.toIntOrNull() ?: 0
                    when {
                        title.isBlank() -> validationError = "Lütfen başlık girin."
                        amount == null || amount <= 0.0 -> validationError = "Geçerli toplam tutar girin."
                        totalMonths < 1 || totalMonths > 360 -> validationError = "Taksit sayısı 1-360 arası olmalı."
                        paidMonths < 0 || paidMonths > totalMonths -> validationError = "Ödenen taksit toplamı aşamaz."
                        else -> {
                            onSave(title.trim(), selectedType, amount, totalMonths, paidMonths)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_installment_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddAssetDialog(
    market: MarketIndicators,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        assetType: AssetType,
        quantity: Double,
        averageCostTry: Double,
        annualYieldPct: Double,
        forCarGoal: Boolean
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(AssetType.ALTIN_GRAM) }
    var name by remember { mutableStateOf("Altın Birikimimiz") }
    var quantityText by remember { mutableStateOf("") }
    var avgCostText by remember { mutableStateOf(market.goldGramTry.toInt().toString()) }
    var yieldText by remember { mutableStateOf(AssetType.ALTIN_GRAM.defaultAnnualYieldPct.toInt().toString()) }
    var forCarGoal by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Varlık / Birikim Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Varlık Türü", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssetType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                name = type.label
                                val unitPrice = when (type) {
                                    AssetType.ALTIN_GRAM -> market.goldGramTry.toInt().toString()
                                    AssetType.USD -> String.format("%.2f", market.usdTry)
                                    AssetType.EUR -> String.format("%.2f", market.eurTry)
                                    else -> "1"
                                }
                                avgCostText = unitPrice
                                yieldText = when (type) {
                                    AssetType.MEVDUAT -> market.depositNetAnnualPct.toInt().toString()
                                    else -> type.defaultAnnualYieldPct.toInt().toString()
                                }
                            },
                            label = { Text(type.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Varlık Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it; validationError = null },
                    label = { Text("Miktar (${selectedType.unitLabel})") },
                    placeholder = {
                        Text(
                            when (selectedType) {
                                AssetType.ALTIN_GRAM -> "Örn. 75 (gram)"
                                AssetType.USD -> "Örn. 5000 ($)"
                                AssetType.EUR -> "Örn. 3000 (€)"
                                else -> "Örn. 250000 (₺)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("asset_quantity_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = avgCostText,
                        onValueChange = { avgCostText = it },
                        label = { Text("Birim Maliyet (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yieldText,
                        onValueChange = { yieldText = it },
                        label = { Text("Beklenen Getiri %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ana hedef bütçesine dahil et",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = forCarGoal, onCheckedChange = { forCarGoal = it })
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = parseTurkishDouble(quantityText)
                    val cost = parseTurkishDouble(avgCostText) ?: 1.0
                    val yld = parseTurkishDouble(yieldText) ?: selectedType.defaultAnnualYieldPct
                    when {
                        name.isBlank() -> validationError = "Varlık adı girin."
                        qty == null || qty < 0.0 -> validationError = "Geçerli bir miktar girin."
                        else -> {
                            onSave(name.trim(), selectedType, qty, cost, yld, forCarGoal)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_asset_button")
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPrimaryGoalBudgetDialog(
    profile: FamilyProfile,
    onDismiss: () -> Unit,
    onSave: (title: String, targetTry: Double, currentTry: Double, inflationPct: Double) -> Unit
) {
    var title by remember(profile.carGoalTitle) { mutableStateOf(profile.carGoalTitle) }
    var targetText by remember(profile.carGoalTargetTry) { mutableStateOf(profile.carGoalTargetTry.toLong().toString()) }
    var currentText by remember(profile.carGoalCurrentTry) {
        mutableStateOf(if (profile.carGoalCurrentTry > 0) profile.carGoalCurrentTry.toLong().toString() else "0")
    }
    var inflationText by remember(profile.carAnnualInflationPct) {
        mutableStateOf(profile.carAnnualInflationPct.toInt().toString())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickBudgets = remember {
        listOf(
            "₺1 Mn" to 1_000_000L,
            "₺2 Mn" to 2_000_000L,
            "₺3 Mn" to 3_000_000L,
            "₺4 Mn" to 4_000_000L,
            "₺5 Mn" to 5_000_000L,
            "₺7,5 Mn" to 7_500_000L
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ana Hedef Bütçesini Belirle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Hedef Başlığı") },
                    placeholder = { Text("Örn. Aile Hedef Bütçemiz, Ev Peşinatı, Yatırım") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("primary_goal_title_input")
                )
                Text("Hızlı Bütçe Seçenekleri", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val parsedCurrentTarget = parseTurkishDouble(targetText)?.toLong()
                    quickBudgets.forEach { (label, amount) ->
                        FilterChip(
                            selected = parsedCurrentTarget == amount,
                            onClick = {
                                targetText = amount.toString()
                                validationError = null
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; validationError = null },
                    label = { Text("Hedef Bütçe Tutarı (₺)") },
                    placeholder = { Text("İstediğiniz tutarı yazın (örn. 3500000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("primary_goal_target_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { currentText = it },
                        label = { Text("Mevcut Birikim (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = inflationText,
                        onValueChange = { inflationText = it },
                        label = { Text("Yıllık Artış %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = parseTurkishDouble(targetText)
                    val current = parseTurkishDouble(currentText) ?: 0.0
                    val inf = parseTurkishDouble(inflationText) ?: 32.0
                    when {
                        title.isBlank() -> validationError = "Hedef başlığı girin."
                        target == null || target < 1_000.0 -> validationError = "En az 1.000 TL hedef bütçe girin."
                        else -> {
                            onSave(title.trim(), target, current.coerceAtLeast(0.0), inf.coerceIn(0.0, 200.0))
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_primary_goal_budget_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddGoalDialog(
    initialGoal: SavingsGoal? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, category: GoalCategory, targetTry: Double, currentTry: Double, inflationPct: Double) -> Unit
) {
    val isEditing = initialGoal != null
    var title by remember(initialGoal) { mutableStateOf(initialGoal?.title ?: "") }
    var targetText by remember(initialGoal) {
        mutableStateOf(initialGoal?.targetAmountTry?.toLong()?.toString() ?: "")
    }
    var currentText by remember(initialGoal) {
        mutableStateOf(initialGoal?.currentAmountTry?.toLong()?.toString() ?: "0")
    }
    var inflationText by remember(initialGoal) {
        mutableStateOf(initialGoal?.annualPriceInflationPct?.toInt()?.toString() ?: "35")
    }
    var selectedCategory by remember(initialGoal) {
        mutableStateOf(initialGoal?.categoryEnum ?: GoalCategory.DIGER)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickAmounts = remember {
        listOf(
            "₺500 Bin" to 500_000L,
            "₺1 Mn" to 1_000_000L,
            "₺3 Mn" to 3_000_000L,
            "₺5 Mn" to 5_000_000L
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Hedefi Düzenle" else "Yeni Aile Hedefi Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Hedef Adı") },
                    placeholder = { Text("Örn. Ev Peşinatı, Eğitim Fonu, Yatırım") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GoalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val parsedTarget = parseTurkishDouble(targetText)?.toLong()
                    quickAmounts.forEach { (label, amount) ->
                        FilterChip(
                            selected = parsedTarget == amount,
                            onClick = {
                                targetText = amount.toString()
                                validationError = null
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; validationError = null },
                    label = { Text("Hedef Bütçe Tutarı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { currentText = it },
                        label = { Text("Mevcut (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = inflationText,
                        onValueChange = { inflationText = it },
                        label = { Text("Yıllık Artış %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = parseTurkishDouble(targetText)
                    val current = parseTurkishDouble(currentText) ?: 0.0
                    val inf = parseTurkishDouble(inflationText) ?: 35.0
                    when {
                        title.isBlank() -> validationError = "Hedef adı girin."
                        target == null || target <= 0.0 -> validationError = "Geçerli hedef tutarı girin."
                        else -> {
                            onSave(title.trim(), selectedCategory, target, current.coerceAtLeast(0.0), inf.coerceIn(0.0, 200.0))
                            onDismiss()
                        }
                    }
                }
            ) {
                Text(if (isEditing) "Güncelle" else "Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
fun MacroOverridesDialog(
    current: MacroOverrides,
    onDismiss: () -> Unit,
    onSave: (annualInf: Double, monthlyInf: Double, policyRate: Double, depositNet: Double) -> Unit
) {
    var annualInf by remember { mutableStateOf(current.annualInflationPct.toString()) }
    var monthlyInf by remember { mutableStateOf(current.monthlyInflationPct.toString()) }
    var policyRate by remember { mutableStateOf(current.policyRatePct.toString()) }
    var depositNet by remember { mutableStateOf(current.depositNetAnnualPct.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ekonomik Oranları Güncelle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "TÜİK enflasyon, TCMB faizi ve bankanızın net mevduat oranını güncelleyerek tüm hesaplamaları anlık yenileyebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = annualInf,
                    onValueChange = { annualInf = it },
                    label = { Text("Yıllık TÜFE Enflasyonu (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthlyInf,
                    onValueChange = { monthlyInf = it },
                    label = { Text("Aylık Enflasyon (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = policyRate,
                    onValueChange = { policyRate = it },
                    label = { Text("TCMB Politika Faizi (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = depositNet,
                    onValueChange = { depositNet = it },
                    label = { Text("Net Mevduat Faizi (Stopaj Sonrası %)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        parseTurkishDouble(annualInf) ?: current.annualInflationPct,
                        parseTurkishDouble(monthlyInf) ?: current.monthlyInflationPct,
                        parseTurkishDouble(policyRate) ?: current.policyRatePct,
                        parseTurkishDouble(depositNet) ?: current.depositNetAnnualPct
                    )
                    onDismiss()
                }
            ) {
                Text("Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
