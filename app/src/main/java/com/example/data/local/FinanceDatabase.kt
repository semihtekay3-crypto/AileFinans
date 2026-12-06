package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ExpenseTransaction
import com.example.data.model.FamilyAsset
import com.example.data.model.FamilyProfile
import com.example.data.model.InstallmentDebt
import com.example.data.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "family_profile")
data class FamilyProfileEntity(
    @PrimaryKey val id: String = "local_family",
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
    fun toModel(): FamilyProfile = FamilyProfile(
        id = id,
        userId = "local",
        familyName = familyName,
        memberCount = memberCount,
        primarySalary = primarySalary,
        secondarySalary = secondarySalary,
        otherIncome = otherIncome,
        comfortBufferPercent = comfortBufferPercent,
        carGoalTitle = carGoalTitle,
        carGoalTargetTry = carGoalTargetTry,
        carGoalCurrentTry = carGoalCurrentTry,
        carAnnualInflationPct = carAnnualInflationPct,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "expense_transactions")
data class ExpenseTransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amountTry: Double,
    val dateEpochMs: Long,
    val note: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): ExpenseTransaction = ExpenseTransaction(
        id = id,
        userId = "local",
        title = title,
        category = category,
        amountTry = amountTry,
        dateEpochMs = dateEpochMs,
        note = note,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "installment_debts")
data class InstallmentDebtEntity(
    @PrimaryKey val id: String,
    val title: String,
    val debtType: String,
    val monthlyPaymentTry: Double,
    val totalMonths: Long,
    val paidMonths: Long,
    val totalAmountTry: Double,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): InstallmentDebt = InstallmentDebt(
        id = id,
        userId = "local",
        title = title,
        debtType = debtType,
        monthlyPaymentTry = monthlyPaymentTry,
        totalMonths = totalMonths,
        paidMonths = paidMonths,
        totalAmountTry = totalAmountTry,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "family_assets")
data class FamilyAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val assetType: String,
    val quantity: Double,
    val averageCostTry: Double,
    val annualYieldPct: Double,
    val forCarGoal: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): FamilyAsset = FamilyAsset(
        id = id,
        userId = "local",
        name = name,
        assetType = assetType,
        quantity = quantity,
        averageCostTry = averageCostTry,
        annualYieldPct = annualYieldPct,
        forCarGoal = forCarGoal,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val targetAmountTry: Double,
    val currentAmountTry: Double,
    val annualPriceInflationPct: Double,
    val priority: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): SavingsGoal = SavingsGoal(
        id = id,
        userId = "local",
        title = title,
        category = category,
        targetAmountTry = targetAmountTry,
        currentAmountTry = currentAmountTry,
        annualPriceInflationPct = annualPriceInflationPct,
        priority = priority,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Dao
interface FamilyFinanceDao {
    @Query("SELECT * FROM family_profile WHERE id = 'local_family' LIMIT 1")
    fun observeProfile(): Flow<FamilyProfileEntity?>

    @Query("SELECT * FROM family_profile WHERE id = 'local_family' LIMIT 1")
    suspend fun getProfileOnce(): FamilyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: FamilyProfileEntity)

    @Query(
        """
        UPDATE family_profile
        SET carGoalTitle = :title,
            carGoalTargetTry = :targetTry,
            carGoalCurrentTry = :currentTry,
            carAnnualInflationPct = :inflationPct,
            updatedAtMs = :updatedAtMs
        WHERE id = 'local_family'
        """
    )
    suspend fun updatePrimaryGoalBudget(
        title: String,
        targetTry: Double,
        currentTry: Double,
        inflationPct: Double,
        updatedAtMs: Long
    )

    @Query("SELECT * FROM expense_transactions ORDER BY dateEpochMs DESC")
    fun observeTransactions(): Flow<List<ExpenseTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entity: ExpenseTransactionEntity)

    @Query("DELETE FROM expense_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("SELECT * FROM installment_debts ORDER BY createdAtMs DESC")
    fun observeInstallments(): Flow<List<InstallmentDebtEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(entity: InstallmentDebtEntity)

    @Query("UPDATE installment_debts SET paidMonths = :paidMonths, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateInstallmentPaid(id: String, paidMonths: Long, updatedAtMs: Long)

    @Query("DELETE FROM installment_debts WHERE id = :id")
    suspend fun deleteInstallmentById(id: String)

    @Query("SELECT * FROM family_assets ORDER BY createdAtMs DESC")
    fun observeAssets(): Flow<List<FamilyAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(entity: FamilyAssetEntity)

    @Query("DELETE FROM family_assets WHERE id = :id")
    suspend fun deleteAssetById(id: String)

    @Query("SELECT * FROM savings_goals ORDER BY priority ASC, createdAtMs DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(entity: SavingsGoalEntity)

    @Query(
        """
        UPDATE savings_goals
        SET title = :title,
            category = :category,
            targetAmountTry = :targetAmountTry,
            currentAmountTry = :currentAmountTry,
            annualPriceInflationPct = :annualPriceInflationPct,
            updatedAtMs = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun updateGoal(
        id: String,
        title: String,
        category: String,
        targetAmountTry: Double,
        currentAmountTry: Double,
        annualPriceInflationPct: Double,
        updatedAtMs: Long
    )

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)
}

@Database(
    entities = [
        FamilyProfileEntity::class,
        ExpenseTransactionEntity::class,
        InstallmentDebtEntity::class,
        FamilyAssetEntity::class,
        SavingsGoalEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun financeDao(): FamilyFinanceDao

    companion object {
        @Volatile
        private var INSTANCE: FinanceDatabase? = null

        fun getInstance(context: Context): FinanceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinanceDatabase::class.java,
                    "aile_finans_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
