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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "vault_receipts")
data class VaultReceiptEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val referenceCode: String,
    val title: String,
    val category: String,
    val accessLevel: String,
    val sha256Digest: String,
    val sharedInstitutions: String,
    val timestampMillis: Long
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val title: String,
    val body: String,
    val type: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val readFlag: Boolean = false
)

@Dao
interface VaultReceiptDao {
    @Query("SELECT * FROM vault_receipts WHERE ownerId = :ownerId ORDER BY timestampMillis DESC")
    fun observeReceipts(ownerId: String): Flow<List<VaultReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(receipts: List<VaultReceiptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(receipt: VaultReceiptEntity)

    @Query("UPDATE vault_receipts SET accessLevel = :accessLevel, sharedInstitutions = :sharedInstitutions WHERE id = :id")
    suspend fun updateReceiptAccess(id: String, accessLevel: String, sharedInstitutions: String)

    @Query("DELETE FROM vault_receipts WHERE ownerId = :ownerId")
    suspend fun deleteByOwner(ownerId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 30")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("UPDATE notifications SET readFlag = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

@Database(
    entities = [VaultReceiptEntity::class, NotificationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class InnovaDatabase : RoomDatabase() {
    abstract fun vaultReceiptDao(): VaultReceiptDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: InnovaDatabase? = null

        fun getInstance(context: Context): InnovaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InnovaDatabase::class.java,
                    "innova_link_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
