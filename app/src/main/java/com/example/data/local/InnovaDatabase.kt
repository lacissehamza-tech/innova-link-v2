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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    val readFlag: Boolean = false,
    val remoteId: String = "",
    val targetRoute: String = "home",
    val targetId: String = ""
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
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 60")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM notifications WHERE userId = :userId AND remoteId = :remoteId)")
    suspend fun existsByRemoteId(userId: String, remoteId: String): Boolean

    @Query("UPDATE notifications SET readFlag = 1 WHERE userId = :userId AND remoteId = :remoteId")
    suspend fun markReadByRemoteId(userId: String, remoteId: String)

    @Query("UPDATE notifications SET readFlag = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

@Database(
    entities = [VaultReceiptEntity::class, NotificationEntity::class],
    version = 2,
    exportSchema = false
)
abstract class InnovaDatabase : RoomDatabase() {
    abstract fun vaultReceiptDao(): VaultReceiptDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: InnovaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notifications ADD COLUMN targetRoute TEXT NOT NULL DEFAULT 'home'")
                db.execSQL("ALTER TABLE notifications ADD COLUMN targetId TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): InnovaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InnovaDatabase::class.java,
                    "innova_link_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
