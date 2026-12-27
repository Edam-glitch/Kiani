package com.example.data.local

import android.content.Context
import androidx.room.*
import com.example.data.sync.KeystoreSyncVault
import com.example.data.sync.SyncVault

@Entity(tableName = "kiani_records", primaryKeys = ["accountId", "category", "recordId"])
data class KianiRecord(
    val accountId: String,
    val category: String,
    val recordId: String,
    val payload: String,
    val revision: Long
)

@Dao
interface KianiRecordDao {
    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM kiani_records AS active
            JOIN kiani_records AS student ON student.accountId = active.payload
            WHERE active.accountId = 'installation' AND active.category = 'identity'
              AND active.recordId = 'active' AND active.payload = :profileId
              AND student.category = 'profile' AND student.recordId = 'student'
        )
    """)
    suspend fun isActiveStudent(profileId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: KianiRecord)

    @Query("SELECT * FROM kiani_records WHERE accountId = :accountId AND category = :category AND recordId = :recordId")
    suspend fun get(accountId: String, category: String, recordId: String): KianiRecord?

    @Query("SELECT * FROM kiani_records WHERE accountId = :accountId AND category = :category AND recordId = :recordId")
    fun observe(accountId: String, category: String, recordId: String): kotlinx.coroutines.flow.Flow<KianiRecord?>

    @Query("UPDATE kiani_records SET payload = :payload, revision = revision + 1 WHERE accountId = :accountId AND category = :category AND recordId = :recordId AND revision = :expectedRevision")
    suspend fun update(accountId: String, category: String, recordId: String, payload: String, expectedRevision: Long): Int

    @Query("DELETE FROM kiani_records WHERE accountId = :accountId AND category = :category AND recordId = :recordId")
    suspend fun delete(accountId: String, category: String, recordId: String): Int

    @Query("SELECT accountId FROM kiani_records WHERE category = 'profile' AND recordId = 'student' ORDER BY accountId")
    suspend fun profileAccounts(): List<String>

    @Query("SELECT * FROM kiani_records WHERE accountId = :accountId AND category = 'pending_practice' ORDER BY rowid")
    suspend fun pendingPractices(accountId: String): List<KianiRecord>

    @Query("SELECT COUNT(*) FROM kiani_records WHERE accountId = :accountId AND category = 'verified_practice'")
    suspend fun verifiedCount(accountId: String): Long

    @Query("SELECT * FROM kiani_records WHERE accountId = :accountId ORDER BY category, recordId")
    suspend fun snapshot(accountId: String): List<KianiRecord>

    @Query("SELECT * FROM kiani_records WHERE category = :category ORDER BY accountId, recordId")
    suspend fun recordsOfCategory(category: String): List<KianiRecord>
}

@Database(entities = [KianiRecord::class], version = 1, exportSchema = false)
abstract class KianiDatabase : RoomDatabase() {
    abstract fun records(): KianiRecordDao

    internal var educationalVault: SyncVault? = null
        private set

    internal fun protectEducationWith(vault: SyncVault): KianiDatabase = apply {
        check(educationalVault == null)
        educationalVault = vault
    }

    companion object {
        @Volatile private var instance: KianiDatabase? = null

        fun open(context: Context): KianiDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, KianiDatabase::class.java, "kiani-independent.db"
            ).build().protectEducationWith(KeystoreSyncVault("kiani_educational_v1")).also { instance = it }
        }
    }
}
