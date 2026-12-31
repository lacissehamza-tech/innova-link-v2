package com.example

import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.security.ReceiptBackupManager
import com.example.core.security.SecurityHashUtils
import com.example.core.security.StartupDestination
import com.example.core.security.StartupRouterResolver
import com.example.data.local.ConflictResolutionOutcome
import com.example.data.local.ConflictResolver
import com.example.data.local.VaultReceiptEntity
import com.example.data.remote.FirestoreErrorCategory
import com.example.data.remote.FirestoreErrorClassifier
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreArchitectureTests {

    @Test
    fun startupRouterResolver_routesAllStatesDeterministically() {
        assertEquals(
            StartupDestination.STANDALONE_LOCAL_HOME,
            StartupRouterResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = false,
                isGuestPreview = false
            )
        )
        assertEquals(
            StartupDestination.AUTH,
            StartupRouterResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = false,
                isGuestPreview = false
            )
        )
        assertEquals(
            StartupDestination.BIOMETRIC_LOCK,
            StartupRouterResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = false
            )
        )
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouterResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = true
            )
        )
    }

    @Test
    fun conflictResolver_resolvesVersionsTimestampsConflictsAndBackoff() {
        val keepServerClean = ConflictResolver.resolve(
            localVersion = 1L,
            localUpdatedAt = 100L,
            localDirty = false,
            serverVersion = 2L,
            serverUpdatedAt = 200L
        )
        assertEquals(ConflictResolutionOutcome.KEEP_SERVER, keepServerClean.outcome)
        assertEquals(2L, keepServerClean.winningVersion)

        val conflict = ConflictResolver.resolve(
            localVersion = 2L,
            localUpdatedAt = 150L,
            localDirty = true,
            serverVersion = 3L,
            serverUpdatedAt = 250L
        )
        assertEquals(ConflictResolutionOutcome.FLAG_CONFLICT, conflict.outcome)

        val keepLocal = ConflictResolver.resolve(
            localVersion = 4L,
            localUpdatedAt = 300L,
            localDirty = true,
            serverVersion = 2L,
            serverUpdatedAt = 250L
        )
        assertEquals(ConflictResolutionOutcome.KEEP_LOCAL, keepLocal.outcome)
        assertEquals(4L, keepLocal.winningVersion)

        assertEquals(15L, ConflictResolver.nextBackoffSeconds(0))
        assertEquals(30L, ConflictResolver.nextBackoffSeconds(1))
        assertEquals(60L, ConflictResolver.nextBackoffSeconds(2))
        assertEquals(960L, ConflictResolver.nextBackoffSeconds(99))
    }

    @Test
    fun firestoreErrorClassifier_classifiesAndSanitizesWithoutPii() {
        val offline = FirestoreErrorClassifier.classify(
            FirebaseFirestoreException("Failed to get document because the client is offline.", FirebaseFirestoreException.Code.UNAVAILABLE),
            OperationType.GET,
            "users/secret_uid_123"
        )
        assertEquals(FirestoreErrorCategory.OFFLINE, offline.category)
        assertTrue(offline.shouldFallbackToCache)
        assertEquals("users", offline.collectionScope)
        assertTrue(offline.localizedMessage(AppLanguage.AR).isNotBlank())
        assertTrue(offline.localizedMessage(AppLanguage.FR).isNotBlank())
        assertTrue(offline.localizedMessage(AppLanguage.EN).isNotBlank())

        val denied = FirestoreErrorClassifier.classify(
            FirebaseFirestoreException("Missing or insufficient permissions.", FirebaseFirestoreException.Code.PERMISSION_DENIED),
            OperationType.WRITE,
            "innovation_vault/doc_99"
        )
        assertEquals(FirestoreErrorCategory.PERMISSION_DENIED, denied.category)
        assertFalse(denied.shouldFallbackToCache)

        val notFound = FirestoreErrorClassifier.classify(
            FirebaseFirestoreException("Database not found", FirebaseFirestoreException.Code.NOT_FOUND),
            OperationType.GET,
            "posts/abc"
        )
        assertEquals(FirestoreErrorCategory.NOT_FOUND, notFound.category)

        val appCheck = FirestoreErrorClassifier.classify(
            IllegalStateException("App Check attestation failed"),
            OperationType.GET,
            "public_profiles/uid"
        )
        assertEquals(FirestoreErrorCategory.APP_CHECK, appCheck.category)

        val timeout = FirestoreErrorClassifier.classify(
            SocketTimeoutException("Read timed out"),
            OperationType.LIST,
            "posts"
        )
        assertEquals(FirestoreErrorCategory.DEADLINE_EXCEEDED, timeout.category)
        assertTrue(timeout.shouldFallbackToCache)

        val hostDown = FirestoreErrorClassifier.classify(
            UnknownHostException("Unable to resolve host"),
            OperationType.GET,
            "users/abc"
        )
        assertEquals(FirestoreErrorCategory.OFFLINE, hostDown.category)

        val loggedJson = handleFirestoreError(
            IllegalStateException("client is offline"),
            OperationType.GET,
            "users/alice@example.com"
        )
        assertFalse(loggedJson.contains("userId"))
        assertFalse(loggedJson.contains("email"))
        assertFalse(loggedJson.contains("providerInfo"))
        assertFalse(loggedJson.contains("alice@example.com"))
    }

    @Test
    fun remoteUiConfig_validatesColorsUrlsCardsAndFallbackSafely() {
        val raw = """
            {
              "version": 3,
              "primaryBlueHex": "#1565C0",
              "primaryDarkHex": "not-a-color",
              "feedCardOrder": ["stories", "unknown_script", "composer", "feed"],
              "showAiShortcut": false,
              "heroBadgeAr": "<b>موثق</b>",
              "infoLinkUrl": "javascript:alert(1)"
            }
        """.trimIndent()
        val cfg = RemoteUiConfig.parseSafeJson(raw)
        assertEquals(3, cfg.version)
        assertEquals("#1565C0", cfg.primaryBlueHex)
        assertEquals(RemoteUiConfig.DEFAULT_PRIMARY_DARK_HEX, cfg.primaryDarkHex)
        assertEquals("stories", cfg.feedCardOrder.first())
        assertFalse("unknown_script" in cfg.feedCardOrder)
        assertTrue(RemoteUiConfig.CARD_HERO in cfg.feedCardOrder)
        assertFalse(cfg.showAiShortcut)
        assertEquals("موثق", cfg.heroBadgeAr)
        assertNull(cfg.infoLinkUrl)

        assertTrue(RemoteUiConfig.isSafeHttpsUrl("https://innovalink.dz/help"))
        assertFalse(RemoteUiConfig.isSafeHttpsUrl("http://insecure.example.com"))
        assertFalse(RemoteUiConfig.isSafeHttpsUrl("javascript:void(0)"))
        assertFalse(RemoteUiConfig.isSafeHttpsUrl("file:///etc/passwd"))

        val fallback = RemoteUiConfig.parseSafeJson("{broken json")
        assertEquals(RemoteUiConfig.default(), fallback)

        val roundTrip = RemoteUiConfig.parseSafeJson(RemoteUiConfig.toJsonString(cfg))
        assertEquals(cfg.primaryBlueHex, roundTrip.primaryBlueHex)
        assertEquals(cfg.feedCardOrder, roundTrip.feedCardOrder)
    }

    @Test
    fun receiptBackupManager_signsVerifiesAndDetectsTampering() {
        val owner = "uid_innovator_01"
        val digest = SecurityHashUtils.sha256Text("solar-node-spec")
        val receipts = listOf(
            VaultReceiptEntity(
                id = "vault_1",
                ownerId = owner,
                referenceCode = "INN-DZ-2026-AA11BB",
                title = "Smart Solar Telemetry",
                category = "Energy",
                accessLevel = "PRIVATE",
                sha256Digest = digest,
                sharedInstitutions = "",
                timestampMillis = 1767225600000L
            )
        )

        val signedJson = ReceiptBackupManager.buildSignedBackupJson(owner, receipts, 1767225700000L)
        val ok = ReceiptBackupManager.verifyBackupJson(signedJson, expectedOwnerId = owner)
        assertTrue(ok.isValid)
        assertEquals(1, ok.receipts.size)
        assertEquals(digest, ok.receipts.first().sha256Digest)

        val wrongOwner = ReceiptBackupManager.verifyBackupJson(signedJson, expectedOwnerId = "other_uid")
        assertFalse(wrongOwner.isValid)
        assertEquals("OWNER_MISMATCH", wrongOwner.errorCode)

        val tampered = signedJson.replace("INN-DZ-2026-AA11BB", "INN-DZ-2026-XXXXXX")
        val fail = ReceiptBackupManager.verifyBackupJson(tampered, expectedOwnerId = owner)
        assertFalse(fail.isValid)
        assertEquals("SIGNATURE_MISMATCH", fail.errorCode)
    }

    @Test
    fun outboxSyncPolicy_enforcesAllowedCollectionsAndSafeIds() {
        assertTrue(com.example.data.sync.OutboxSyncPolicy.isValidTarget("content_reports", "rep_123-abc"))
        assertTrue(com.example.data.sync.OutboxSyncPolicy.isValidTarget("users", "uid_alice_01"))
        assertTrue(com.example.data.sync.OutboxSyncPolicy.isValidTarget("posts", "post_42"))
        assertFalse(com.example.data.sync.OutboxSyncPolicy.isValidTarget("admins", "uid_alice"))
        assertFalse(com.example.data.sync.OutboxSyncPolicy.isValidTarget("innovation_vault", "v1"))
        assertFalse(com.example.data.sync.OutboxSyncPolicy.isValidTarget("content_reports", "../bad/path"))
        assertFalse(com.example.data.sync.OutboxSyncPolicy.isValidTarget("content_reports", ""))
    }

    @Test
    fun contentReportEnums_safeValueOfHandlesUnknownValues() {
        assertEquals(
            com.example.data.model.ReportTargetType.PROFILE,
            com.example.data.model.ReportTargetType.safeValueOf("profile")
        )
        assertEquals(
            com.example.data.model.ReportTargetType.POST,
            com.example.data.model.ReportTargetType.safeValueOf("UNKNOWN_TYPE")
        )
        assertEquals(
            com.example.data.model.ReportReason.IP_INFRINGEMENT,
            com.example.data.model.ReportReason.safeValueOf("IP_INFRINGEMENT")
        )
        assertEquals(
            com.example.data.model.ReportReason.OTHER,
            com.example.data.model.ReportReason.safeValueOf("something_random")
        )
        assertEquals(
            com.example.data.model.ReportReason.entries.size,
            com.example.data.model.ReportReason.entries.map {
                com.example.ui.components.contentReportCopyFor(AppLanguage.AR).dialogTitle.isNotBlank() &&
                    it.name.isNotBlank()
            }.count { it }
        )
    }

    @Test
    fun roomOutboxAndProfiles_enforceMultiUserIsolation() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.local.InnovaDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            kotlinx.coroutines.runBlocking {
                val outboxDao = db.outboxDao()
                val profileDao = db.userProfileDao()

                profileDao.upsert(
                    com.example.data.local.UserProfileEntity(uid = "uid_a", displayName = "Amira", email = "a@dz.edu")
                )
                profileDao.upsert(
                    com.example.data.local.UserProfileEntity(uid = "uid_b", displayName = "Yacine", email = "b@dz.edu")
                )

                outboxDao.enqueue(
                    com.example.data.local.OutboxEntity(
                        ownerUid = "uid_a",
                        operationType = "CREATE",
                        collectionPath = "content_reports",
                        documentId = "rep_a_1",
                        payloadJson = """{"reporterUid":"uid_a"}"""
                    )
                )
                outboxDao.enqueue(
                    com.example.data.local.OutboxEntity(
                        ownerUid = "uid_b",
                        operationType = "CREATE",
                        collectionPath = "content_reports",
                        documentId = "rep_b_1",
                        payloadJson = """{"reporterUid":"uid_b"}"""
                    )
                )

                val opsA = outboxDao.getPendingOperationsForOwner("uid_a")
                val opsB = outboxDao.getPendingOperationsForOwner("uid_b")
                assertEquals(1, opsA.size)
                assertEquals("rep_a_1", opsA.first().documentId)
                assertEquals(1, opsB.size)
                assertEquals("rep_b_1", opsB.first().documentId)

                // Deleting User A's account data must NOT affect User B
                profileDao.deleteByUid("uid_a")
                outboxDao.deleteByOwner("uid_a")

                assertNull(profileDao.getProfile("uid_a"))
                assertEquals("Yacine", profileDao.getProfile("uid_b")?.displayName)
                assertEquals(0, outboxDao.getPendingOperationsForOwner("uid_a").size)
                assertEquals(1, outboxDao.getPendingOperationsForOwner("uid_b").size)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun designSystemTokens_enforceTouchTargetSpacingAndFiveStates() {
        assertTrue(com.example.ui.theme.InnovaSpacing.touchMin >= androidx.compose.ui.unit.Dp(48f))
        assertTrue(com.example.ui.theme.InnovaSpacing.xs < com.example.ui.theme.InnovaSpacing.sm)
        assertTrue(com.example.ui.theme.InnovaSpacing.sm < com.example.ui.theme.InnovaSpacing.md)
        assertTrue(com.example.ui.theme.InnovaSpacing.md < com.example.ui.theme.InnovaSpacing.lg)
        assertTrue(com.example.ui.theme.InnovaSpacing.lg < com.example.ui.theme.InnovaSpacing.xl)
        assertTrue(com.example.ui.theme.InnovaSpacing.xl < com.example.ui.theme.InnovaSpacing.xxl)

        val states = com.example.ui.theme.ScreenContentStatus.entries.map { it.name }.toSet()
        assertEquals(setOf("LOADING", "EMPTY", "SUCCESS", "ERROR", "OFFLINE"), states)
        assertTrue(com.example.ui.theme.InnovaMotion.FAST_MS < com.example.ui.theme.InnovaMotion.STANDARD_MS)
        assertTrue(com.example.ui.theme.InnovaMotion.STANDARD_MS < com.example.ui.theme.InnovaMotion.EMPHASIZED_MS)
    }

    @Test
    fun phase3ColorIdentity_defaultsAreValidAndHexParserFallsBackSafely() {
        assertTrue(RemoteUiConfig.isValidHexColor(RemoteUiConfig.DEFAULT_PRIMARY_BLUE_HEX))
        assertTrue(RemoteUiConfig.isValidHexColor(RemoteUiConfig.DEFAULT_PRIMARY_DARK_HEX))
        assertTrue(RemoteUiConfig.isValidHexColor(RemoteUiConfig.DEFAULT_SOFT_BLUE_HEX))
        assertTrue(RemoteUiConfig.isValidHexColor(RemoteUiConfig.DEFAULT_ACCENT_BLUE_HEX))
        assertEquals(
            com.example.ui.theme.DeepBluePrimary,
            com.example.ui.theme.parseHexColorOrDefault("invalid", com.example.ui.theme.DeepBluePrimary)
        )
        assertEquals(
            com.example.ui.theme.TurquoiseAccent,
            com.example.ui.theme.parseHexColorOrDefault("#00E5FF", com.example.ui.theme.DeepBluePrimary)
        )
        assertEquals(
            com.example.ui.theme.SpaceBlack,
            com.example.ui.theme.parseHexColorOrDefault("#030610", com.example.ui.theme.DeepBluePrimary)
        )
        assertEquals(
            com.example.ui.theme.LuminousOrange,
            com.example.ui.theme.parseHexColorOrDefault("#FF7A2F", com.example.ui.theme.DeepBluePrimary)
        )
    }

    @Test
    fun homePersonalizer_ordersServicesByRoleAndDetectsSafeVideoUrls() {
        val studentOrder = com.example.ui.screens.home.HomePersonalizer.orderedServicesFor(
            com.example.data.model.ProfileType.STUDENT
        )
        val investorOrder = com.example.ui.screens.home.HomePersonalizer.orderedServicesFor(
            com.example.data.model.ProfileType.INVESTOR
        )
        assertEquals(6, studentOrder.toSet().size)
        assertEquals(6, investorOrder.toSet().size)
        assertEquals(com.example.ui.screens.home.HomeServiceId.GUIDE, studentOrder.first())
        assertEquals(com.example.ui.screens.home.HomeServiceId.PROJECTS, investorOrder.first())

        assertTrue(com.example.ui.screens.home.HomePersonalizer.isVideoMediaUrl("https://cdn.example.com/demo.mp4"))
        assertTrue(com.example.ui.screens.home.HomePersonalizer.isVideoMediaUrl("https://youtu.be/abc123"))
        assertFalse(com.example.ui.screens.home.HomePersonalizer.isVideoMediaUrl("http://insecure.example.com/demo.mp4"))
        assertFalse(com.example.ui.screens.home.HomePersonalizer.isVideoMediaUrl("https://cdn.example.com/photo.jpg"))
        assertFalse(com.example.ui.screens.home.HomePersonalizer.isVideoMediaUrl("javascript:alert(1)"))

        assertEquals(
            "youtube.com",
            com.example.ui.screens.home.HomePersonalizer.hostLabelOf("https://www.youtube.com/watch?v=123")
        )
    }

    @Test
    fun homePersonalizer_filtersForYouMediaSavedAndBlockedUsers() {
        val user = com.example.data.model.UserAccount(
            userId = "u1",
            profileType = "DEVELOPER",
            university = "USTHB",
            interests = listOf("solar", "iot")
        )
        val p1 = com.example.data.model.CommunityPost(
            id = "p1",
            authorId = "a1",
            authorInstitution = "USTHB",
            title = "Smart Solar Node",
            content = "Built an IoT prototype",
            imageUrl = "https://cdn.example.com/demo.mp4",
            trendingScore = 5
        )
        val p2 = com.example.data.model.CommunityPost(
            id = "p2",
            authorId = "blocked_u",
            title = "Blocked",
            content = "Should never appear",
            trendingScore = 99
        )
        val p3 = com.example.data.model.CommunityPost(
            id = "p3",
            authorId = "a2",
            title = "General Notice",
            content = "Campus update",
            trendingScore = 20
        )

        val posts = listOf(p1, p2, p3)
        val forYou = com.example.ui.screens.home.HomePersonalizer.filterAndSortPosts(
            posts, com.example.ui.screens.home.HomeFeedFilter.FOR_YOU, user, emptySet(), setOf("blocked_u"), emptySet()
        )
        assertEquals(listOf("p1"), forYou.map { it.id })

        val mediaOnly = com.example.ui.screens.home.HomePersonalizer.filterAndSortPosts(
            posts, com.example.ui.screens.home.HomeFeedFilter.MEDIA, user, emptySet(), setOf("blocked_u"), emptySet()
        )
        assertEquals(listOf("p1"), mediaOnly.map { it.id })

        val savedOnly = com.example.ui.screens.home.HomePersonalizer.filterAndSortPosts(
            posts, com.example.ui.screens.home.HomeFeedFilter.SAVED, user, setOf("p3"), setOf("blocked_u"), emptySet()
        )
        assertEquals(listOf("p3"), savedOnly.map { it.id })

        assertTrue(com.example.ui.screens.home.homeCopyFor(AppLanguage.AR).hubTitle.isNotBlank())
        assertTrue(com.example.ui.screens.home.homeCopyFor(AppLanguage.FR).hubTitle.isNotBlank())
        assertTrue(com.example.ui.screens.home.homeCopyFor(AppLanguage.EN).hubTitle.isNotBlank())
    }
}
