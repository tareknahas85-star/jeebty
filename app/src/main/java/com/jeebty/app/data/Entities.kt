package com.jeebty.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "envelopes")
data class EnvelopeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String, // "fixed", "variable", "saving", "emergency"
    val budget: Double = 0.0,
    val updatedAt: String,
    @ColumnInfo(defaultValue = "USD") val currency: String = "USD"
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val kind: String, // "income", "expense", "allocation", "transfer"
    val amount: Double,
    val currency: String, // "USD", "SYP"
    val fx: Double,
    val envelopeId: String,
    val fromId: String = "",
    val note: String = "",
    val date: String, // YYYY-MM-DD
    val updatedAt: String,
    val deleted: Boolean = false,
    val sharedId: String = "",
    // kind="exchange": amount/currency = المبلغ المصروف، toAmount = المبلغ المستلم بالعملة الثانية، fx = السعر الفعلي، marketFx = سعر النشرة وقت التصريف
    @ColumnInfo(defaultValue = "0.0") val toAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0") val marketFx: Double = 0.0
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val name: String,
    val direction: String, // "owed", "owe"
    val amount: Double,
    val currency: String,
    val fx: Double,
    val due: String, // YYYY-MM-DD
    val paid: Boolean = false,
    val updatedAt: String
)

@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val currency: String,
    val day: Int,
    val envelopeId: String,
    val enabled: Boolean = true,
    val createdAt: String,
    val updatedAt: String
)

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey val id: String,
    val kind: String, // "receipt", "voice"
    val filePath: String,
    val mime: String,
    val status: String, // "pending", "processing", "ready", "error"
    val resultAmount: Double? = null,
    val resultCurrency: String? = null,
    val resultMerchant: String? = null,
    val resultEnvelope: String? = null,
    val resultDate: String? = null,
    val resultItemsCount: Int = 0,
    @ColumnInfo(defaultValue = "") val resultItemsJson: String = "",
    val error: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shared_envelopes")
data class SharedEnvelopeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val budget: Double,
    val inviteCode: String,
    val ownerId: String = "local",
    val createdAt: String
)

@Entity(tableName = "shared_members")
data class SharedMemberEntity(
    @PrimaryKey val userId: String,
    val sharedEnvelopeId: String,
    val displayName: String,
    val isOwner: Boolean
)

@Entity(tableName = "user_prefs")
data class UserPrefsEntity(
    @PrimaryKey val id: Int = 1,
    val theme: String = "dark",
    val sharedEnabled: Boolean = false,
    val rateAlerts: Boolean = true,
    val alertThreshold: Double = 2.0,
    val name: String = "",
    val account: String = "guest",
    val fxMarket: Double? = null,
    val fxOfficial: Double? = null,
    val fxTimestamp: String? = null,
    val fxFreshness: String? = null,
    val syncStatus: String = "محفوظ على الجهاز",
    val lastSyncAt: String = ""
)

@Dao
interface JeebtyDao {
    @Query("SELECT * FROM envelopes")
    fun observeEnvelopes(): Flow<List<EnvelopeEntity>>

    @Query("SELECT * FROM envelopes")
    suspend fun getEnvelopesOnce(): List<EnvelopeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvelopes(items: List<EnvelopeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvelope(item: EnvelopeEntity)

    @Query("SELECT * FROM transactions ORDER BY date DESC, updatedAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(item: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(items: List<TransactionEntity>)

    @Query("DELETE FROM envelopes WHERE id IN (:ids)")
    suspend fun deleteEnvelopes(ids: List<String>)

    @Query("UPDATE transactions SET deleted = 1, updatedAt = :now WHERE envelopeId IN (:ids) OR fromId IN (:ids)")
    suspend fun softDeleteTxForEnvelopes(ids: List<String>, now: String)

    @Query("SELECT * FROM debts")
    suspend fun getDebtsOnce(): List<DebtEntity>

    @Query("SELECT * FROM rules")
    suspend fun getRulesOnce(): List<RuleEntity>

    @Query("SELECT * FROM debts ORDER BY paid ASC, due ASC")
    fun observeDebts(): Flow<List<DebtEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebt(item: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebts(items: List<DebtEntity>)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteDebt(id: String)

    @Query("DELETE FROM debts WHERE id IN (:ids)")
    suspend fun deleteDebts(ids: List<String>)

    @Query("SELECT * FROM rules ORDER BY day ASC")
    fun observeRules(): Flow<List<RuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(item: RuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(items: List<RuleEntity>)

    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    fun observeJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id LIMIT 1")
    suspend fun getJobById(id: String): JobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(item: JobEntity)

    @Query("DELETE FROM jobs WHERE id = :id")
    suspend fun deleteJob(id: String)

    @Query("SELECT * FROM shared_envelopes LIMIT 1")
    fun observeSharedEnvelope(): Flow<SharedEnvelopeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSharedEnvelope(item: SharedEnvelopeEntity)

    @Query("SELECT * FROM shared_members")
    fun observeSharedMembers(): Flow<List<SharedMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSharedMember(item: SharedMemberEntity)

    @Query("SELECT * FROM user_prefs WHERE id = 1")
    fun observePrefs(): Flow<UserPrefsEntity?>

    @Query("SELECT * FROM user_prefs WHERE id = 1")
    suspend fun getPrefsOnce(): UserPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrefs(prefs: UserPrefsEntity)
}

@Database(
    entities = [
        EnvelopeEntity::class,
        TransactionEntity::class,
        DebtEntity::class,
        RuleEntity::class,
        JobEntity::class,
        SharedEnvelopeEntity::class,
        SharedMemberEntity::class,
        UserPrefsEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class JeebtyDatabase : RoomDatabase() {
    abstract fun jeebtyDao(): JeebtyDao

    companion object {
        @Volatile private var INSTANCE: JeebtyDatabase? = null

        fun getDatabase(context: Context): JeebtyDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    JeebtyDatabase::class.java,
                    "jeebty_database"
                ).addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigrationFrom(1, 2)
                    .build().also { INSTANCE = it }
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE envelopes ADD COLUMN currency TEXT NOT NULL DEFAULT 'USD'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN toAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN marketFx REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE jobs ADD COLUMN resultItemsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        val DEFAULT_ENVELOPES = listOf(
            EnvelopeEntity("rent", "إيجار", "fixed", 0.0, "2026-12-01T00:00:00Z"),
            EnvelopeEntity("food", "أكل", "variable", 0.0, "2026-12-01T00:00:00Z"),
            EnvelopeEntity("transport", "مواصلات", "variable", 0.0, "2026-12-01T00:00:00Z"),
            EnvelopeEntity("outings", "طلعات", "variable", 0.0, "2026-12-01T00:00:00Z"),
            EnvelopeEntity("saving", "توفير", "saving", 0.0, "2026-12-01T00:00:00Z"),
            EnvelopeEntity("emergency", "طوارئ", "emergency", 0.0, "2026-12-01T00:00:00Z")
        )
    }
}
