package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.FrenchStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.core.i18n.localizedLabel
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.i18n.stringsFor
import com.example.core.search.SearchNormalizer
import com.example.core.security.HashUtils
import com.example.core.security.QrCodeGenerator
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.MediaUploadKind
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.AttachmentType
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.CollabStatus
import com.example.data.model.InstitutionType
import com.example.data.model.NotificationDeepLink
import com.example.data.model.ProfileType
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.ThemeMode
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.example.data.remote.EmailAuthValidator
import com.example.ui.components.HubMenuDestination
import com.example.ui.components.HubMenuPalette
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Date

class InnovaUnitTests {

    @Test
    fun sha256Digest_isDeterministicAnd64HexChars() {
        val input = "uid|INN-DZ-2026-AB12CD|Solar Telemetry|Khenchela"
        val hash1 = HashUtils.computeSha256(input)
        val hash2 = HashUtils.computeSha256(input)
        val hashOther = HashUtils.computeSha256("$input!")

        assertEquals(64, hash1.length)
        assertTrue(hash1.matches(Regex("^[0-9a-f]{64}$")))
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashOther)
    }

    @Test
    fun generateVaultReferenceCode_matchesExpectedFormat() {
        val code1 = HashUtils.generateVaultReferenceCode()
        val code2 = HashUtils.generateVaultReferenceCode()

        assertTrue("Invalid code format: $code1", code1.matches(Regex("^INN-DZ-\\d{4}-[A-F0-9]{6}$")))
        assertNotEquals(code1, code2)
    }

    @Test
    fun buildReceiptText_containsCoreMetadataAndLegalDisclaimerInAllLanguages() {
        val project = VaultProject(
            id = "vault_test_1",
            ownerId = "uid_123",
            ownerName = "Amira Benali",
            referenceCode = "INN-DZ-2026-CAFE01",
            title = "Aures Smart Irrigation",
            description = "LoRaWAN telemetry for cedar & olive groves.",
            category = "AgriTech",
            accessLevel = AccessLevel.INSTITUTIONAL.name,
            sharedInstitutionNames = listOf("Abbas Laghrour University, Khenchela"),
            attachmentNames = listOf("architecture.pdf"),
            sha256Digest = "8f434346648f6b96df89dda901c5176b10a6d83961dd3c1ac88b59b2dc327aa4",
            disclaimerAccepted = true,
            createdAt = Timestamp(Date(1767225600000L))
        )

        AppLanguage.entries.forEach { lang ->
            val strings = stringsFor(lang)
            val receipt = HashUtils.buildReceiptText(project, strings)
            assertTrue(receipt.contains(project.referenceCode))
            assertTrue(receipt.contains(project.sha256Digest))
            assertTrue(receipt.contains(project.title))
            assertTrue(receipt.contains(strings.vaultLegalNoticeTitle))
            assertTrue(receipt.contains(strings.vaultLegalNoticeBody))
        }
    }

    @Test
    fun multilingualStrings_areCompleteAndNonBlankAcrossArFrEn() {
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.FR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertEquals(AppLanguage.AR, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.FR, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("EN"))

        listOf(ArabicStrings, FrenchStrings, EnglishStrings).forEach { s ->
            val fields = listOf(
                s.brandName, s.brandTagline, s.navHome, s.navExplore, s.navPublish,
                s.navMessages, s.navProfile, s.authWelcomeTitle, s.authGoogleSignIn,
                s.authGoogleRegister, s.authRecoveryButton, s.homeHeroTitle,
                s.exploreTitle, s.publishTitle, s.vaultCertificateTitle,
                s.vaultLegalNoticeBody, s.messagesTitle, s.profileTitle, s.aiTitle,
                s.notificationsTitle, s.notificationsEmpty, s.attachImageLabel,
                s.attachDocLabel, s.voicePlayLocal, s.voiceStopPlay, s.voiceLocalOnlyHint,
                s.vaultSaveAccessButton, s.noBrowserError, s.backText, s.offlineReceiptsHint,
                s.uploadingMediaText, s.openAttachmentText, s.voiceStreamingText,
                s.attachVerificationDocButton, s.adminVerificationTitle, s.adminVerificationEmpty,
                s.adminApproveButton, s.adminRejectButton, s.adminReviewNotesHint,
                s.verificationRejectedLabel, s.vaultCopyReceiptButton, s.vaultCopiedToast,
                s.vaultAntiLeakBadge, s.vaultAttachAudio,
                s.hubButtonLabel, s.hubOverlayTitle, s.hubSwipeHint, s.hubOpenDestination,
                s.hubVaultTitle, s.hubVaultSubtitle, s.hubUniversitiesTitle, s.hubUniversitiesSubtitle,
                s.hubIncubatorsTitle, s.hubIncubatorsSubtitle, s.hubMakersTitle, s.hubMakersSubtitle,
                s.hubInvestorsTitle, s.hubInvestorsSubtitle, s.hubVerificationTitle, s.hubVerificationSubtitle,
                s.vaultRecordVoice, s.vaultFileHashLabel, s.vaultPlayAudioAttachment, s.vaultStopAudioAttachment,
                s.vaultReviewersTitle, s.vaultAddReviewerButton, s.vaultRemoveReviewer,
                s.callAudioButton, s.callVideoButton, s.callJoinRoomButton, s.callEndButton,
                s.subscriptionViewPlansButton, s.subscriptionFreeTitle, s.subscriptionProTitle, s.subscriptionInstTitle,
                s.subscriptionRequestUpgradeButton, s.adminSubscriptionQueueTitle,
                s.authGuestPreviewButton, s.guestPreviewBanner, s.guestExitPreviewButton, s.guestCloudRequiresSignIn,
                s.authBiometricUnlockButton, s.protectInnovationButton, s.protectInnovationSubtitle,
                s.hubFeedTitle, s.hubFeedSubtitle, s.hubMessagesTitle, s.hubMessagesSubtitle, s.hubAiTitle, s.hubAiSubtitle,
                s.postEditAction, s.postDeleteAction, s.postEditSheetTitle, s.postDeleteConfirmTitle, s.postDeleteConfirmBody,
                s.notificationsMarkAllRead, s.notificationsFcmActiveBadge,
                s.settingsPoliciesTitle, s.settingsPoliciesSubtitle, s.settingsPoliciesPrivacyBody, s.settingsPoliciesTermsBody,
                s.settingsPermissionsTitle, s.permissionCameraLabel, s.permissionMicLabel, s.permissionNotifLabel,
                s.permissionGrantedStatus, s.permissionNeedsActionStatus, s.permissionOpenAppSettings,
                s.profileDeleteAccount, s.profileDeleteConfirmTitle, s.profileDeleteConfirmBody, s.profileDeleteConfirmAction,
                s.profileReauthRequired, s.exploreMessagesDisabled, s.vaultShowAllButton, s.vaultShowLessButton
            )
            fields.forEach { value ->
                assertTrue("Expected non-blank localized string", value.isNotBlank())
            }
        }
    }

    @Test
    fun modelEnums_safeValueOfHandlesInvalidOrNullValues() {
        assertEquals(ProfileType.STUDENT, ProfileType.safeValueOf(null))
        assertEquals(ProfileType.RESEARCHER, ProfileType.safeValueOf("researcher"))
        assertEquals(AccessLevel.PRIVATE, AccessLevel.safeValueOf("unknown"))
        assertEquals(AccessLevel.INSTITUTIONAL, AccessLevel.safeValueOf("INSTITUTIONAL"))
        assertEquals(InstitutionType.UNIVERSITY, InstitutionType.safeValueOf("bad"))
        assertEquals(CollabStatus.OPEN, CollabStatus.safeValueOf(""))
        assertEquals(AttachmentType.TEXT, AttachmentType.safeValueOf("invalid"))
        assertEquals(AttachmentType.VOICE, AttachmentType.safeValueOf("voice"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.safeValueOf(null))
        assertEquals(ThemeMode.DARK, ThemeMode.safeValueOf("dark"))
        assertEquals(SubscriptionTier.FREE, SubscriptionTier.safeValueOf(null))
        assertEquals(SubscriptionTier.PRO, SubscriptionTier.safeValueOf("pro"))
        assertEquals(SubscriptionTier.INSTITUTIONAL, SubscriptionTier.safeValueOf("INSTITUTIONAL"))
        assertEquals(CallType.AUDIO, CallType.safeValueOf("invalid"))
        assertEquals(CallType.VIDEO, CallType.safeValueOf("video"))
        assertEquals(CallStatus.RINGING, CallStatus.safeValueOf(null))
        assertEquals(CallStatus.ACTIVE, CallStatus.safeValueOf("active"))
        assertEquals(CallStatus.ENDED, CallStatus.safeValueOf("ENDED"))
    }

    @Test
    fun storageHelper_sanitizeFileNameAndResolveSafeMimeType() {
        val sanitized = FirebaseStorageHelper.sanitizeFileName("../my file (final)!.pdf", "fallback.pdf")
        assertEquals(".._my_file__final__.pdf", sanitized)
        assertEquals("fallback.pdf", FirebaseStorageHelper.sanitizeFileName("   ", "fallback.pdf"))
        assertTrue(FirebaseStorageHelper.sanitizeFileName("a".repeat(120) + ".png", "f.png").length <= 80)

        assertEquals("image/jpeg", FirebaseStorageHelper.resolveSafeMimeType("image/jpeg", "photo.jpg", MediaUploadKind.IMAGE))
        assertEquals("image/png", FirebaseStorageHelper.resolveSafeMimeType(null, "diagram.PNG", MediaUploadKind.IMAGE_OR_PDF))
        assertEquals("application/pdf", FirebaseStorageHelper.resolveSafeMimeType(null, "patent_draft.pdf", MediaUploadKind.PDF))
        assertEquals("application/pdf", FirebaseStorageHelper.resolveSafeMimeType("application/pdf", "paper.pdf", MediaUploadKind.IMAGE_OR_PDF))
        assertEquals("audio/mp4", FirebaseStorageHelper.resolveSafeMimeType(null, "voice_note.m4a", MediaUploadKind.AUDIO))

        // Disallowed or dangerous types must resolve to null
        assertNull(FirebaseStorageHelper.resolveSafeMimeType("application/vnd.android.package-archive", "app.apk", MediaUploadKind.IMAGE_OR_PDF))
        assertNull(FirebaseStorageHelper.resolveSafeMimeType("application/x-msdownload", "payload.exe", MediaUploadKind.PDF))
        assertNull(FirebaseStorageHelper.resolveSafeMimeType("application/pdf", "doc.pdf", MediaUploadKind.IMAGE))
        assertNull(FirebaseStorageHelper.resolveSafeMimeType("image/png", "pic.png", MediaUploadKind.AUDIO))
    }

    @Test
    fun verificationRequestAndDeepLink_haveSafeDefaults() {
        val request = VerificationRequest(
            id = "uid_1",
            userId = "uid_1",
            displayName = "Karim Ziani",
            docLabel = "student_card.pdf",
            docUrl = "https://firebasestorage.googleapis.com/v0/b/bucket/o/doc.pdf"
        )
        assertEquals("PENDING", request.status)
        assertEquals(ProfileType.STUDENT.name, request.profileType)
        assertEquals("", request.reviewedBy)
        assertEquals("", request.reviewNotes)

        val deepLink = NotificationDeepLink(targetRoute = "messages", conversationId = "conv_42")
        assertEquals("messages", deepLink.targetRoute)
        assertEquals("conv_42", deepLink.conversationId)
        assertTrue(deepLink.eventTimeMillis > 0L)
    }

    @Test
    fun securityHashUtils_proofOfPriorArtBindsOwnerTextAndStreamsTo64HexChars() {
        val textHash = SecurityHashUtils.sha256Text("Innova Link Telemetry")
        assertTrue(SecurityHashUtils.isValidSha256Hex(textHash))

        val pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".toByteArray()
        val m4aBytes = byteArrayOf(0x00, 0x00, 0x00, 0x20, 0x66, 0x74, 0x79, 0x70, 0x4D, 0x34, 0x41)
        val pdfHash = SecurityHashUtils.sha256Stream(ByteArrayInputStream(pdfBytes))
        val m4aHash = SecurityHashUtils.sha256Stream(ByteArrayInputStream(m4aBytes))
        assertTrue(SecurityHashUtils.isValidSha256Hex(pdfHash))
        assertTrue(SecurityHashUtils.isValidSha256Hex(m4aHash))
        assertNotEquals(pdfHash, m4aHash)

        val proofAlice = SecurityHashUtils.computePriorArtContentHash(
            ownerUid = "alice_uid",
            referenceCode = "INN-DZ-2026-ABCDEF",
            title = "Smart Hydroponics",
            description = "Solar sensor telemetry node for Sahara agriculture.",
            category = "AgriTech",
            attachmentHashes = listOf(pdfHash, m4aHash),
            attachmentNames = listOf("spec.pdf", "note.m4a")
        )
        val proofAliceRepeat = SecurityHashUtils.computePriorArtContentHash(
            ownerUid = "alice_uid",
            referenceCode = "INN-DZ-2026-ABCDEF",
            title = "Smart Hydroponics",
            description = "Solar sensor telemetry node for Sahara agriculture.",
            category = "AgriTech",
            attachmentHashes = listOf(pdfHash, m4aHash),
            attachmentNames = listOf("spec.pdf", "note.m4a")
        )
        val proofBob = SecurityHashUtils.computePriorArtContentHash(
            ownerUid = "bob_uid",
            referenceCode = "INN-DZ-2026-ABCDEF",
            title = "Smart Hydroponics",
            description = "Solar sensor telemetry node for Sahara agriculture.",
            category = "AgriTech",
            attachmentHashes = listOf(pdfHash, m4aHash),
            attachmentNames = listOf("spec.pdf", "note.m4a")
        )

        assertTrue(SecurityHashUtils.isValidSha256Hex(proofAlice))
        assertEquals(proofAlice, proofAliceRepeat)
        assertNotEquals(proofAlice, proofBob)
        assertFalse(SecurityHashUtils.isValidSha256Hex("short"))
        assertFalse(SecurityHashUtils.isValidSha256Hex("z".repeat(64)))

        assertEquals("audio/mp4", FirebaseStorageHelper.resolveSafeMimeType(null, "brief.m4a", MediaUploadKind.VAULT_MEDIA))
        assertEquals("application/pdf", FirebaseStorageHelper.resolveSafeMimeType(null, "patent.pdf", MediaUploadKind.VAULT_MEDIA))
        assertEquals("image/png", FirebaseStorageHelper.resolveSafeMimeType(null, "diagram.png", MediaUploadKind.VAULT_MEDIA))
        assertNull(FirebaseStorageHelper.resolveSafeMimeType("application/vnd.android.package-archive", "evil.apk", MediaUploadKind.VAULT_MEDIA))

        val project = VaultProject(
            ownerUid = "alice_uid",
            contentHashSha256 = proofAlice,
            createdAtServer = Timestamp(Date(1767225600000L))
        )
        assertEquals("alice_uid", project.effectiveOwnerId)
        assertEquals(proofAlice, project.effectiveHash)
        assertEquals(1767225600L, project.effectiveTimestamp?.seconds)
    }

    @Test
    fun hubMenuPalette_cyclesAcrossCuratedColorsSafely() {
        assertEquals(4, HubMenuPalette.InnovationAccents.size)
        assertEquals(4, HubMenuPalette.InnovationAccents.distinct().size)

        assertEquals(1, HubMenuPalette.nextIndex(0))
        assertEquals(2, HubMenuPalette.nextIndex(1))
        assertEquals(3, HubMenuPalette.nextIndex(2))
        assertEquals(0, HubMenuPalette.nextIndex(3))
        assertEquals(0, HubMenuPalette.nextIndex(7))

        assertEquals(HubMenuPalette.colorAt(0), HubMenuPalette.colorAt(4))
        assertEquals(HubMenuPalette.colorAt(1), HubMenuPalette.colorAt(-3))
        assertEquals(9, HubMenuDestination.entries.size)
        assertTrue(HubMenuDestination.VAULT in HubMenuDestination.entries)
        assertTrue(HubMenuDestination.FEED in HubMenuDestination.entries)
        assertTrue(HubMenuDestination.MESSAGES in HubMenuDestination.entries)
        assertTrue(HubMenuDestination.AI_ASSISTANT in HubMenuDestination.entries)
    }

    @Test
    fun callsSubscriptionsAndApprovedViewers_modelsHaveSafeDefaults() {
        val viewer = ApprovedViewer(
            id = "uid_reviewer_1",
            viewerUid = "uid_reviewer_1",
            viewerName = "Dr. Sara Mansouri",
            viewerRole = "RESEARCHER",
            grantedBy = "uid_owner"
        )
        assertEquals("uid_reviewer_1", viewer.viewerUid)
        assertEquals("uid_owner", viewer.grantedBy)

        val subReq = SubscriptionRequest(
            id = "uid_owner",
            userId = "uid_owner",
            displayName = "Amira Benali",
            requestedTier = SubscriptionTier.PRO.name
        )
        assertEquals("PENDING", subReq.status)
        assertEquals("MONTHLY", subReq.billingCycle)
        assertEquals(SubscriptionTier.FREE.name, subReq.currentTier)

        val call = CallSession(
            id = "call_1",
            conversationId = "conv_99",
            initiatorId = "uid_owner",
            callType = CallType.VIDEO.name,
            roomSlug = "innova-conv_99-call_1",
            roomUrl = "https://meet.jit.si/innova-conv_99-call_1"
        )
        assertEquals(CallStatus.RINGING.name, call.status)
        assertEquals("JITSI_MEET", call.provider)

        val vaultLink = NotificationDeepLink(
            targetRoute = "publish",
            vaultId = "vault_123",
            callId = "call_1"
        )
        assertEquals("publish", vaultLink.targetRoute)
        assertEquals("vault_123", vaultLink.vaultId)
        assertEquals("call_1", vaultLink.callId)
    }

    @Test
    fun emailAuthValidator_validatesNameEmailPasswordsAndStringsAcrossAllLocales() {
        assertTrue(EmailAuthValidator.isValidEmail("innovator@univ-khenchela.dz"))
        assertFalse(EmailAuthValidator.isValidEmail("invalid-email"))
        assertFalse(EmailAuthValidator.isValidPassword("12345"))
        assertTrue(EmailAuthValidator.isValidPassword("secret123"))
        assertFalse(EmailAuthValidator.isValidDisplayName("A"))
        assertTrue(EmailAuthValidator.isValidDisplayName("Amira Benali"))

        AppLanguage.entries.forEach { lang ->
            val s = authAccountStringsFor(lang)
            assertTrue(s.emailLabel.isNotBlank())
            assertTrue(s.passwordLabel.isNotBlank())
            assertTrue(s.signInEmailButton.isNotBlank())
            assertTrue(s.registerEmailButton.isNotBlank())
            assertTrue(s.sendResetEmailButton.isNotBlank())
            assertTrue(s.biometricGateUnlockButton.isNotBlank())

            assertEquals(
                s.errorInvalidName,
                EmailAuthValidator.validateRegistration("A", "a@b.dz", "123456", "123456", s)
            )
            assertEquals(
                s.errorInvalidEmail,
                EmailAuthValidator.validateRegistration("Amira", "bad", "123456", "123456", s)
            )
            assertEquals(
                s.errorWeakPassword,
                EmailAuthValidator.validateRegistration("Amira", "a@b.dz", "123", "123", s)
            )
            assertEquals(
                s.errorPasswordMismatch,
                EmailAuthValidator.validateRegistration("Amira", "a@b.dz", "123456", "654321", s)
            )
            assertNull(
                EmailAuthValidator.validateRegistration("Amira Benali", "amira@univ.dz", "123456", "123456", s)
            )
            assertNull(EmailAuthValidator.validateLogin("amira@univ.dz", "123456", s))
        }
    }

    @Test
    fun searchNormalizer_normalizesArabicVariantsHandlesHashtagsAndTokens() {
        assertEquals("ابتكار", SearchNormalizer.normalizeForSearch("إِبْتِكَار"))
        assertEquals("جامعه خنشله", SearchNormalizer.normalizeForSearch("جامعة خنشلة"))
        assertEquals("amirabenali", SearchNormalizer.normalizeUsername("@Amira-Benali!"))
        assertEquals("amira_benali", SearchNormalizer.normalizeUsername("@amira_benali!"))
        assertTrue(SearchNormalizer.isValidUsername("amira_dz_01"))
        assertFalse(SearchNormalizer.isValidUsername("ab"))

        val tokens = SearchNormalizer.buildSearchTokens(
            "جامعة عباس لغرور خنشلة",
            "@amira_benali",
            "#Decision1275"
        )
        assertTrue(tokens.contains("amira_benali"))
        assertTrue(tokens.contains("@amira_benali"))
        assertTrue(tokens.contains("#decision1275"))
        assertTrue(tokens.contains("خنشله"))

        assertTrue(
            SearchNormalizer.matchesQuery(
                "جامعة خنشلة",
                "مخبر البحث بجامعة عباس لغرور خنشلة"
            )
        )
        assertFalse(SearchNormalizer.matchesQuery("blockchain", "LoRaWAN Agriculture"))
    }

    @Test
    fun vaultChainedHashAndQrCodeGenerator_produceDeterministicValidOutputs() {
        val rootHash = SecurityHashUtils.sha256Text("root-v1")
        val v2 = SecurityHashUtils.computeChainedVersionHash(
            vaultId = "vault_99",
            versionNumber = 2,
            prevHashSha256 = rootHash,
            title = "Smart Solar Node v2",
            description = "Added dual MPPT telemetry",
            attachmentHashes = listOf(SecurityHashUtils.sha256Text("schematic")),
            attachmentNames = listOf("schematic.pdf")
        )
        val v2Repeat = SecurityHashUtils.computeChainedVersionHash(
            vaultId = "vault_99",
            versionNumber = 2,
            prevHashSha256 = rootHash,
            title = "Smart Solar Node v2",
            description = "Added dual MPPT telemetry",
            attachmentHashes = listOf(SecurityHashUtils.sha256Text("schematic")),
            attachmentNames = listOf("schematic.pdf")
        )
        val v3DifferentPrev = SecurityHashUtils.computeChainedVersionHash(
            vaultId = "vault_99",
            versionNumber = 2,
            prevHashSha256 = SecurityHashUtils.sha256Text("tampered"),
            title = "Smart Solar Node v2",
            description = "Added dual MPPT telemetry",
            attachmentHashes = listOf(SecurityHashUtils.sha256Text("schematic")),
            attachmentNames = listOf("schematic.pdf")
        )
        assertTrue(SecurityHashUtils.isValidSha256Hex(v2))
        assertEquals(v2, v2Repeat)
        assertNotEquals(v2, v3DifferentPrev)

        val payload = "INNOVA|INN-DZ-2026-AB12CD|$v2"
        val qr1 = QrCodeGenerator.encode(payload)
        val qr2 = QrCodeGenerator.encode(payload)
        assertEquals(qr1, qr2)
        assertTrue(qr1.size in 21..41)
        // Verify top-left finder pattern center (3,3) and corners are dark
        assertTrue(qr1.get(0, 0))
        assertTrue(qr1.get(3, 3))
        assertTrue(qr1.get(0, qr1.size - 1))
        assertTrue(qr1.get(qr1.size - 1, 0))
    }

    @Test
    fun profileExtendedStrings_areCompleteAcrossLocalesAndEnums() {
        AppLanguage.entries.forEach { lang ->
            val ext = profileExtendedStringsFor(lang)
            assertTrue(ext.fullNameLabel.isNotBlank())
            assertTrue(ext.usernameLabel.isNotBlank())
            assertTrue(ext.accountSecurityTitle.isNotBlank())
            assertTrue(ext.privacyGranularTitle.isNotBlank())
            assertTrue(ext.vaultExportPdfButton.isNotBlank())
            assertTrue(ext.vaultVerifyButton.isNotBlank())
            assertTrue(ext.vaultNdaGateTitle.isNotBlank())
            AvailabilityStatus.entries.forEach { status ->
                assertTrue(status.localizedLabel(ext).isNotBlank())
            }
            AudiencePolicy.entries.forEach { policy ->
                assertTrue(policy.localizedLabel(ext).isNotBlank())
            }
        }
    }
}
