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

object SyncState {
    const val SYNCED = "SYNCED"
    const val PENDING = "PENDING"
    const val FAILED = "FAILED"
    const val CONFLICT = "CONFLICT"
}

enum class ConflictResolutionOutcome {
    KEEP_SERVER,
    KEEP_LOCAL,
    FLAG_CONFLICT
}

data class ConflictResolutionDecision(
    val outcome: ConflictResolutionOutcome,
    val winningVersion: Long,
    val winningUpdatedAt: Long
)

/**
 * Pure, deterministic conflict resolver used across Room caches and Outbox sync.
 */
object ConflictResolver {
    fun resolve(
        localVersion: Long,
        localUpdatedAt: Long,
        localDirty: Boolean,
        serverVersion: Long,
        serverUpdatedAt: Long
    ): ConflictResolutionDecision {
        if (!localDirty) {
            return ConflictResolutionDecision(
                outcome = ConflictResolutionOutcome.KEEP_SERVER,
                winningVersion = maxOf(serverVersion, localVersion),
                winningUpdatedAt = maxOf(serverUpdatedAt, localUpdatedAt)
            )
        }
        return when {
            serverVersion > localVersion && serverUpdatedAt > localUpdatedAt -> {
                // Both sides diverged after local edits -> preserve safely as conflict.
                ConflictResolutionDecision(
                    outcome = ConflictResolutionOutcome.FLAG_CONFLICT,
                    winningVersion = serverVersion,
                    winningUpdatedAt = serverUpdatedAt
                )
            }
            serverVersion > localVersion -> ConflictResolutionDecision(
                outcome = ConflictResolutionOutcome.KEEP_SERVER,
                winningVersion = serverVersion,
                winningUpdatedAt = maxOf(serverUpdatedAt, localUpdatedAt)
            )
            localVersion > serverVersion -> ConflictResolutionDecision(
                outcome = ConflictResolutionOutcome.KEEP_LOCAL,
                winningVersion = localVersion,
                winningUpdatedAt = maxOf(localUpdatedAt, serverUpdatedAt)
            )
            serverUpdatedAt > localUpdatedAt -> ConflictResolutionDecision(
                outcome = ConflictResolutionOutcome.KEEP_SERVER,
                winningVersion = serverVersion,
                winningUpdatedAt = serverUpdatedAt
            )
            else -> ConflictResolutionDecision(
                outcome = ConflictResolutionOutcome.KEEP_LOCAL,
                winningVersion = localVersion,
                winningUpdatedAt = localUpdatedAt
            )
        }
    }

    fun nextBackoffSeconds(retryCount: Int): Long {
        val clamped = retryCount.coerceIn(0, 6)
        return (15L * (1L shl clamped)).coerceAtMost(960L)
    }
}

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

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val username: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val profileType: String = "STUDENT",
    val university: String = "",
    val specialization: String = "",
    val bio: String = "",
    val verificationStatus: String = "UNVERIFIED",
    val syncState: String = SyncState.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val serverVersion: Long = 0L
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorRole: String = "STUDENT",
    val authorInstitution: String = "",
    val title: String,
    val content: String,
    val category: String = "",
    val hashtagsJoined: String = "",
    val imageUrl: String = "",
    val imageLabel: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val trendingScore: Long = 0L,
    val syncState: String = SyncState.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val serverVersion: Long = 0L
)

@Entity(tableName = "outbox_operations")
data class OutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerUid: String,
    val operationType: String, // SET, UPDATE, DELETE
    val collectionPath: String,
    val documentId: String,
    val payloadJson: String,
    val syncState: String = SyncState.PENDING,
    val retryCount: Int = 0,
    val lastError: String = "",
    val clientVersion: Long = 1L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface VaultReceiptDao {
    @Query("SELECT * FROM vault_receipts WHERE ownerId = :ownerId ORDER BY timestampMillis DESC")
    fun observeReceipts(ownerId: String): Flow<List<VaultReceiptEntity>>

    @Query("SELECT * FROM vault_receipts WHERE ownerId = :ownerId ORDER BY timestampMillis DESC")
    suspend fun getReceiptsSnapshot(ownerId: String): List<VaultReceiptEntity>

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

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    suspend fun getProfile(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE uid = :uid")
    suspend fun deleteByUid(uid: String)
}

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY updatedAt DESC LIMIT :limit")
    fun observePosts(limit: Int): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPost(postId: String): PostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(posts: List<PostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(post: PostEntity)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deleteById(postId: String)

    @Query("DELETE FROM posts")
    suspend fun clearAll()
}

@Dao
interface OutboxDao {
    @Query("SELECT * FROM outbox_operations WHERE syncState IN ('PENDING', 'FAILED') ORDER BY createdAt ASC LIMIT :limit")
    suspend fun getPendingOperations(limit: Int = 25): List<OutboxEntity>

    @Query("SELECT * FROM outbox_operations WHERE ownerUid = :ownerUid AND syncState IN ('PENDING', 'FAILED') ORDER BY createdAt ASC LIMIT :limit")
    suspend fun getPendingOperationsForOwner(ownerUid: String, limit: Int = 25): List<OutboxEntity>

    @Query("SELECT COUNT(*) FROM outbox_operations WHERE ownerUid = :ownerUid AND syncState IN ('PENDING', 'FAILED', 'CONFLICT')")
    fun observePendingCount(ownerUid: String): Flow<Int>

    @Query("SELECT * FROM outbox_operations WHERE ownerUid = :ownerUid AND collectionPath = :collectionPath AND documentId = :documentId AND syncState IN ('PENDING', 'FAILED') LIMIT 1")
    suspend fun findPendingByTarget(
        ownerUid: String,
        collectionPath: String,
        documentId: String
    ): OutboxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(operation: OutboxEntity): Long

    @Query("UPDATE outbox_operations SET syncState = :state, retryCount = :retryCount, lastError = :lastError, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: Long,
        state: String,
        retryCount: Int,
        lastError: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM outbox_operations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM outbox_operations WHERE ownerUid = :ownerUid")
    suspend fun deleteByOwner(ownerUid: String)
}

@Database(
    entities = [
        VaultReceiptEntity::class,
        NotificationEntity::class,
        UserProfileEntity::class,
        PostEntity::class,
        OutboxEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class InnovaDatabase : RoomDatabase() {
    abstract fun vaultReceiptDao(): VaultReceiptDao
    abstract fun notificationDao(): NotificationDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun postDao(): PostDao
    abstract fun outboxDao(): OutboxDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profiles (
                        uid TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        email TEXT NOT NULL,
                        photoUrl TEXT NOT NULL,
                        coverUrl TEXT NOT NULL,
                        profileType TEXT NOT NULL,
                        university TEXT NOT NULL,
                        specialization TEXT NOT NULL,
                        bio TEXT NOT NULL,
                        verificationStatus TEXT NOT NULL,
                        syncState TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        serverVersion INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS posts (
                        id TEXT NOT NULL PRIMARY KEY,
                        authorId TEXT NOT NULL,
                        authorName TEXT NOT NULL,
                        authorRole TEXT NOT NULL,
                        authorInstitution TEXT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        category TEXT NOT NULL,
                        hashtagsJoined TEXT NOT NULL,
                        imageUrl TEXT NOT NULL,
                        imageLabel TEXT NOT NULL,
                        likesCount INTEGER NOT NULL,
                        commentsCount INTEGER NOT NULL,
                        trendingScore INTEGER NOT NULL,
                        syncState TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        serverVersion INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS outbox_operations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUid TEXT NOT NULL,
                        operationType TEXT NOT NULL,
                        collectionPath TEXT NOT NULL,
                        documentId TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        syncState TEXT NOT NULL,
                        retryCount INTEGER NOT NULL,
                        lastError TEXT NOT NULL,
                        clientVersion INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): InnovaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InnovaDatabase::class.java,
                    "innova_link_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
