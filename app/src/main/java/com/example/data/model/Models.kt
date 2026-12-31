package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProfileType {
    STUDENT, RESEARCHER, DEVELOPER, ENTREPRENEUR, INVESTOR, INSTITUTION;

    companion object {
        fun safeValueOf(raw: String?): ProfileType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class AccessLevel {
    PRIVATE, INSTITUTIONAL, PUBLIC;

    companion object {
        fun safeValueOf(raw: String?): AccessLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PRIVATE
    }
}

enum class InstitutionType {
    UNIVERSITY, INCUBATOR, LAB, COMPANY, GOVERNMENT;

    companion object {
        fun safeValueOf(raw: String?): InstitutionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNIVERSITY
    }
}

enum class CollabStatus {
    OPEN, IN_PROGRESS, CLOSED;

    companion object {
        fun safeValueOf(raw: String?): CollabStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class AttachmentType {
    TEXT, IMAGE, DOCUMENT, VOICE;

    companion object {
        fun safeValueOf(raw: String?): AttachmentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun safeValueOf(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class SubscriptionTier {
    FREE, PRO, INSTITUTIONAL;

    companion object {
        fun safeValueOf(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class CallType {
    AUDIO, VIDEO;

    companion object {
        fun safeValueOf(raw: String?): CallType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUDIO
    }
}

enum class CallStatus {
    RINGING, ACTIVE, ENDED;

    companion object {
        fun safeValueOf(raw: String?): CallStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RINGING
    }
}

enum class AvailabilityStatus {
    NONE, OPEN_TO_COLLAB, SEEKING_FUNDING, MENTORING, HIRING;

    companion object {
        fun safeValueOf(raw: String?): AvailabilityStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN_TO_COLLAB
    }
}

enum class AudiencePolicy {
    EVERYONE, FOLLOWERS, NOBODY;

    companion object {
        fun safeValueOf(raw: String?): AudiencePolicy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EVERYONE
    }
}

@Keep
@IgnoreExtraProperties
data class ProfileEntry(
    val id: String = "",
    val title: String = "",
    val organization: String = "",
    val startYear: String = "",
    val endYear: String = "",
    val isCurrent: Boolean = false,
    val description: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val profileType: String = ProfileType.STUDENT.name,
    val university: String = "",
    val institutionId: String = "",
    val specialization: String = "",
    val bio: String = "",
    val city: String = "",
    val country: String = "",
    val spokenLanguages: List<String> = emptyList(),
    val availabilityStatus: String = AvailabilityStatus.OPEN_TO_COLLAB.name,
    val skills: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val experience: List<ProfileEntry> = emptyList(),
    val education: List<ProfileEntry> = emptyList(),
    val externalLinks: Map<String, String> = emptyMap(),
    val verificationStatus: String = "UNVERIFIED",
    val verificationDocLabel: String = "",
    val verificationDocUrl: String = "",
    val privacyPublicProfile: Boolean = true,
    val privacyAllowMessages: Boolean = true,
    val privacyAiConsent: Boolean = false,
    val privacyAnalyticsOptIn: Boolean = false,
    val showEmailOnProfile: Boolean = false,
    val showPublicVault: Boolean = true,
    val showCareerTimeline: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val whoCanMessage: String = AudiencePolicy.EVERYONE.name,
    val whoCanMention: String = AudiencePolicy.EVERYONE.name,
    val biometricLockEnabled: Boolean = false,
    val preferredLanguage: String = "AR",
    val subscriptionTier: String = "FREE",
    val followingCount: Long = 0L,
    val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val university: String = "",
    val profileType: String = ProfileType.STUDENT.name,
    val docLabel: String = "",
    val docUrl: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    val reviewNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val profileType: String = ProfileType.STUDENT.name,
    val university: String = "",
    val specialization: String = "",
    val bio: String = "",
    val city: String = "",
    val country: String = "",
    val spokenLanguages: List<String> = emptyList(),
    val availabilityStatus: String = AvailabilityStatus.OPEN_TO_COLLAB.name,
    val skills: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val experience: List<ProfileEntry> = emptyList(),
    val education: List<ProfileEntry> = emptyList(),
    val externalLinks: Map<String, String> = emptyMap(),
    val verified: Boolean = false,
    val discoverable: Boolean = true,
    val allowMessages: Boolean = true,
    val showPublicVault: Boolean = true,
    val showCareerTimeline: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val whoCanMessage: String = AudiencePolicy.EVERYONE.name,
    val whoCanMention: String = AudiencePolicy.EVERYONE.name,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val followerUids: List<String> = emptyList(),
    val searchTokens: List<String> = emptyList(),
    val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val profileType: String = ProfileType.STUDENT.name,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUserRecord(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "INFO",
    val targetRoute: String = "home",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultProject(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val referenceCode: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val accessLevel: String = AccessLevel.PRIVATE.name,
    val sharedInstitutionIds: List<String> = emptyList(),
    val sharedInstitutionNames: List<String> = emptyList(),
    val coInventorUids: List<String> = emptyList(),
    val coInventorNames: List<String> = emptyList(),
    val attachmentNames: List<String> = emptyList(),
    val attachmentUrls: List<String> = emptyList(),
    val attachmentHashes: List<String> = emptyList(),
    val contentHashSha256: String = "",
    val sha256Digest: String = "",
    val currentVersion: Int = 1,
    val latestVersionHash: String = "",
    val ndaRequired: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    @ServerTimestamp val createdAtServer: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val effectiveOwnerId: String
        get() = ownerUid.ifBlank { ownerId }

    @get:Exclude
    val effectiveHash: String
        get() = contentHashSha256.ifBlank { sha256Digest }

    @get:Exclude
    val effectiveTimestamp: Timestamp?
        get() = createdAtServer ?: createdAt
}

@Keep
@IgnoreExtraProperties
data class VaultVersion(
    @DocumentId val id: String = "",
    val vaultId: String = "",
    val versionNumber: Int = 1,
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val attachmentNames: List<String> = emptyList(),
    val attachmentUrls: List<String> = emptyList(),
    val attachmentHashes: List<String> = emptyList(),
    val prevHashSha256: String = "",
    val contentHashSha256: String = "",
    @ServerTimestamp val createdAtServer: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultAuditLog(
    @DocumentId val id: String = "",
    val vaultId: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "VIEWED",
    val details: String = "",
    val ndaAccepted: Boolean = false,
    @ServerTimestamp val createdAtServer: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = ProfileType.STUDENT.name,
    val authorInstitution: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "",
    val hashtags: List<String> = emptyList(),
    val imageLabel: String = "",
    val imageUrl: String = "",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val commentsCount: Long = 0L,
    val trendingScore: Long = 0L,
    val searchTokens: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollaborationRequest(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerInstitution: String = "",
    val projectTitle: String = "",
    val summary: String = "",
    val neededRoles: List<String> = emptyList(),
    val neededSkills: List<String> = emptyList(),
    val targetAudience: String = "ALL",
    val status: String = CollabStatus.OPEN.name,
    val visibility: String = "PUBLIC",
    val applicantUids: List<String> = emptyList(),
    val searchTokens: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollaborationApplicant(
    @DocumentId val id: String = "",
    val collabId: String = "",
    val applicantUid: String = "",
    val applicantName: String = "",
    val applicantPhotoUrl: String = "",
    val applicantRole: String = ProfileType.STUDENT.name,
    val applicantUniversity: String = "",
    val message: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PartnershipStatus {
    LISTED, IN_DISCUSSION, OFFICIAL_PARTNER;
    companion object {
        fun safeValueOf(raw: String?): PartnershipStatus =
            entries.firstOrNull { it.name == raw } ?: LISTED
    }
}

enum class MentorshipStatus {
    PENDING, UNDER_REVIEW, ACCEPTED, DECLINED;
    companion object {
        fun safeValueOf(raw: String?): MentorshipStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Institution(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val nameAr: String = "",
    val nameFr: String = "",
    val type: String = InstitutionType.UNIVERSITY.name,
    val city: String = "",
    val country: String = "",
    val description: String = "",
    val announcement: String = "",
    val opportunities: List<String> = emptyList(),
    val partnershipStatus: String = PartnershipStatus.LISTED.name,
    val incubatorName: String = "",
    val incubatorProgram: String = "",
    val supportedDomains: List<String> = emptyList(),
    val mentorshipAvailable: Boolean = false,
    val contactEmail: String = "",
    val verified: Boolean = false,
    val publicListing: Boolean = true,
    val followerUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MentorshipRequest(
    @DocumentId val id: String = "",
    val institutionId: String = "",
    val institutionName: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterUniversity: String = "",
    val requesterSpecialization: String = "",
    val projectTitle: String = "",
    val domain: String = "",
    val summary: String = "",
    val status: String = MentorshipStatus.PENDING.name,
    val reviewerNotes: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionDiscussion(
    @DocumentId val id: String = "",
    val institutionId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = ProfileType.STUDENT.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = "PRIVATE",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val attachmentType: String = AttachmentType.TEXT.name,
    val attachmentLabel: String = "",
    val attachmentUrl: String = "",
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApprovedViewer(
    @DocumentId val id: String = "",
    val viewerUid: String = "",
    val viewerName: String = "",
    val viewerRole: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val grantedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currentTier: String = SubscriptionTier.FREE.name,
    val requestedTier: String = SubscriptionTier.PRO.name,
    val billingCycle: String = "MONTHLY",
    val institutionName: String = "",
    val notes: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val initiatorId: String = "",
    val initiatorName: String = "",
    val callType: String = CallType.AUDIO.name,
    val status: String = CallStatus.RINGING.name,
    val provider: String = "JITSI_MEET",
    val roomSlug: String = "",
    val roomUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class NotificationDeepLink(
    val targetRoute: String,
    val conversationId: String? = null,
    val vaultId: String? = null,
    val callId: String? = null,
    val targetId: String? = null,
    val eventTimeMillis: Long = System.currentTimeMillis()
)

enum class ReportTargetType {
    POST, PROFILE, MESSAGE, VAULT, COMMENT;

    companion object {
        fun safeValueOf(raw: String?): ReportTargetType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POST
    }
}

enum class ReportReason {
    SPAM, HARASSMENT, INAPPROPRIATE, MISINFORMATION, IP_INFRINGEMENT, OTHER;

    companion object {
        fun safeValueOf(raw: String?): ReportReason =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = ReportTargetType.POST.name,
    val targetId: String = "",
    val targetOwnerUid: String = "",
    val reason: String = ReportReason.OTHER.name,
    val details: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
