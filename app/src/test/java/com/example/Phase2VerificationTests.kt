package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.security.QrCodeGenerator
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.data.local.ConflictResolutionOutcome
import com.example.data.local.ConflictResolver
import com.example.data.local.InnovaDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.OutboxEntity
import com.example.data.local.PostEntity
import com.example.data.local.SyncState
import com.example.data.local.UserProfileEntity
import com.example.data.local.VaultReceiptEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class Phase2VerificationTests {

    private lateinit var context: Context
    private lateinit var database: InnovaDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, InnovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun vaultLifecycle_strictFileHashing_v1ToV2Chain_andTamperDetection() = runBlocking {
        val tempFileV1 = File.createTempFile("vault_proto_v1_", ".txt", context.cacheDir)
        val tempFileV2 = File.createTempFile("vault_proto_v2_", ".txt", context.cacheDir)
        val missingFile = File(context.cacheDir, "does_not_exist_999.pdf")

        try {
            tempFileV1.writeText("Solar desalination blueprint v1", Charsets.UTF_8)
            tempFileV2.writeText("Solar desalination blueprint v2 with ceramic membrane", Charsets.UTF_8)

            // 1. Strict SHA-256 on real file bytes succeeds
            val hashV1List = SecurityHashUtils.computeAttachmentHashesStrict(
                context = context,
                uris = listOf(Uri.fromFile(tempFileV1))
            )
            assertTrue(hashV1List.isSuccess)
            val fileHashV1 = hashV1List.getOrThrow().single()
            assertTrue(SecurityHashUtils.isValidSha256Hex(fileHashV1))

            // 2. Unreadable / missing file MUST fail (never fall back to URI string hash!)
            val missingResult = SecurityHashUtils.computeAttachmentHashesStrict(
                context = context,
                uris = listOf(Uri.fromFile(missingFile))
            )
            assertTrue(missingResult.isFailure)

            // 3. Register v1 root hash
            val rootHash = SecurityHashUtils.computePriorArtContentHash(
                ownerUid = "alice_test_01",
                referenceCode = "INN-DZ-2026-VER001",
                title = "Solar Desalination Unit",
                description = "Autonomous solar-powered coastal desalination prototype.",
                category = "WaterTech",
                attachmentHashes = listOf(fileHashV1),
                attachmentNames = listOf(tempFileV1.name)
            )
            assertTrue(SecurityHashUtils.isValidSha256Hex(rootHash))

            // Forged owner or reference code MUST produce different digest
            val forgedOwnerHash = SecurityHashUtils.computePriorArtContentHash(
                ownerUid = "bob_test_02",
                referenceCode = "INN-DZ-2026-VER001",
                title = "Solar Desalination Unit",
                description = "Autonomous solar-powered coastal desalination prototype.",
                category = "WaterTech",
                attachmentHashes = listOf(fileHashV1),
                attachmentNames = listOf(tempFileV1.name)
            )
            assertNotEquals(rootHash, forgedOwnerHash)

            // 4. Modify file -> new SHA-256 -> chained v2 hash
            val fileHashV2 = SecurityHashUtils.sha256Uri(context, Uri.fromFile(tempFileV2))
            assertNotNull(fileHashV2)
            assertNotEquals(fileHashV1, fileHashV2)

            val v2Hash = SecurityHashUtils.computeChainedVersionHash(
                vaultId = "vault_ver_1",
                versionNumber = 2,
                prevHashSha256 = rootHash,
                title = "Solar Desalination Unit v2",
                description = "Upgraded ceramic filtration membrane and MPPT controller.",
                attachmentHashes = listOf(fileHashV2!!),
                attachmentNames = listOf(tempFileV2.name)
            )
            val v2TamperedChain = SecurityHashUtils.computeChainedVersionHash(
                vaultId = "vault_ver_1",
                versionNumber = 2,
                prevHashSha256 = forgedOwnerHash,
                title = "Solar Desalination Unit v2",
                description = "Upgraded ceramic filtration membrane and MPPT controller.",
                attachmentHashes = listOf(fileHashV2),
                attachmentNames = listOf(tempFileV2.name)
            )
            assertNotEquals(rootHash, v2Hash)
            assertNotEquals(v2Hash, v2TamperedChain)

            // 5. Certificate QR verification deterministic & rejects forged format
            val qrA = QrCodeGenerator.encode("INNOVA|INN-DZ-2026-VER001|$v2Hash")
            val qrB = QrCodeGenerator.encode("INNOVA|INN-DZ-2026-VER001|$v2Hash")
            assertEquals(qrA, qrB)
            assertFalse(SecurityHashUtils.isValidSha256Hex("not_a_real_hash"))
            assertFalse(SecurityHashUtils.isValidSha256Hex("z".repeat(64)))
        } finally {
            tempFileV1.delete()
            tempFileV2.delete()
        }
    }

    @Test
    fun vaultStorageMetadata_formatsPrivateInstitutionalPublicAndFiltersInjection() {
        val privateMeta = FirebaseStorageHelper.formatVaultAccessMetadata(
            ownerUid = "alice_01",
            authorizedViewerUids = emptyList(),
            isPublicReadable = false
        )
        assertEquals("false", privateMeta["publicReadable"])
        assertEquals("|alice_01|", privateMeta["viewerUids"])

        val sharedMeta = FirebaseStorageHelper.formatVaultAccessMetadata(
            ownerUid = "alice_01",
            authorizedViewerUids = listOf("reviewer_09", "co_inv_02", "../bad_id", "reviewer_09"),
            isPublicReadable = false
        )
        assertEquals("false", sharedMeta["publicReadable"])
        assertEquals("|alice_01|co_inv_02|reviewer_09|", sharedMeta["viewerUids"])

        val publicMeta = FirebaseStorageHelper.formatVaultAccessMetadata(
            ownerUid = "alice_01",
            authorizedViewerUids = emptyList(),
            isPublicReadable = true
        )
        assertEquals("true", publicMeta["publicReadable"])
        assertEquals("|alice_01|", publicMeta["viewerUids"])
    }

    @Test
    fun twoAccountRoomIsolation_andDeletionCleanupPreserveOtherUser() = runBlocking {
        val aliceUid = "alice_isolated_01"
        val bobUid = "bob_isolated_02"

        database.userProfileDao().upsert(
            UserProfileEntity(uid = aliceUid, displayName = "Alice", email = "alice@example.edu", university = "Khenchela", profileType = "RESEARCHER", bio = "", verificationStatus = "UNVERIFIED", updatedAt = 100L)
        )
        database.userProfileDao().upsert(
            UserProfileEntity(uid = bobUid, displayName = "Bob", email = "bob@example.edu", university = "Algiers", profileType = "STUDENT", bio = "", verificationStatus = "UNVERIFIED", updatedAt = 100L)
        )

        database.vaultReceiptDao().upsert(
            VaultReceiptEntity(id = "r_alice", ownerId = aliceUid, referenceCode = "REF-A", title = "Alice Idea", category = "AI", sha256Digest = "a".repeat(64), accessLevel = "PRIVATE", sharedInstitutions = "", timestampMillis = 1000L)
        )
        database.vaultReceiptDao().upsert(
            VaultReceiptEntity(id = "r_bob", ownerId = bobUid, referenceCode = "REF-B", title = "Bob Idea", category = "IoT", sha256Digest = "b".repeat(64), accessLevel = "PRIVATE", sharedInstitutions = "", timestampMillis = 1000L)
        )

        database.notificationDao().insert(
            NotificationEntity(userId = aliceUid, remoteId = "n_a", title = "Alice Notif", body = "Only Alice", type = "FOLLOW", readFlag = false, timestampMillis = 1000L)
        )
        database.notificationDao().insert(
            NotificationEntity(userId = bobUid, remoteId = "n_b", title = "Bob Notif", body = "Only Bob", type = "FOLLOW", readFlag = false, timestampMillis = 1000L)
        )

        database.outboxDao().enqueue(
            OutboxEntity(ownerUid = aliceUid, operationType = "UPDATE", collectionPath = "users", documentId = aliceUid, payloadJson = "{}", syncState = SyncState.PENDING)
        )
        database.outboxDao().enqueue(
            OutboxEntity(ownerUid = bobUid, operationType = "UPDATE", collectionPath = "users", documentId = bobUid, payloadJson = "{}", syncState = SyncState.PENDING)
        )

        database.postDao().upsert(
            PostEntity(id = "p_1", authorId = aliceUid, authorName = "Alice", authorRole = "RESEARCHER", authorInstitution = "Khenchela", title = "Post", content = "Body", category = "AI", hashtagsJoined = "", likesCount = 0, commentsCount = 0, trendingScore = 1, updatedAt = 1000L)
        )

        // Verify strict cross-account isolation
        assertEquals(listOf("r_alice"), database.vaultReceiptDao().getReceiptsSnapshot(aliceUid).map { it.id })
        assertEquals(listOf("r_bob"), database.vaultReceiptDao().getReceiptsSnapshot(bobUid).map { it.id })
        assertEquals(1, database.notificationDao().observeNotifications(aliceUid).first().size)
        assertEquals("Only Alice", database.notificationDao().observeNotifications(aliceUid).first().single().body)
        assertEquals(1, database.outboxDao().getPendingOperationsForOwner(bobUid).size)
        assertEquals(bobUid, database.outboxDao().getPendingOperationsForOwner(bobUid).single().ownerUid)

        // Simulate Alice account deletion cleanup (exact same DAOs called by deleteAccount)
        database.vaultReceiptDao().deleteByOwner(aliceUid)
        database.notificationDao().deleteByUser(aliceUid)
        database.userProfileDao().deleteByUid(aliceUid)
        database.outboxDao().deleteByOwner(aliceUid)
        database.postDao().clearAll()

        // Alice's data is completely wiped; Bob's data remains untouched
        assertNull(database.userProfileDao().getProfile(aliceUid))
        assertTrue(database.vaultReceiptDao().getReceiptsSnapshot(aliceUid).isEmpty())
        assertTrue(database.notificationDao().observeNotifications(aliceUid).first().isEmpty())
        assertTrue(database.outboxDao().getPendingOperationsForOwner(aliceUid).isEmpty())

        assertNotNull(database.userProfileDao().getProfile(bobUid))
        assertEquals(1, database.vaultReceiptDao().getReceiptsSnapshot(bobUid).size)
        assertEquals(1, database.notificationDao().observeNotifications(bobUid).first().size)
        assertEquals(1, database.outboxDao().getPendingOperationsForOwner(bobUid).size)
    }

    @Test
    fun conflictResolver_flagsDivergentServerUpdates_andRespectsKeepServer() {
        val conflict = ConflictResolver.resolve(
            localVersion = 1L,
            localUpdatedAt = 1000L,
            localDirty = true,
            serverVersion = 2L,
            serverUpdatedAt = 2000L
        )
        assertEquals(ConflictResolutionOutcome.FLAG_CONFLICT, conflict.outcome)

        val keepServer = ConflictResolver.resolve(
            localVersion = 1L,
            localUpdatedAt = 2000L,
            localDirty = true,
            serverVersion = 2L,
            serverUpdatedAt = 1500L
        )
        assertEquals(ConflictResolutionOutcome.KEEP_SERVER, keepServer.outcome)

        val keepLocal = ConflictResolver.resolve(
            localVersion = 2L,
            localUpdatedAt = 2000L,
            localDirty = true,
            serverVersion = 2L,
            serverUpdatedAt = 1500L
        )
        assertEquals(ConflictResolutionOutcome.KEEP_LOCAL, keepLocal.outcome)
    }
}
