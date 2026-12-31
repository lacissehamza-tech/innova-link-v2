package com.example.ui.screens.home

import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.data.model.AvailabilityStatus
import com.example.data.model.CommunityPost
import com.example.data.model.ProfileType
import com.example.data.model.UserAccount
import java.net.URI
import java.util.Locale

enum class HomeServiceId {
    GUIDE,
    VAULT,
    OPPORTUNITIES,
    INSTITUTIONS,
    AI,
    PROJECTS
}

enum class HomeFeedFilter {
    ALL,
    FOR_YOU,
    TRENDING,
    MEDIA,
    SAVED
}

object HomePersonalizer {

    private val VIDEO_EXTENSIONS = listOf(".mp4", ".webm", ".mov", ".m3u8", ".mkv")
    private val VIDEO_HOSTS = listOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "vimeo.com", "www.vimeo.com")

    /**
     * Dynamically orders the 6 Smart Service Cards according to the user's real role.
     */
    fun orderedServicesFor(role: ProfileType): List<HomeServiceId> = when (role) {
        ProfileType.STUDENT -> listOf(
            HomeServiceId.GUIDE,
            HomeServiceId.VAULT,
            HomeServiceId.AI,
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.INSTITUTIONS,
            HomeServiceId.PROJECTS
        )
        ProfileType.RESEARCHER -> listOf(
            HomeServiceId.VAULT,
            HomeServiceId.INSTITUTIONS,
            HomeServiceId.AI,
            HomeServiceId.PROJECTS,
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.GUIDE
        )
        ProfileType.DEVELOPER -> listOf(
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.VAULT,
            HomeServiceId.AI,
            HomeServiceId.PROJECTS,
            HomeServiceId.GUIDE,
            HomeServiceId.INSTITUTIONS
        )
        ProfileType.ENTREPRENEUR -> listOf(
            HomeServiceId.VAULT,
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.AI,
            HomeServiceId.INSTITUTIONS,
            HomeServiceId.PROJECTS,
            HomeServiceId.GUIDE
        )
        ProfileType.INVESTOR -> listOf(
            HomeServiceId.PROJECTS,
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.INSTITUTIONS,
            HomeServiceId.VAULT,
            HomeServiceId.AI,
            HomeServiceId.GUIDE
        )
        ProfileType.INSTITUTION -> listOf(
            HomeServiceId.INSTITUTIONS,
            HomeServiceId.PROJECTS,
            HomeServiceId.OPPORTUNITIES,
            HomeServiceId.VAULT,
            HomeServiceId.GUIDE,
            HomeServiceId.AI
        )
    }

    /**
     * Extracts safe HTTPS video URLs from a post's raw media string.
     */
    fun extractSafeVideoUrls(rawUrl: String): List<String> {
        if (rawUrl.isBlank()) return emptyList()
        return rawUrl
            .split('|', ',', '\n')
            .map { it.trim() }
            .filter { isVideoMediaUrl(it) }
            .distinct()
    }

    fun isVideoMediaUrl(rawUrl: String): Boolean {
        if (!RemoteUiConfig.isSafeHttpsUrl(rawUrl)) return false
        return runCatching {
            val uri = URI(rawUrl.trim())
            val host = (uri.host ?: "").lowercase(Locale.ROOT)
            val path = (uri.path ?: "").lowercase(Locale.ROOT)
            host in VIDEO_HOSTS || VIDEO_EXTENSIONS.any { path.endsWith(it) }
        }.getOrDefault(false)
    }

    fun hostLabelOf(rawUrl: String): String {
        return runCatching {
            URI(rawUrl.trim()).host?.removePrefix("www.").orEmpty()
        }.getOrDefault("").ifBlank { "video" }
    }

    fun hasMedia(post: CommunityPost): Boolean {
        if (post.imageUrl.isBlank()) return false
        if (post.imageLabel.endsWith(".pdf", ignoreCase = true)) return false
        return post.imageUrl
            .split('|', ',', '\n')
            .map { it.trim() }
            .any { RemoteUiConfig.isSafeHttpsUrl(it) }
    }

    /**
     * Scores a post against a user's real profile attributes (interests, skills, specialization, university, role).
     */
    fun relevanceScoreFor(post: CommunityPost, user: UserAccount?): Int {
        if (user == null) return 0
        var score = 0
        val keywords = buildSet {
            user.interests.forEach { if (it.isNotBlank()) add(it.trim().lowercase(Locale.ROOT)) }
            user.skills.forEach { if (it.isNotBlank()) add(it.trim().lowercase(Locale.ROOT)) }
            if (user.specialization.isNotBlank()) add(user.specialization.trim().lowercase(Locale.ROOT))
        }
        val haystack = listOf(
            post.title,
            post.content,
            post.category,
            post.hashtags.joinToString(" ")
        ).joinToString(" ").lowercase(Locale.ROOT)

        keywords.forEach { kw ->
            if (kw.length >= 2 && haystack.contains(kw)) score += 3
        }
        if (user.university.isNotBlank() &&
            post.authorInstitution.equals(user.university, ignoreCase = true)
        ) {
            score += 4
        }
        if (post.authorRole.equals(user.profileType, ignoreCase = true)) {
            score += 2
        }
        return score
    }

    fun filterAndSortPosts(
        posts: List<CommunityPost>,
        filter: HomeFeedFilter,
        user: UserAccount?,
        savedPostIds: Set<String>,
        blockedUids: Set<String>,
        mutedUids: Set<String>
    ): List<CommunityPost> {
        val visible = posts.filter { it.authorId !in blockedUids && it.authorId !in mutedUids }
        return when (filter) {
            HomeFeedFilter.ALL -> visible
            HomeFeedFilter.FOR_YOU -> {
                val scored = visible.map { it to relevanceScoreFor(it, user) }
                val matched = scored.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
                if (matched.isNotEmpty()) matched else visible.sortedByDescending { it.trendingScore }
            }
            HomeFeedFilter.TRENDING -> visible.sortedByDescending { it.trendingScore }
            HomeFeedFilter.MEDIA -> visible.filter { hasMedia(it) }
            HomeFeedFilter.SAVED -> visible.filter { it.id in savedPostIds }
        }
    }

    fun availabilityLabel(status: AvailabilityStatus, language: AppLanguage): String = when (status) {
        AvailabilityStatus.NONE -> ""
        AvailabilityStatus.OPEN_TO_COLLAB -> when (language) {
            AppLanguage.AR -> "متاح للتعاون"
            AppLanguage.FR -> "Ouvert à collaborer"
            AppLanguage.EN -> "Open to collaborate"
        }
        AvailabilityStatus.SEEKING_FUNDING -> when (language) {
            AppLanguage.AR -> "يبحث عن تمويل"
            AppLanguage.FR -> "Recherche financement"
            AppLanguage.EN -> "Seeking funding"
        }
        AvailabilityStatus.MENTORING -> when (language) {
            AppLanguage.AR -> "متاح للإرشاد"
            AppLanguage.FR -> "Mentor disponible"
            AppLanguage.EN -> "Mentoring"
        }
        AvailabilityStatus.HIRING -> when (language) {
            AppLanguage.AR -> "يبحث عن فريق"
            AppLanguage.FR -> "Recrute une équipe"
            AppLanguage.EN -> "Building a team"
        }
    }
}

data class HomeCopy(
    val hubTitle: String,
    val hubSubtitle: String,
    val personalizedForRolePrefix: String,
    val searchContentDesc: String,
    val profileContentDesc: String,
    val startPostCta: String,
    val protectIdeaCta: String,
    val statOpportunities: String,
    val serviceGuideTitle: String,
    val serviceGuideSub: String,
    val serviceVaultTitle: String,
    val serviceVaultSub: String,
    val serviceOpportunitiesTitle: String,
    val serviceOpportunitiesSub: String,
    val serviceInstitutionsTitle: String,
    val serviceInstitutionsSub: String,
    val serviceAiTitle: String,
    val serviceAiSub: String,
    val serviceProjectsTitle: String,
    val serviceProjectsSub: String,
    val filterForYou: String,
    val filterMedia: String,
    val filterSaved: String,
    val emptySavedTitle: String,
    val emptySavedBody: String,
    val emptyMediaTitle: String,
    val emptyMediaBody: String,
    val showAllAction: String,
    val saveAction: String,
    val savedAction: String,
    val postSavedToast: String,
    val postUnsavedToast: String,
    val videoOpenLabel: String,
    val guideSheetTitle: String,
    val guideSheetSubtitle: String,
    val guideStep1Title: String,
    val guideStep1Body: String,
    val guideStep2Title: String,
    val guideStep2Body: String,
    val guideStep3Title: String,
    val guideStep3Body: String,
    val guideStep4Title: String,
    val guideStep4Body: String,
    val guideStep5Title: String,
    val guideStep5Body: String,
    val guideStartNow: String
)

fun homeCopyFor(language: AppLanguage): HomeCopy = when (language) {
    AppLanguage.AR -> HomeCopy(
        hubTitle = "مركز الابتكار الذكي",
        hubSubtitle = "كل أدوات الحماية والتعاون والفرص في مكان واحد",
        personalizedForRolePrefix = "مخصّص لـ",
        searchContentDesc = "بحث موحّد",
        profileContentDesc = "ملفي الشخصي",
        startPostCta = "نشر مشروع",
        protectIdeaCta = "حماية فكرة",
        statOpportunities = "فرص مفتوحة",
        serviceGuideTitle = "دليل الابتكار",
        serviceGuideSub = "خطواتك العملية",
        serviceVaultTitle = "خزنة الابتكار",
        serviceVaultSub = "توثيق SHA-256",
        serviceOpportunitiesTitle = "الفرص والتعاون",
        serviceOpportunitiesSub = "فرق وتمويل",
        serviceInstitutionsTitle = "الجامعات والمؤسسات",
        serviceInstitutionsSub = "شركاء معتمدون",
        serviceAiTitle = "مساعد الذكاء",
        serviceAiSub = "تحليل وصياغة",
        serviceProjectsTitle = "المشاريع والابتكارات",
        serviceProjectsSub = "استكشاف المجتمع",
        filterForYou = "لك",
        filterMedia = "وسائط",
        filterSaved = "المحفوظة",
        emptySavedTitle = "لا توجد منشورات محفوظة بعد",
        emptySavedBody = "اضغط على أيقونة الحفظ في أي منشور أو مشروع للرجوع إليه لاحقاً حتى دون اتصال.",
        emptyMediaTitle = "لا توجد وسائط مرئية حالياً",
        emptyMediaBody = "ستظهر هنا المشاريع التي تتضمن صوراً متعددة أو روابط فيديو.",
        showAllAction = "عرض الكل",
        saveAction = "حفظ",
        savedAction = "محفوظ",
        postSavedToast = "تم حفظ المنشور في قائمتك",
        postUnsavedToast = "تمت إزالة المنشور من المحفوظات",
        videoOpenLabel = "تشغيل الفيديو",
        guideSheetTitle = "دليل INNOVA LINK",
        guideSheetSubtitle = "خارطة طريق عملية للمبتكرين والطلبة والباحثين",
        guideStep1Title = "1. احمِ فكرتك أولاً",
        guideStep1Body = "سجّل مشروعك ببصمة SHA-256 داخل خزنة الابتكار لتحصل على شهادة أسبقية رقمية.",
        guideStep2Title = "2. طوّر عرضك مع الذكاء",
        guideStep2Body = "استخدم INNOVA AI لصياغة الملخص، تحديد القيمة المضافة، وتحسين وصف مشروعك.",
        guideStep3Title = "3. كوّن فريقك أو انضم لفرصة",
        guideStep3Body = "تصفّح طلبات التعاون المفتوحة وقدّم مهاراتك لمشاريع جامعية وناشئة حقيقية.",
        guideStep4Title = "4. تواصل مع الجامعات والمؤسسات",
        guideStep4Body = "تابع الحاضنات والمخابر والجامعات وشارك في نقاشاتها الرسمية.",
        guideStep5Title = "5. انشر إنجازك للمجتمع",
        guideStep5Body = "شارك مشروعك مع صور وروابط ووسوم ليصل للباحثين والمستثمرين.",
        guideStartNow = "ابدأ الآن"
    )
    AppLanguage.FR -> HomeCopy(
        hubTitle = "Hub d'innovation",
        hubSubtitle = "Protection, collaboration et opportunités au même endroit",
        personalizedForRolePrefix = "Adapté pour",
        searchContentDesc = "Recherche unifiée",
        profileContentDesc = "Mon profil",
        startPostCta = "Publier",
        protectIdeaCta = "Protéger",
        statOpportunities = "Opportunités",
        serviceGuideTitle = "INNOVA GUIDE",
        serviceGuideSub = "Étapes pratiques",
        serviceVaultTitle = "INNOVA VAULT",
        serviceVaultSub = "Scellé SHA-256",
        serviceOpportunitiesTitle = "Opportunités",
        serviceOpportunitiesSub = "Équipes & appels",
        serviceInstitutionsTitle = "Institutions",
        serviceInstitutionsSub = "Campus & labos",
        serviceAiTitle = "INNOVA AI",
        serviceAiSub = "Analyse & pitch",
        serviceProjectsTitle = "Projets",
        serviceProjectsSub = "Explorer le hub",
        filterForYou = "Pour vous",
        filterMedia = "Médias",
        filterSaved = "Enregistrés",
        emptySavedTitle = "Aucun post enregistré",
        emptySavedBody = "Touchez l'icône d'enregistrement sur un projet pour le retrouver ici même hors ligne.",
        emptyMediaTitle = "Aucun média pour le moment",
        emptyMediaBody = "Les publications contenant des photos ou des vidéos apparaîtront ici.",
        showAllAction = "Tout afficher",
        saveAction = "Enregistrer",
        savedAction = "Enregistré",
        postSavedToast = "Publication enregistrée",
        postUnsavedToast = "Retirée des favoris",
        videoOpenLabel = "Lire la vidéo",
        guideSheetTitle = "INNOVA GUIDE",
        guideSheetSubtitle = "Feuille de route pratique pour innovateurs, étudiants et chercheurs",
        guideStep1Title = "1. Protégez votre idée",
        guideStep1Body = "Enregistrez votre projet avec SHA-256 dans le Vault pour obtenir une preuve numérique.",
        guideStep2Title = "2. Affinez avec INNOVA AI",
        guideStep2Body = "Structurez votre résumé, votre proposition de valeur et votre pitch.",
        guideStep3Title = "3. Rejoignez une équipe",
        guideStep3Body = "Parcourez les opportunités ouvertes et candidatez avec vos compétences.",
        guideStep4Title = "4. Connectez-vous aux campus",
        guideStep4Body = "Suivez universités, incubateurs et laboratoires officiels.",
        guideStep5Title = "5. Publiez votre avancée",
        guideStep5Body = "Partagez vos visuels, liens et hashtags avec la communauté.",
        guideStartNow = "Ouvrir"
    )
    AppLanguage.EN -> HomeCopy(
        hubTitle = "Smart Innovation Hub",
        hubSubtitle = "Protection, collaboration, and opportunities in one workspace",
        personalizedForRolePrefix = "Tailored for",
        searchContentDesc = "Unified search",
        profileContentDesc = "My profile",
        startPostCta = "Publish",
        protectIdeaCta = "Protect Idea",
        statOpportunities = "Opportunities",
        serviceGuideTitle = "INNOVA GUIDE",
        serviceGuideSub = "Actionable steps",
        serviceVaultTitle = "INNOVA VAULT",
        serviceVaultSub = "SHA-256 proof",
        serviceOpportunitiesTitle = "Opportunities",
        serviceOpportunitiesSub = "Teams & calls",
        serviceInstitutionsTitle = "Institutions",
        serviceInstitutionsSub = "Labs & campuses",
        serviceAiTitle = "INNOVA AI",
        serviceAiSub = "Draft & review",
        serviceProjectsTitle = "Projects",
        serviceProjectsSub = "Explore hub",
        filterForYou = "For You",
        filterMedia = "Media",
        filterSaved = "Saved",
        emptySavedTitle = "No saved posts yet",
        emptySavedBody = "Tap the bookmark icon on any post or project to access it here anytime, even offline.",
        emptyMediaTitle = "No media posts yet",
        emptyMediaBody = "Projects with multiple photos or video links will appear here.",
        showAllAction = "Show All",
        saveAction = "Save",
        savedAction = "Saved",
        postSavedToast = "Post saved to your list",
        postUnsavedToast = "Removed from saved posts",
        videoOpenLabel = "Play video",
        guideSheetTitle = "INNOVA GUIDE",
        guideSheetSubtitle = "Practical roadmap for innovators, students, and researchers",
        guideStep1Title = "1. Protect your idea first",
        guideStep1Body = "Seal your project with SHA-256 inside INNOVA VAULT for verifiable timestamp proof.",
        guideStep2Title = "2. Refine with INNOVA AI",
        guideStep2Body = "Use AI assistance to tighten your abstract, value proposition, and project pitch.",
        guideStep3Title = "3. Build a team or apply",
        guideStep3Body = "Browse open collaborations and match your skills with real university and startup teams.",
        guideStep4Title = "4. Connect with institutions",
        guideStep4Body = "Follow verified universities, labs, and incubators to join official discussions.",
        guideStep5Title = "5. Publish to the community",
        guideStep5Body = "Share photos, video links, and hashtags so peers and mentors discover your work.",
        guideStartNow = "Open"
    )
}
