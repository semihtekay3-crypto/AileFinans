package com.example.data.repository

import com.example.data.local.ExpenseTransactionEntity
import com.example.data.local.FamilyAssetEntity
import com.example.data.local.FamilyFinanceDao
import com.example.data.local.FamilyProfileEntity
import com.example.data.local.InstallmentDebtEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.AssetType
import com.example.data.model.DebtType
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.FamilyAsset
import com.example.data.model.FamilyProfile
import com.example.data.model.GoalCategory
import com.example.data.model.InstallmentDebt
import com.example.data.model.SavingsGoal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FamilyFinanceRepository(
    private val dao: FamilyFinanceDao
) {
    fun observeProfile(): Flow<FamilyProfile> = dao.observeProfile().map { entity ->
        entity?.toModel() ?: FamilyProfile()
    }

    fun observeTransactions(): Flow<List<ExpenseTransaction>> = dao.observeTransactions().map { list ->
        list.map { it.toModel() }
    }

    fun observeInstallments(): Flow<List<InstallmentDebt>> = dao.observeInstallments().map { list ->
        list.map { it.toModel() }
    }

    fun observeAssets(): Flow<List<FamilyAsset>> = dao.observeAssets().map { list ->
        list.map { it.toModel() }
    }

    fun observeGoals(): Flow<List<SavingsGoal>> = dao.observeGoals().map { list ->
        list.map { it.toModel() }
    }

    suspend fun ensureProfileExists(): Result<Unit> {
        return try {
            val existing = dao.getProfileOnce()
            if (existing == null) {
                val now = System.currentTimeMillis()
                dao.upsertProfile(
                    FamilyProfileEntity(
                        id = "local_family",
                        familyName = "Ailemiz",
                        memberCount = 3L,
                        primarySalary = 0.0,
                        secondarySalary = 0.0,
                        otherIncome = 0.0,
                        comfortBufferPercent = 15.0,
                        carGoalTitle = "Aile Hedef Bütçemiz",
                        carGoalTargetTry = 3_000_000.0,
                        carGoalCurrentTry = 0.0,
                        carAnnualInflationPct = 32.0,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveFamilyProfile(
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
    ): Result<Unit> {
        return try {
            val existing = dao.getProfileOnce()
            val now = System.currentTimeMillis()
            val cleanName = familyName.trim().ifBlank { "Ailemiz" }.take(60)
            val cleanMembers = memberCount.coerceIn(1, 12).toLong()
            val cleanPrimary = primarySalary.coerceIn(0.0, 50_000_000.0)
            val cleanSecondary = secondarySalary.coerceIn(0.0, 50_000_000.0)
            val cleanOther = otherIncome.coerceIn(0.0, 50_000_000.0)
            val cleanComfort = comfortBufferPercent.coerceIn(0.0, 50.0)
            val cleanGoalTitle = carGoalTitle.trim().ifBlank { "Aile Hedef Bütçemiz" }.take(80)
            val cleanGoalTarget = carGoalTargetTry.coerceIn(1_000.0, 1_000_000_000.0)
            val cleanGoalCurrent = carGoalCurrentTry.coerceIn(0.0, 1_000_000_000.0)
            val cleanCarInf = carAnnualInflationPct.coerceIn(0.0, 200.0)

            dao.upsertProfile(
                FamilyProfileEntity(
                    id = "local_family",
                    familyName = cleanName,
                    memberCount = cleanMembers,
                    primarySalary = cleanPrimary,
                    secondarySalary = cleanSecondary,
                    otherIncome = cleanOther,
                    comfortBufferPercent = cleanComfort,
                    carGoalTitle = cleanGoalTitle,
                    carGoalTargetTry = cleanGoalTarget,
                    carGoalCurrentTry = cleanGoalCurrent,
                    carAnnualInflationPct = cleanCarInf,
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePrimaryGoalBudget(
        title: String,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualInflationPct: Double
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim().ifBlank { "Aile Hedef Bütçemiz" }.take(80)
            val cleanTarget = targetAmountTry.coerceIn(1_000.0, 1_000_000_000.0)
            val cleanCurrent = currentAmountTry.coerceIn(0.0, 1_000_000_000.0)
            val cleanInf = annualInflationPct.coerceIn(0.0, 200.0)
            val now = System.currentTimeMillis()

            val existing = dao.getProfileOnce()
            if (existing == null) {
                dao.upsertProfile(
                    FamilyProfileEntity(
                        id = "local_family",
                        carGoalTitle = cleanTitle,
                        carGoalTargetTry = cleanTarget,
                        carGoalCurrentTry = cleanCurrent,
                        carAnnualInflationPct = cleanInf,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                )
            } else {
                dao.updatePrimaryGoalBudget(
                    title = cleanTitle,
                    targetTry = cleanTarget,
                    currentTry = cleanCurrent,
                    inflationPct = cleanInf,
                    updatedAtMs = now
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        title: String,
        category: ExpenseCategory,
        amountTry: Double,
        note: String? = null,
        dateEpochMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Harcama başlığı boş olamaz." }
            require(amountTry > 0.0 && amountTry <= 100_000_000.0) { "Geçerli bir tutar girin." }
            val cleanNote = note?.trim()?.take(200)?.ifEmpty { null }
            val now = System.currentTimeMillis()

            dao.insertTransaction(
                ExpenseTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    category = category.name,
                    amountTry = amountTry,
                    dateEpochMs = dateEpochMs,
                    note = cleanNote,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        return try {
            require(transactionId.isNotBlank()) { "Geçersiz işlem ID." }
            dao.deleteTransactionById(transactionId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addInstallment(
        title: String,
        debtType: DebtType,
        totalAmountTry: Double,
        totalMonths: Int,
        paidMonths: Int = 0
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Taksit başlığı boş olamaz." }
            require(totalAmountTry > 0.0 && totalAmountTry <= 500_000_000.0) { "Geçerli tutar girin." }
            val cleanTotalMonths = totalMonths.coerceIn(1, 360)
            val cleanPaidMonths = paidMonths.coerceIn(0, cleanTotalMonths)
            val monthlyPayment = totalAmountTry / cleanTotalMonths.toDouble()
            val now = System.currentTimeMillis()

            dao.insertInstallment(
                InstallmentDebtEntity(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    debtType = debtType.name,
                    monthlyPaymentTry = monthlyPayment,
                    totalMonths = cleanTotalMonths.toLong(),
                    paidMonths = cleanPaidMonths.toLong(),
                    totalAmountTry = totalAmountTry,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementInstallmentPaid(installment: InstallmentDebt): Result<Unit> {
        return try {
            require(installment.id.isNotBlank()) { "Geçersiz taksit ID." }
            val nextPaid = (installment.paidMonths + 1L).coerceAtMost(installment.totalMonths)
            dao.updateInstallmentPaid(
                id = installment.id,
                paidMonths = nextPaid,
                updatedAtMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteInstallment(installmentId: String): Result<Unit> {
        return try {
            require(installmentId.isNotBlank()) { "Geçersiz taksit ID." }
            dao.deleteInstallmentById(installmentId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addAsset(
        name: String,
        assetType: AssetType,
        quantity: Double,
        averageCostTry: Double,
        annualYieldPct: Double,
        forCarGoal: Boolean
    ): Result<Unit> {
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Varlık adı boş olamaz." }
            require(quantity >= 0.0 && quantity <= 1_000_000_000.0) { "Geçerli miktar girin." }
            val cleanCost = averageCostTry.coerceIn(0.0, 1_000_000_000.0)
            val cleanYield = annualYieldPct.coerceIn(0.0, 200.0)
            val now = System.currentTimeMillis()

            dao.insertAsset(
                FamilyAssetEntity(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    assetType = assetType.name,
                    quantity = quantity,
                    averageCostTry = cleanCost,
                    annualYieldPct = cleanYield,
                    forCarGoal = forCarGoal,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(assetId: String): Result<Unit> {
        return try {
            require(assetId.isNotBlank()) { "Geçersiz varlık ID." }
            dao.deleteAssetById(assetId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addGoal(
        title: String,
        category: GoalCategory,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualPriceInflationPct: Double,
        priority: Int = 2
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Hedef adı boş olamaz." }
            require(targetAmountTry > 0.0 && targetAmountTry <= 1_000_000_000.0) { "Geçerli hedef tutarı girin." }
            val cleanCurrent = currentAmountTry.coerceIn(0.0, 1_000_000_000.0)
            val cleanInf = annualPriceInflationPct.coerceIn(0.0, 200.0)
            val cleanPriority = priority.coerceIn(1, 5).toLong()
            val now = System.currentTimeMillis()

            dao.insertGoal(
                SavingsGoalEntity(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    category = category.name,
                    targetAmountTry = targetAmountTry,
                    currentAmountTry = cleanCurrent,
                    annualPriceInflationPct = cleanInf,
                    priority = cleanPriority,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateGoal(
        goalId: String,
        title: String,
        category: GoalCategory,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualPriceInflationPct: Double
    ): Result<Unit> {
        return try {
            require(goalId.isNotBlank()) { "Geçersiz hedef ID." }
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Hedef adı boş olamaz." }
            require(targetAmountTry > 0.0 && targetAmountTry <= 1_000_000_000.0) { "Geçerli hedef tutarı girin." }
            val cleanCurrent = currentAmountTry.coerceIn(0.0, 1_000_000_000.0)
            val cleanInf = annualPriceInflationPct.coerceIn(0.0, 200.0)

            dao.updateGoal(
                id = goalId,
                title = cleanTitle,
                category = category.name,
                targetAmountTry = targetAmountTry,
                currentAmountTry = cleanCurrent,
                annualPriceInflationPct = cleanInf,
                updatedAtMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        return try {
            require(goalId.isNotBlank()) { "Geçersiz hedef ID." }
            dao.deleteGoalById(goalId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
