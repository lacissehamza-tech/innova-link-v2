package com.example.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
interface AppStrings {
    val brandName: String
    val brandTagline: String
    val splashSubtitle: String
    // Navigation
    val navHome: String
    val navExplore: String
    val navPublish: String
    val navMessages: String
    val navProfile: String
    // Auth
    val authWelcomeTitle: String
    val authWelcomeSubtitle: String
    val authTabLogin: String
    val authTabRegister: String
    val authTabRecovery: String
    val authGoogleSignIn: String
    val authGoogleRegister: String
    val authAccountTypeLabel: String
    val authUniversityLabel: String
    val authSpecializationLabel: String
    val authRecoveryTitle: String
    val authRecoveryDescription: String
    val authRecoveryButton: String
    val authLoading: String
    val authCancelledMsg: String
    val authSecurityBadge: String
    // Profile Types
    val roleStudent: String
    val roleResearcher: String
    val roleDeveloper: String
    val roleEntrepreneur: String
    val roleInvestor: String
    val roleInstitution: String
    // Home
    val homeGreetingPrefix: String
    val homeHeroTitle: String
    val homeHeroSubtitle: String
    val homeQuickVault: String
    val homeQuickVaultSub: String
    val homeQuickAi: String
    val homeQuickAiSub: String
    val homeQuickCampus: String
    val homeQuickCampusSub: String
    val homeStatPosts: String
    val homeStatVault: String
    val homeStatInstitutions: String
    val homeFeedTitle: String
    val homeFilterAll: String
    val homeFilterTrending: String
    val homeLike: String
    val homeComment: String
    val homeShare: String
    val homeAddCommentHint: String
    val homeSendComment: String
    val homeEmptyFeedTitle: String
    val homeEmptyFeedBody: String
    // Explore
    val exploreTitle: String
    val exploreSearchHint: String
    val exploreTabProjects: String
    val exploreTabInnovators: String
    val exploreTabCollaborations: String
    val exploreTabInstitutions: String
    val exploreFollow: String
    val exploreFollowing: String
    val exploreApplyCollab: String
    val exploreAppliedCollab: String
    val exploreNeededRoles: String
    val exploreNeededSkills: String
    val exploreOpportunities: String
    val exploreAnnouncement: String
    val exploreVerified: String
    val exploreUnverified: String
    val explorePending: String
    val exploreEmptyTitle: String
    val exploreEmptyBody: String
    val exploreMessagesDisabled: String
    // Publish & Innovation Protection Vault
    val publishTitle: String
    val publishModeFeed: String
    val publishModeVault: String
    val publishModeCollab: String
    val publishFieldTitle: String
    val publishFieldDescription: String
    val publishFieldCategory: String
    val publishFieldHashtags: String
    val publishAttachImage: String
    val publishAttachDocument: String
    val publishCapturePhoto: String
    val publishSubmitPost: String
    val publishSubmitCollab: String
    val publishNeededRolesHint: String
    val publishNeededSkillsHint: String
    val publishTargetAudience: String
    val publishEnhanceWithAi: String
    // Vault specific
    val vaultHeaderTitle: String
    val vaultHeaderSubtitle: String
    val vaultAccessLevelLabel: String
    val vaultAccessPrivate: String
    val vaultAccessInstitutional: String
    val vaultAccessPublic: String
    val vaultShareWithInstitutions: String
    val vaultDisclaimerText: String
    val vaultDisclaimerAccept: String
    val vaultSubmitButton: String
    val vaultCertificateTitle: String
    val vaultRefLabel: String
    val vaultTimestampLabel: String
    val vaultDigestLabel: String
    val vaultExportReceipt: String
    val vaultLegalNoticeTitle: String
    val vaultLegalNoticeBody: String
    val vaultMySubmissions: String
    val vaultShowAllButton: String
    val vaultShowLessButton: String
    val vaultEmptyTitle: String
    val vaultEmptyBody: String
    // Messages
    val messagesTitle: String
    val messagesNewChat: String
    val messagesPrivateType: String
    val messagesGroupType: String
    val messagesChatTitleHint: String
    val messagesRecipientLabel: String
    val messagesInputHint: String
    val messagesVoiceNote: String
    val messagesRecordingStop: String
    val messagesRecordingActive: String
    val messagesSend: String
    val messagesOnline: String
    val messagesReadReceipt: String
    val messagesEmptyTitle: String
    val messagesEmptyBody: String
    // Profile & Settings
    val profileTitle: String
    val profileEdit: String
    val profileSave: String
    val profileBioLabel: String
    val profileSkillsLabel: String
    val profileInterestsLabel: String
    val profileVerificationTitle: String
    val profileVerificationSubmit: String
    val profileVerificationDocHint: String
    val profileSettingsTitle: String
    val profileLanguageLabel: String
    val profileThemeLabel: String
    val profileThemeSystem: String
    val profileThemeLight: String
    val profileThemeDark: String
    val profilePrivacyPublic: String
    val profilePrivacyMessages: String
    val profilePrivacyAiConsent: String
    val profilePrivacyAnalytics: String
    val profileBiometricLock: String
    val profileBackupSyncTitle: String
    val profileBackupSyncBody: String
    val profileSubscriptionTitle: String
    val profileSubscriptionBody: String
    val profileSignOut: String
    // AI Assistant
    val aiTitle: String
    val aiSubtitle: String
    val aiConsentTitle: String
    val aiConsentBody: String
    val aiConsentAccept: String
    val aiConsentDecline: String
    val aiPromptHint: String
    val aiSelectVaultOptional: String
    val aiActionOrganize: String
    val aiActionImprove: String
    val aiActionMissing: String
    val aiActionCollaborators: String
    val aiActionCategories: String
    val aiActionPresentation: String
    val aiApplyToDraft: String
    val aiStreamingLabel: String
    // General & States
    val loadingText: String
    val retryText: String
    val cancelText: String
    val closeText: String
    val offlineBannerText: String
    val permissionCameraDenied: String
    val permissionMicDenied: String
    val permissionNotificationsGranted: String
    val successSaved: String
    val biometricPromptTitle: String
    val biometricPromptSubtitle: String
    val biometricUnavailable: String
    val seedDemoEcosystem: String
    val notificationsTitle: String
    val notificationsEmpty: String
    val attachImageLabel: String
    val attachDocLabel: String
    val voicePlayLocal: String
    val voiceStopPlay: String
    val voiceLocalOnlyHint: String
    val vaultSaveAccessButton: String
    val noBrowserError: String
    val backText: String
    val offlineReceiptsHint: String
    val uploadingMediaText: String
    val openAttachmentText: String
    val voiceStreamingText: String
    val attachVerificationDocButton: String
    val adminVerificationTitle: String
    val adminVerificationEmpty: String
    val adminApproveButton: String
    val adminRejectButton: String
    val adminReviewNotesHint: String
    val verificationRejectedLabel: String
    val vaultCopyReceiptButton: String
    val vaultCopiedToast: String
    val vaultAntiLeakBadge: String
    val vaultAttachAudio: String
    // 3D Floating Hub Menu
    val hubButtonLabel: String
    val hubOverlayTitle: String
    val hubSwipeHint: String
    val hubOpenDestination: String
    val hubVaultTitle: String
    val hubVaultSubtitle: String
    val hubUniversitiesTitle: String
    val hubUniversitiesSubtitle: String
    val hubIncubatorsTitle: String
    val hubIncubatorsSubtitle: String
    val hubMakersTitle: String
    val hubMakersSubtitle: String
    val hubInvestorsTitle: String
    val hubInvestorsSubtitle: String
    val hubVerificationTitle: String
    val hubVerificationSubtitle: String
    // Vault Attachments Audio + SHA-256 + Approved Viewers
    val vaultRecordVoice: String
    val vaultFileHashLabel: String
    val vaultHashingInProgress: String
    val vaultPlayAudioAttachment: String
    val vaultStopAudioAttachment: String
    val vaultReviewersTitle: String
    val vaultReviewersHint: String
    val vaultReviewersEmpty: String
    val vaultAddReviewerUidHint: String
    val vaultAddReviewerButton: String
    val vaultRemoveReviewer: String
    // Live Audio / Video Calls
    val callAudioButton: String
    val callVideoButton: String
    val callRingingLabel: String
    val callActiveLabel: String
    val callJoinRoomButton: String
    val callEndButton: String
    val callJitsiSubtitle: String
    val permissionCallDenied: String
    // Subscription Plans (FREE / PRO / INSTITUTIONAL)
    val subscriptionViewPlansButton: String
    val subscriptionSheetTitle: String
    val subscriptionCurrentBadge: String
    val subscriptionFreeTitle: String
    val subscriptionFreeDesc: String
    val subscriptionProTitle: String
    val subscriptionProDesc: String
    val subscriptionInstTitle: String
    val subscriptionInstDesc: String
    val subscriptionBillingMonthly: String
    val subscriptionBillingAnnual: String
    val subscriptionInstNameHint: String
    val subscriptionNotesHint: String
    val subscriptionRequestUpgradeButton: String
    val subscriptionPendingBadge: String
    val subscriptionApprovedBadge: String
    val subscriptionRejectedBadge: String
    val adminSubscriptionQueueTitle: String
    val adminSubscriptionEmpty: String
    // Guest Preview, Protect CTA, Hub Extensions, Post Edit/Delete, Policies, Permissions, Delete Account
    val authGuestPreviewButton: String
    val guestPreviewBanner: String
    val guestExitPreviewButton: String
    val guestCloudRequiresSignIn: String
    val authBiometricUnlockButton: String
    val protectInnovationButton: String
    val protectInnovationSubtitle: String
    val hubFeedTitle: String
    val hubFeedSubtitle: String
    val hubMessagesTitle: String
    val hubMessagesSubtitle: String
    val hubAiTitle: String
    val hubAiSubtitle: String
    val postEditAction: String
    val postDeleteAction: String
    val postEditSheetTitle: String
    val postDeleteConfirmTitle: String
    val postDeleteConfirmBody: String
    val notificationsMarkAllRead: String
    val notificationsFcmActiveBadge: String
    val settingsPoliciesTitle: String
    val settingsPoliciesSubtitle: String
    val settingsPoliciesPrivacyBody: String
    val settingsPoliciesTermsBody: String
    val settingsPermissionsTitle: String
    val permissionCameraLabel: String
    val permissionMicLabel: String
    val permissionNotifLabel: String
    val permissionGrantedStatus: String
    val permissionNeedsActionStatus: String
    val permissionOpenAppSettings: String
    val profileDeleteAccount: String
    val profileDeleteConfirmTitle: String
    val profileDeleteConfirmBody: String
    val profileDeleteConfirmAction: String
    val profileReauthRequired: String
}

object ArabicStrings : AppStrings {
    override val brandName = "INNOVA LINK"
    override val brandTagline = "منصة الابتكار الأكاديمي والتكنولوجي"
    override val splashSubtitle = "ربط العقول المبدعة بالجامعات والمؤسسات"
    override val navHome = "الرئيسية"
    override val navExplore = "استكشاف"
    override val navPublish = "نشر"
    override val navMessages = "الرسائل"
    override val navProfile = "حسابي"
    override val authWelcomeTitle = "مرحباً بك في INNOVA LINK"
    override val authWelcomeSubtitle = "البيئة الرقمية المتكاملة للطلبة والباحثين والحاضنات في الجزائر والعالم"
    override val authTabLogin = "تسجيل الدخول"
    override val authTabRegister = "حساب جديد"
    override val authTabRecovery = "استرداد الحساب"
    override val authGoogleSignIn = "المتابعة عبر Google"
    override val authGoogleRegister = "إنشاء حساب عبر Google"
    override val authAccountTypeLabel = "نوع الملف الشخصي"
    override val authUniversityLabel = "الجامعة أو المؤسسة"
    override val authSpecializationLabel = "التخصص الأكاديمي أو التقني"
    override val authRecoveryTitle = "حماية واسترداد الحساب"
    override val authRecoveryDescription = "تعتمد المنصة على مصادقة Google الآمنة ومفاتيح التحقق لحماية حسابك. لاستعادة كلمة المرور أو تأمين الدخول، استخدم مركز استرداد حساب Google الرسمي."
    override val authRecoveryButton = "فتح استرداد حساب Google"
    override val authLoading = "جاري التحقق الآمن..."
    override val authCancelledMsg = "تم إلغاء تسجيل الدخول. اختر حساباً للمتابعة."
    override val authSecurityBadge = "مصادقة مشفرة • App Check"
    override val roleStudent = "طالب"
    override val roleResearcher = "باحث"
    override val roleDeveloper = "مطور"
    override val roleEntrepreneur = "رائد أعمال"
    override val roleInvestor = "مستثمر"
    override val roleInstitution = "مؤسسة"
    override val homeGreetingPrefix = "أهلاً،"
    override val homeHeroTitle = "حَوِّل فكرتك إلى أثر حقيقي"
    override val homeHeroSubtitle = "وثّق مشاريعك بالبصمة الزمنية، تواصل مع الجامعات، واستفد من المساعد الذكي."
    override val homeQuickVault = "خزنة الابتكار"
    override val homeQuickVaultSub = "توثيق SHA-256"
    override val homeQuickAi = "المساعد الذكي"
    override val homeQuickAiSub = "تحليل وعروض"
    override val homeQuickCampus = "فضاء الجامعات"
    override val homeQuickCampusSub = "خنشلة والعالم"
    override val homeStatPosts = "مشاريع نشطة"
    override val homeStatVault = "في الخزنة"
    override val homeStatInstitutions = "مؤسسات شريكة"
    override val homeFeedTitle = "نبض مجتمع الابتكار"
    override val homeFilterAll = "الكل"
    override val homeFilterTrending = "الرائجة"
    override val homeLike = "إعجاب"
    override val homeComment = "تعليق"
    override val homeShare = "مشاركة"
    override val homeAddCommentHint = "أضف تعليقاً بناءً..."
    override val homeSendComment = "إرسال"
    override val homeEmptyFeedTitle = "لا توجد منشورات بعد"
    override val homeEmptyFeedBody = "كن أول من يشارك مشروعاً مبتكراً أو تحديثاً بحثياً مع المجتمع."
    override val exploreTitle = "استكشف المنظومة"
    override val exploreSearchHint = "ابحث بالاسم، الجامعة، التخصص أو المجال..."
    override val exploreTabProjects = "المشاريع"
    override val exploreTabInnovators = "المبتكرون"
    override val exploreTabCollaborations = "التعاون"
    override val exploreTabInstitutions = "المؤسسات"
    override val exploreFollow = "متابعة"
    override val exploreFollowing = "متابَع"
    override val exploreApplyCollab = "طلب انضمام"
    override val exploreAppliedCollab = "تم إرسال الطلب"
    override val exploreNeededRoles = "الأدوار المطلوبة"
    override val exploreNeededSkills = "المهارات المطلوبة"
    override val exploreOpportunities = "الفرص والبرامج"
    override val exploreAnnouncement = "إعلان رسمي"
    override val exploreVerified = "موثّق"
    override val exploreUnverified = "غير موثّق"
    override val explorePending = "قيد المراجعة"
    override val exploreEmptyTitle = "لا توجد نتائج مطابقة"
    override val exploreEmptyBody = "جرّب تغيير كلمات البحث أو تصفية التصنيفات."
    override val exploreMessagesDisabled = "هذا المستخدم أوقف استقبال رسائل التعاون الخاصة."
    override val publishTitle = "استوديو الابتكار والنشر"
    override val publishModeFeed = "منشور مجتمعي"
    override val publishModeVault = "توثيق في الخزنة"
    override val publishModeCollab = "طلب تعاون"
    override val publishFieldTitle = "عنوان المشروع أو المنشور"
    override val publishFieldDescription = "الوصف التفصيلي والمشكلة والحل المقترح"
    override val publishFieldCategory = "المجال / التصنيف"
    override val publishFieldHashtags = "الوسوم (مفصولة بمسافة مثل #الجزائر #AI)"
    override val publishAttachImage = "إرفاق صورة"
    override val publishAttachDocument = "إرفاق وثيقة"
    override val publishCapturePhoto = "التقاط صورة"
    override val publishSubmitPost = "نشر في المجتمع"
    override val publishSubmitCollab = "نشر طلب التعاون"
    override val publishNeededRolesHint = "الأدوار المطلوبة (مطور، باحث، مصمم)"
    override val publishNeededSkillsHint = "المهارات التقنية (Kotlin، ذكاء اصطناعي، IoT)"
    override val publishTargetAudience = "الفئة المستهدفة"
    override val publishEnhanceWithAi = "تحسين وتنظيم بالذكاء الاصطناعي"
    override val vaultHeaderTitle = "نظام حماية الابتكار والتوثيق الزمني"
    override val vaultHeaderSubtitle = "سجّل مشروعك واحصل على رقم مرجعي فريد وبصمة رقمية SHA-256 ووصل إيداع."
    override val vaultAccessLevelLabel = "مستوى الوصول والمشاركة"
    override val vaultAccessPrivate = "خاص بي فقط"
    override val vaultAccessInstitutional = "الجامعات والحاضنات المختارة"
    override val vaultAccessPublic = "عام للمجتمع"
    override val vaultShareWithInstitutions = "المشاركة مع المؤسسات"
    override val vaultDisclaimerText = "أقرّ أن التوثيق الزمني ووصل التسجيل يثبتان تاريخ الإيداع الرقمي داخل المنصة ولا يُعدّان براءة اختراع أو حماية قانونية مضمونة للملكية الفكرية."
    override val vaultDisclaimerAccept = "أوافق على هذا التنبيه التوضيحي"
    override val vaultSubmitButton = "إصدار شهادة الإيداع الرقمية"
    override val vaultCertificateTitle = "شهادة تسجيل رقمي للابتكار"
    override val vaultRefLabel = "الرقم المرجعي"
    override val vaultTimestampLabel = "تاريخ ووقت الإيداع"
    override val vaultDigestLabel = "البصمة الرقمية SHA-256"
    override val vaultExportReceipt = "تصدير ومشاركة الوصل"
    override val vaultLegalNoticeTitle = "تنبيه قانوني مهم"
    override val vaultLegalNoticeBody = "يُثبت هذا الوصل والبصمة الزمنية تاريخ تسجيل البيانات في منصة INNOVA LINK فقط، ولا يغني عن إجراءات تسجيل الملكية الفكرية لدى الهيئات الوطنية المختصة (مثل المعهد الوطني الجزائري للملكية الصناعية INAPI)."
    override val vaultMySubmissions = "سجل إيداعاتي السابقة"
    override val vaultShowAllButton = "عرض كل الإيداعات"
    override val vaultShowLessButton = "إظهار عدد أقل"
    override val vaultEmptyTitle = "خزنة الابتكار فارغة"
    override val vaultEmptyBody = "سجّل أول فكرة مشروع لتحصل على رقم مرجعي وبصمة زمنية قابلة للتصدير."
    override val messagesTitle = "المحادثات والتواصل"
    override val messagesNewChat = "محادثة جديدة"
    override val messagesPrivateType = "محادثة خاصة"
    override val messagesGroupType = "مجموعة عمل"
    override val messagesChatTitleHint = "عنوان المحادثة أو الفريق"
    override val messagesRecipientLabel = "اختر مبتكراً للتواصل"
    override val messagesInputHint = "اكتب رسالتك هنا..."
    override val messagesVoiceNote = "رسالة صوتية"
    override val messagesRecordingStop = "إيقاف وإرفاق التسجيل"
    override val messagesRecordingActive = "جاري تسجيل رسالة صوتية..."
    override val messagesSend = "إرسال"
    override val messagesOnline = "متصل عبر السحابة"
    override val messagesReadReceipt = "تمت القراءة"
    override val messagesEmptyTitle = "لا توجد محادثات حالياً"
    override val messagesEmptyBody = "ابدأ محادثة خاصة أو جماعية مع باحثين ومطورين وحاضنات الأعمال."
    override val profileTitle = "الملف الشخصي والإعدادات"
    override val profileEdit = "تعديل الملف"
    override val profileSave = "حفظ التغييرات"
    override val profileBioLabel = "السيرة المهنية والعلمية"
    override val profileSkillsLabel = "المهارات (مفصولة بفاصلة)"
    override val profileInterestsLabel = "الاهتمامات البحثية"
    override val profileVerificationTitle = "توثيق الحساب الأكاديمي"
    override val profileVerificationSubmit = "إرسال طلب التوثيق"
    override val profileVerificationDocHint = "اسم الوثيقة الداعمة (بطاقة طالب / قرار بحث)"
    override val profileSettingsTitle = "الإعدادات والخصوصية والأمان"
    override val profileLanguageLabel = "لغة التطبيق"
    override val profileThemeLabel = "المظهر"
    override val profileThemeSystem = "النظام"
    override val profileThemeLight = "فاتح"
    override val profileThemeDark = "داكن"
    override val profilePrivacyPublic = "إظهار ملفي في شبكة المبتكرين"
    override val profilePrivacyMessages = "السماح باستقبال رسائل التعاون"
    override val profilePrivacyAiConsent = "الموافقة الصريحة على تحليل الذكاء الاصطناعي"
    override val profilePrivacyAnalytics = "تحليلات الأداء المجهولة (احترام الخصوصية)"
    override val profileBiometricLock = "قفل بصمة الإصبع / القياسات الحيوية"
    override val profileBackupSyncTitle = "المزامنة والنسخ الاحتياطي"
    override val profileBackupSyncBody = "حسابك متزامن مع Cloud Firestore مع حفظ وصولات الابتكار محلياً عبر Room."
    override val profileSubscriptionTitle = "الباقات والميزات المستقبلية"
    override val profileSubscriptionBody = "الخطة الحالية: المجانية للمبتكرين • باقات Pro والمؤسسات البحثية."
    override val profileSignOut = "تسجيل الخروج"
    override val aiTitle = "مساعد INNOVA AI"
    override val aiSubtitle = "تنظيم الأفكار، تحسين الوصف، اقتراح المتعاونين وبناء العروض"
    override val aiConsentTitle = "موافقة الخصوصية قبل استخدام الذكاء الاصطناعي"
    override val aiConsentBody = "لضمان حماية مشاريعك الخاصة، لن يتم إرسال أي نص أو وصف مشروع إلى خدمة Gemini عبر Firebase AI Logic إلا بموافقتك الصريحة. يمكنك إلغاء هذا الإذن في أي وقت من الإعدادات."
    override val aiConsentAccept = "أوافق وأفعّل المساعد الذكي"
    override val aiConsentDecline = "إلغاء (إبقاء البيانات خاصة)"
    override val aiPromptHint = "اكتب فكرتك المبدئية أو الصق مسودة المشروع..."
    override val aiSelectVaultOptional = "اختياري: تضمين مشروع من الخزنة بعد موافقتك"
    override val aiActionOrganize = "تنظيم الفكرة"
    override val aiActionImprove = "تحسين الوصف"
    override val aiActionMissing = "كشف النواقص"
    override val aiActionCollaborators = "اقتراح متعاونين"
    override val aiActionCategories = "تصنيف الابتكار"
    override val aiActionPresentation = "إعداد عرض تقديمي"
    override val aiApplyToDraft = "نسخ النتيجة إلى مسودة النشر"
    override val aiStreamingLabel = "يولّد المساعد التحليل مباشرة..."
    override val loadingText = "جاري التحميل..."
    override val retryText = "إعادة المحاولة"
    override val cancelText = "إلغاء"
    override val closeText = "إغلاق"
    override val offlineBannerText = "لا يوجد اتصال بالشبكة — عرض النسخة المحلية المخزنة"
    override val permissionCameraDenied = "إذن الكاميرا مرفوض. يمكنك تفعيله من إعدادات النظام لالتقاط صور المشاريع."
    override val permissionMicDenied = "إذن الميكروفون مطلوب لتسجيل الرسائل الصوتية."
    override val permissionNotificationsGranted = "تم تفعيل إشعارات المنصة بنجاح."
    override val successSaved = "تم الحفظ والمزامنة بنجاح."
    override val biometricPromptTitle = "تأمين INNOVA LINK"
    override val biometricPromptSubtitle = "تحقق من هويتك للوصول إلى خزنة الابتكار"
    override val biometricUnavailable = "المصادقة البيومترية غير مفعلة على هذا الجهاز."
    override val seedDemoEcosystem = "تحميل بيانات المنظومة الجامعية (خنشلة)"
    override val notificationsTitle = "الإشعارات"
    override val notificationsEmpty = "لا توجد إشعارات بعد"
    override val attachImageLabel = "📷 صورة مرفقة"
    override val attachDocLabel = "📄 وثيقة مرفقة"
    override val voicePlayLocal = "تشغيل"
    override val voiceStopPlay = "إيقاف"
    override val voiceLocalOnlyHint = "ملف الصوت محفوظ محلياً على جهاز المرسل فقط (مشاركة السحابة تتطلب Firebase Storage)."
    override val vaultSaveAccessButton = "تحديث صلاحية الوصول"
    override val noBrowserError = "لا يوجد تطبيق متصفح متاح لفتح هذا الرابط."
    override val backText = "رجوع"
    override val offlineReceiptsHint = "وصولات محلية محفوظة (Room)"
    override val uploadingMediaText = "جاري الرفع إلى السحابة..."
    override val openAttachmentText = "فتح المرفق"
    override val voiceStreamingText = "تشغيل الصوت السحابي"
    override val attachVerificationDocButton = "إرفاق مستند الإثبات (صورة / PDF)"
    override val adminVerificationTitle = "مراجعة طلبات التوثيق (المشرف)"
    override val adminVerificationEmpty = "لا توجد طلبات توثيق معلقة"
    override val adminApproveButton = "اعتماد الشارة"
    override val adminRejectButton = "رفض الطلب"
    override val adminReviewNotesHint = "ملاحظات المراجعة (اختياري)"
    override val verificationRejectedLabel = "مرفوض — يرجى إعادة الإرسال"
    override val vaultCopyReceiptButton = "نسخ الرمز المرجعي وبصمة SHA-256"
    override val vaultCopiedToast = "تم نسخ الرمز المرجعي والبصمة الرقمية"
    override val vaultAntiLeakBadge = "حماية ضد التسريب مفعّلة (حظر لقطات الشاشة والتسجيل)"
    override val vaultAttachAudio = "إرفاق صوت (.m4a)"
    override val hubButtonLabel = "مركز 3D"
    override val hubOverlayTitle = "مركز التنقل ثلاثي الأبعاد"
    override val hubSwipeHint = "اسحب يميناً أو يساراً لتدوير العجلة"
    override val hubOpenDestination = "فتح القسم"
    override val hubVaultTitle = "خزنة الابتكار"
    override val hubVaultSubtitle = "توثيق المشاريع وبصمة SHA-256 الزمنية"
    override val hubUniversitiesTitle = "فضاء الجامعات"
    override val hubUniversitiesSubtitle = "مخابر البحث والقرار 1275 في الجزائر"
    override val hubIncubatorsTitle = "حاضنات الأعمال"
    override val hubIncubatorsSubtitle = "برامج الاحتضان ومرافقة المشاريع الناشئة"
    override val hubMakersTitle = "صنّاع التكنولوجيا"
    override val hubMakersSubtitle = "طلبات التعاون وتشكيل الفرق التقنية"
    override val hubInvestorsTitle = "المستثمرون والخبراء"
    override val hubInvestorsSubtitle = "تصفح المبتكرين الموثقين وشركاء التمويل"
    override val hubVerificationTitle = "التوثيق والأمان"
    override val hubVerificationSubtitle = "طلب الشارة الموثقة وإعدادات الخصوصية"
    override val vaultRecordVoice = "تسجيل صوت (.m4a)"
    override val vaultFileHashLabel = "SHA-256"
    override val vaultHashingInProgress = "جاري حساب البصمة الرقمية..."
    override val vaultPlayAudioAttachment = "تشغيل المرفق الصوتي"
    override val vaultStopAudioAttachment = "إيقاف الصوت"
    override val vaultReviewersTitle = "المراجعون المصرّح لهم (approved_viewers)"
    override val vaultReviewersHint = "امنح أو اسحب صلاحية القراءة السرية لمراجعين محددين من الجامعات أو المستثمرين."
    override val vaultReviewersEmpty = "لم يتم إضافة مراجعين مصرح لهم بعد."
    override val vaultAddReviewerUidHint = "معرّف المراجع (UID) أو اختر من القائمة"
    override val vaultAddReviewerButton = "إضافة مراجع"
    override val vaultRemoveReviewer = "إزالة الصلاحية"
    override val callAudioButton = "مكالمة صوتية"
    override val callVideoButton = "مكالمة فيديو"
    override val callRingingLabel = "مكالمة جارية — في انتظار الانضمام"
    override val callActiveLabel = "غرفة WebRTC / Jitsi نشطة"
    override val callJoinRoomButton = "دخول الغرفة المباشرة (Jitsi)"
    override val callEndButton = "إنهاء المكالمة"
    override val callJitsiSubtitle = "غرفة اتصال مشفرة بالصوت والفيديو عبر WebRTC"
    override val permissionCallDenied = "يرجى منح إذن الميكروفون والكاميرا لبدء المكالمة المباشرة."
    override val subscriptionViewPlansButton = "عرض الباقات وترقية الحساب"
    override val subscriptionSheetTitle = "باقات العضوية والترقية"
    override val subscriptionCurrentBadge = "الباقة الحالية"
    override val subscriptionFreeTitle = "FREE • مبتكر مجاني"
    override val subscriptionFreeDesc = "توثيق 5 مشاريع في الخزنة، مجتمع الابتكار، طلبات التعاون، وحفظ الوصولات محلياً."
    override val subscriptionProTitle = "PRO • باحث ومؤسس"
    override val subscriptionProDesc = "إيداعات غير محدودة في الخزنة، تحليلات Gemini AI المتقدمة، مكالمات WebRTC، وإدارة المراجعين."
    override val subscriptionInstTitle = "INSTITUTIONAL • الجامعات والحاضنات"
    override val subscriptionInstDesc = "فضاء مؤسسي للقرار 1275، مراجعة متعددة الأطراف للخزنة، وشارة اعتماد مؤسسية."
    override val subscriptionBillingMonthly = "شهري"
    override val subscriptionBillingAnnual = "سنوي"
    override val subscriptionInstNameHint = "اسم الجامعة أو الحاضنة (اختياري)"
    override val subscriptionNotesHint = "ملاحظات الترقية (اختياري)"
    override val subscriptionRequestUpgradeButton = "إرسال طلب الترقية"
    override val subscriptionPendingBadge = "طلب الترقية قيد المراجعة"
    override val subscriptionApprovedBadge = "تمت الموافقة على الباقة"
    override val subscriptionRejectedBadge = "تم رفض الطلب — أعد التقديم"
    override val adminSubscriptionQueueTitle = "طلبات ترقية الاشتراك (المشرف)"
    override val adminSubscriptionEmpty = "لا توجد طلبات ترقية معلقة"
    override val authGuestPreviewButton = "الدخول السريع كضيف (معاينة)"
    override val guestPreviewBanner = "وضع المعاينة المحلية (بدون اتصال سحابي)"
    override val guestExitPreviewButton = "تسجيل الدخول عبر Google"
    override val guestCloudRequiresSignIn = "ميزة محلية في وضع المعاينة — سجّل الدخول عبر Google للمزامنة السحابية."
    override val authBiometricUnlockButton = "فتح القفل بالبصمة للدخول"
    override val protectInnovationButton = "حماية ابتكاري"
    override val protectInnovationSubtitle = "إيداع فوري في الخزنة ببصمة SHA-256 وشهادة رسمية"
    override val hubFeedTitle = "الخلاصة والمجتمع"
    override val hubFeedSubtitle = "مشاريع، منشورات تفاعلية، إعجابات وتعليقات"
    override val hubMessagesTitle = "الرسائل والمكالمات"
    override val hubMessagesSubtitle = "دردشة، ملفات، رسائل صوتية ومكالمات Jitsi"
    override val hubAiTitle = "مساعد INNOVA AI"
    override val hubAiSubtitle = "تحليل الأفكار وصياغة العروض بالذكاء الاصطناعي"
    override val postEditAction = "تعديل المنشور"
    override val postDeleteAction = "حذف المنشور"
    override val postEditSheetTitle = "تعديل المنشور"
    override val postDeleteConfirmTitle = "حذف المنشور؟"
    override val postDeleteConfirmBody = "سيتم حذف هذا المنشور نهائياً من الخلاصة."
    override val notificationsMarkAllRead = "تعليم الكل كمقروء"
    override val notificationsFcmActiveBadge = "إشعارات FCM السحابية + Room مفعّلة"
    override val settingsPoliciesTitle = "السياسات والشروط والخصوصية"
    override val settingsPoliciesSubtitle = "سياسة الخصوصية، شروط الاستخدام، ونطاق التوثيق القانوني"
    override val settingsPoliciesPrivacyBody = "تلتزم منصة INNOVA LINK بحماية بيانات الباحثين والطلبة والمؤسسات. تُعالج بيانات الحساب وفق قواعد عزل الصلاحيات الصفرية في Firestore، ولا يُرسل أي محتوى من الخزنة إلى الذكاء الاصطناعي إلا بموافقتك الصريحة."
    override val settingsPoliciesTermsBody = "تمنح بصمة SHA-256 والختم الزمني دليلاً رقمياً على تاريخ الإيداع داخل المنصة فقط، ولا تُعد بديلاً عن إجراءات تسجيل الملكية الصناعية الرسمية لدى INAPI أو WIPO."
    override val settingsPermissionsTitle = "إدارة أذونات الجهاز"
    override val permissionCameraLabel = "الكاميرا (صور المشاريع والفيديو)"
    override val permissionMicLabel = "الميكروفون (الصوتيات .m4a والمكالمات)"
    override val permissionNotifLabel = "الإشعارات الفورية (FCM)"
    override val permissionGrantedStatus = "مفعّل"
    override val permissionNeedsActionStatus = "غير مفعّل"
    override val permissionOpenAppSettings = "إعدادات أذونات النظام"
    override val profileDeleteAccount = "حذف الحساب نهائياً"
    override val profileDeleteConfirmTitle = "تأكيد حذف الحساب"
    override val profileDeleteConfirmBody = "سيتم حذف ملفك الشخصي وطلبات التوثيق والاشتراك ورموز الإشعارات نهائياً. تبقى سجلات الخزنة المؤرخة مقفلة لأغراض التدقيق."
    override val profileDeleteConfirmAction = "حذف نهائي"
    override val profileReauthRequired = "يرجى إعادة تسجيل الدخول عبر Google قبل حذف الحساب لأسباب أمنية."
}

object FrenchStrings : AppStrings {
    override val brandName = "INNOVA LINK"
    override val brandTagline = "Plateforme d'Innovation Académique & Technologique"
    override val splashSubtitle = "Connecter les innovateurs aux universités et institutions"
    override val navHome = "Accueil"
    override val navExplore = "Explorer"
    override val navPublish = "Publier"
    override val navMessages = "Messages"
    override val navProfile = "Profil"
    override val authWelcomeTitle = "Bienvenue sur INNOVA LINK"
    override val authWelcomeSubtitle = "L'écosystème natif reliant étudiants, chercheurs, incubateurs et entreprises en Algérie et à l'international."
    override val authTabLogin = "Connexion"
    override val authTabRegister = "Inscription"
    override val authTabRecovery = "Récupération"
    override val authGoogleSignIn = "Continuer avec Google"
    override val authGoogleRegister = "Créer un compte avec Google"
    override val authAccountTypeLabel = "Type de profil"
    override val authUniversityLabel = "Université ou institution"
    override val authSpecializationLabel = "Spécialité académique ou technique"
    override val authRecoveryTitle = "Sécurité & Récupération du compte"
    override val authRecoveryDescription = "L'authentification s'effectue exclusivement via Google Sign-In sécurisé. Pour réinitialiser votre mot de passe ou gérer vos clés d'accès, utilisez le centre officiel de récupération Google."
    override val authRecoveryButton = "Ouvrir la récupération Google"
    override val authLoading = "Vérification sécurisée..."
    override val authCancelledMsg = "Connexion annulée. Sélectionnez un compte pour continuer."
    override val authSecurityBadge = "Authentification chiffrée • App Check"
    override val roleStudent = "Étudiant"
    override val roleResearcher = "Chercheur"
    override val roleDeveloper = "Développeur"
    override val roleEntrepreneur = "Entrepreneur"
    override val roleInvestor = "Investisseur"
    override val roleInstitution = "Institution"
    override val homeGreetingPrefix = "Bonjour,"
    override val homeHeroTitle = "Transformez vos idées en impact"
    override val homeHeroSubtitle = "Horodatez vos innovations, collaborez avec les universités et affinez vos projets avec l'IA."
    override val homeQuickVault = "Coffre Innovation"
    override val homeQuickVaultSub = "Preuve SHA-256"
    override val homeQuickAi = "Assistant IA"
    override val homeQuickAiSub = "Pitch & structure"
    override val homeQuickCampus = "Universités"
    override val homeQuickCampusSub = "Khenchela & monde"
    override val homeStatPosts = "Projets actifs"
    override val homeStatVault = "Dans le coffre"
    override val homeStatInstitutions = "Institutions"
    override val homeFeedTitle = "Actualités de l'innovation"
    override val homeFilterAll = "Tout"
    override val homeFilterTrending = "Tendances"
    override val homeLike = "J'aime"
    override val homeComment = "Commenter"
    override val homeShare = "Partager"
    override val homeAddCommentHint = "Ajouter un commentaire constructif..."
    override val homeSendComment = "Envoyer"
    override val homeEmptyFeedTitle = "Aucune publication pour l'instant"
    override val homeEmptyFeedBody = "Soyez le premier à partager un projet ou une avancée scientifique."
    override val exploreTitle = "Explorer l'écosystème"
    override val exploreSearchHint = "Rechercher par nom, université, spécialité..."
    override val exploreTabProjects = "Projets"
    override val exploreTabInnovators = "Innovateurs"
    override val exploreTabCollaborations = "Collaboration"
    override val exploreTabInstitutions = "Institutions"
    override val exploreFollow = "Suivre"
    override val exploreFollowing = "Abonné"
    override val exploreApplyCollab = "Demander à collaborer"
    override val exploreAppliedCollab = "Demande envoyée"
    override val exploreNeededRoles = "Rôles recherchés"
    override val exploreNeededSkills = "Compétences requises"
    override val exploreOpportunities = "Opportunités & Programmes"
    override val exploreAnnouncement = "Annonce officielle"
    override val exploreVerified = "Vérifié"
    override val exploreUnverified = "Non vérifié"
    override val explorePending = "En vérification"
    override val exploreEmptyTitle = "Aucun résultat trouvé"
    override val exploreEmptyBody = "Essayez d'autres mots-clés ou modifiez les filtres."
    override val exploreMessagesDisabled = "Cet utilisateur a désactivé les messages de collaboration."
    override val publishTitle = "Studio d'Innovation"
    override val publishModeFeed = "Publication"
    override val publishModeVault = "Coffre Protection"
    override val publishModeCollab = "Collaboration"
    override val publishFieldTitle = "Titre du projet ou de la publication"
    override val publishFieldDescription = "Description détaillée, problématique et solution"
    override val publishFieldCategory = "Catégorie / Domaine"
    override val publishFieldHashtags = "Hashtags (ex: #Algerie #Khenchela #IA)"
    override val publishAttachImage = "Joindre image"
    override val publishAttachDocument = "Joindre document"
    override val publishCapturePhoto = "Prendre photo"
    override val publishSubmitPost = "Publier dans le fil"
    override val publishSubmitCollab = "Publier l'offre de collaboration"
    override val publishNeededRolesHint = "Rôles recherchés (ex: Développeur, Chercheur)"
    override val publishNeededSkillsHint = "Compétences (ex: Kotlin, IA, IoT)"
    override val publishTargetAudience = "Public cible"
    override val publishEnhanceWithAi = "Structurer avec l'Assistant IA"
    override val vaultHeaderTitle = "Système de Protection & Horodatage"
    override val vaultHeaderSubtitle = "Enregistrez votre idée avec numéro de référence unique, empreinte SHA-256 et reçu exportable."
    override val vaultAccessLevelLabel = "Contrôle d'accès"
    override val vaultAccessPrivate = "Privé (moi uniquement)"
    override val vaultAccessInstitutional = "Universités & incubateurs sélectionnés"
    override val vaultAccessPublic = "Public"
    override val vaultShareWithInstitutions = "Partager avec les institutions"
    override val vaultDisclaimerText = "Je comprends que l'horodatage et le reçu d'enregistrement attestent uniquement la date de dépôt sur la plateforme et ne constituent pas une protection juridique garantie de propriété intellectuelle."
    override val vaultDisclaimerAccept = "J'accepte cette notice explicative"
    override val vaultSubmitButton = "Générer le certificat numérique"
    override val vaultCertificateTitle = "Certificat Numérique d'Enregistrement"
    override val vaultRefLabel = "Référence unique"
    override val vaultTimestampLabel = "Horodatage de dépôt"
    override val vaultDigestLabel = "Empreinte SHA-256"
    override val vaultExportReceipt = "Exporter le reçu"
    override val vaultLegalNoticeTitle = "Mention légale importante"
    override val vaultLegalNoticeBody = "Ce certificat horodaté atteste l'antériorité technique du dépôt dans INNOVA LINK mais ne remplace pas un brevet ou un dépôt légal auprès des organismes officiels (INAPI / OMPI)."
    override val vaultMySubmissions = "Mes dépôts précédents"
    override val vaultShowAllButton = "Afficher tous les dépôts"
    override val vaultShowLessButton = "Afficher moins"
    override val vaultEmptyTitle = "Coffre d'innovation vide"
    override val vaultEmptyBody = "Enregistrez votre premier projet pour générer un reçu numérique horodaté."
    override val messagesTitle = "Messagerie & Équipes"
    override val messagesNewChat = "Nouvelle discussion"
    override val messagesPrivateType = "Privé"
    override val messagesGroupType = "Groupe"
    override val messagesChatTitleHint = "Nom de la discussion ou du groupe"
    override val messagesRecipientLabel = "Choisir un innovateur"
    override val messagesInputHint = "Écrivez votre message..."
    override val messagesVoiceNote = "Message vocal"
    override val messagesRecordingStop = "Arrêter et joindre"
    override val messagesRecordingActive = "Enregistrement vocal en cours..."
    override val messagesSend = "Envoyer"
    override val messagesOnline = "Synchronisé en temps réel"
    override val messagesReadReceipt = "Lu"
    override val messagesEmptyTitle = "Aucune conversation"
    override val messagesEmptyBody = "Démarrez une discussion privée ou de groupe avec des innovateurs et incubateurs."
    override val profileTitle = "Profil & Paramètres"
    override val profileEdit = "Modifier le profil"
    override val profileSave = "Enregistrer"
    override val profileBioLabel = "Biographie académique et professionnelle"
    override val profileSkillsLabel = "Compétences (séparées par virgule)"
    override val profileInterestsLabel = "Centres d'intérêt"
    override val profileVerificationTitle = "Vérification du compte"
    override val profileVerificationSubmit = "Soumettre la vérification"
    override val profileVerificationDocHint = "Document justificatif (Carte étudiant / Attestation)"
    override val profileSettingsTitle = "Paramètres, Confidentialité & Sécurité"
    override val profileLanguageLabel = "Langue de l'application"
    override val profileThemeLabel = "Thème visuel"
    override val profileThemeSystem = "Système"
    override val profileThemeLight = "Clair"
    override val profileThemeDark = "Sombre"
    override val profilePrivacyPublic = "Profil visible dans le réseau"
    override val profilePrivacyMessages = "Autoriser les messages de collaboration"
    override val profilePrivacyAiConsent = "Consentement explicite pour l'Assistant IA"
    override val profilePrivacyAnalytics = "Statistiques anonymisées respectueuses"
    override val profileBiometricLock = "Verrouillage biométrique du coffre"
    override val profileBackupSyncTitle = "Sauvegarde & Synchronisation"
    override val profileBackupSyncBody = "Synchronisé via Cloud Firestore avec cache local sécurisé Room pour vos reçus."
    override val profileSubscriptionTitle = "Abonnements & Offres futures"
    override val profileSubscriptionBody = "Offre actuelle : Gratuit Innovateur • Bientôt : Pro & Institutions."
    override val profileSignOut = "Se déconnecter"
    override val aiTitle = "Assistant INNOVA AI"
    override val aiSubtitle = "Structurer, améliorer, détecter les manques et préparer vos présentations"
    override val aiConsentTitle = "Consentement de confidentialité IA"
    override val aiConsentBody = "Aucune donnée privée de vos projets n'est envoyée aux services Gemini (Firebase AI Logic) sans votre accord explicite. Vous pouvez révoquer cet accès à tout moment dans les paramètres."
    override val aiConsentAccept = "Accepter et activer l'IA"
    override val aiConsentDecline = "Refuser (garder privé)"
    override val aiPromptHint = "Décrivez votre idée ou collez votre brouillon..."
    override val aiSelectVaultOptional = "Optionnel : analyser un projet du coffre avec votre accord"
    override val aiActionOrganize = "Organiser l'idée"
    override val aiActionImprove = "Améliorer le texte"
    override val aiActionMissing = "Sections manquantes"
    override val aiActionCollaborators = "Suggérer collaborateurs"
    override val aiActionCategories = "Catégories clés"
    override val aiActionPresentation = "Préparer un pitch"
    override val aiApplyToDraft = "Copier vers le studio de publication"
    override val aiStreamingLabel = "Génération en direct..."
    override val loadingText = "Chargement..."
    override val retryText = "Réessayer"
    override val cancelText = "Annuler"
    override val closeText = "Fermer"
    override val offlineBannerText = "Mode hors ligne — affichage du cache local"
    override val permissionCameraDenied = "Permission caméra refusée. Activez-la dans les paramètres système."
    override val permissionMicDenied = "Permission microphone requise pour les messages vocaux."
    override val permissionNotificationsGranted = "Notifications activées."
    override val successSaved = "Enregistré et synchronisé."
    override val biometricPromptTitle = "Sécurité INNOVA LINK"
    override val biometricPromptSubtitle = "Authentifiez-vous pour accéder au coffre d'innovation"
    override val biometricUnavailable = "Biométrie non configurée sur cet appareil."
    override val seedDemoEcosystem = "Charger l'écosystème universitaire (Khenchela)"
    override val notificationsTitle = "Notifications"
    override val notificationsEmpty = "Aucune notification pour le moment"
    override val attachImageLabel = "📷 Image jointe"
    override val attachDocLabel = "📄 Document joint"
    override val voicePlayLocal = "Écouter"
    override val voiceStopPlay = "Arrêter"
    override val voiceLocalOnlyHint = "Audio stocké localement sur l'appareil source (Firebase Storage requis pour la lecture distante)."
    override val vaultSaveAccessButton = "Mettre à jour l'accès"
    override val noBrowserError = "Aucun navigateur disponible pour ouvrir ce lien."
    override val backText = "Retour"
    override val offlineReceiptsHint = "Reçus enregistrés localement (Room)"
    override val uploadingMediaText = "Téléversement vers le cloud..."
    override val openAttachmentText = "Ouvrir la pièce jointe"
    override val voiceStreamingText = "Écouter l'audio cloud"
    override val attachVerificationDocButton = "Joindre un justificatif (Image / PDF)"
    override val adminVerificationTitle = "Validation des comptes (Admin)"
    override val adminVerificationEmpty = "Aucune demande en attente"
    override val adminApproveButton = "Approuver le badge"
    override val adminRejectButton = "Refuser"
    override val adminReviewNotesHint = "Notes de révision (optionnel)"
    override val verificationRejectedLabel = "Refusé — soumettre à nouveau"
    override val vaultCopyReceiptButton = "Copier référence & SHA-256"
    override val vaultCopiedToast = "Référence et empreinte SHA-256 copiées"
    override val vaultAntiLeakBadge = "Protection anti-fuite active (captures d'écran bloquées)"
    override val vaultAttachAudio = "Joindre audio (.m4a)"
    override val hubButtonLabel = "Hub 3D"
    override val hubOverlayTitle = "Carrousel d'Innovation 3D"
    override val hubSwipeHint = "Glissez horizontalement pour faire pivoter"
    override val hubOpenDestination = "Ouvrir l'espace"
    override val hubVaultTitle = "Coffre Innovation"
    override val hubVaultSubtitle = "Preuve d'antériorité et empreinte SHA-256"
    override val hubUniversitiesTitle = "Espace Universités"
    override val hubUniversitiesSubtitle = "Laboratoires et écosystème universitaire"
    override val hubIncubatorsTitle = "Incubateurs & Labs"
    override val hubIncubatorsSubtitle = "Programmes d'incubation et mentorat startup"
    override val hubMakersTitle = "Créateurs Tech"
    override val hubMakersSubtitle = "Équipes techniques et appels à collaboration"
    override val hubInvestorsTitle = "Investisseurs & Réseau"
    override val hubInvestorsSubtitle = "Profils vérifiés et partenaires stratégiques"
    override val hubVerificationTitle = "Vérification & Sécurité"
    override val hubVerificationSubtitle = "Badge vérifié, confidentialité et paramètres"
    override val vaultRecordVoice = "Enregistrer (.m4a)"
    override val vaultFileHashLabel = "SHA-256"
    override val vaultHashingInProgress = "Calcul de l'empreinte..."
    override val vaultPlayAudioAttachment = "Lire l'audio"
    override val vaultStopAudioAttachment = "Arrêter"
    override val vaultReviewersTitle = "Réviseurs autorisés (approved_viewers)"
    override val vaultReviewersHint = "Accordez ou révoquez l'accès confidentiel en lecture à des réviseurs spécifiques."
    override val vaultReviewersEmpty = "Aucun réviseur autorisé pour le moment."
    override val vaultAddReviewerUidHint = "UID du réviseur ou choix rapide"
    override val vaultAddReviewerButton = "Autoriser"
    override val vaultRemoveReviewer = "Révoquer"
    override val callAudioButton = "Appel audio"
    override val callVideoButton = "Appel vidéo"
    override val callRingingLabel = "Appel en cours — En attente"
    override val callActiveLabel = "Salle WebRTC / Jitsi active"
    override val callJoinRoomButton = "Rejoindre la salle (Jitsi)"
    override val callEndButton = "Raccrocher"
    override val callJitsiSubtitle = "Appel audio/vidéo chiffré en direct via WebRTC"
    override val permissionCallDenied = "Les permissions micro et caméra sont requises pour les appels en direct."
    override val subscriptionViewPlansButton = "Voir les offres & mettre à niveau"
    override val subscriptionSheetTitle = "Offres & Mise à niveau"
    override val subscriptionCurrentBadge = "Offre active"
    override val subscriptionFreeTitle = "FREE • Innovateur"
    override val subscriptionFreeDesc = "5 dépôts Coffre, fil communautaire, appels à collaboration et reçus hors ligne Room."
    override val subscriptionProTitle = "PRO • Chercheur & Fondateur"
    override val subscriptionProDesc = "Dépôts Coffre illimités, assistant Gemini AI prioritaire, appels WebRTC et gestion des réviseurs."
    override val subscriptionInstTitle = "INSTITUTIONAL • Universités & Incubateurs"
    override val subscriptionInstDesc = "Espace cohorte Décision 1275, revue multi-experts du Coffre et badge institutionnel."
    override val subscriptionBillingMonthly = "Mensuel"
    override val subscriptionBillingAnnual = "Annuel"
    override val subscriptionInstNameHint = "Université ou incubateur (optionnel)"
    override val subscriptionNotesHint = "Notes pour la demande (optionnel)"
    override val subscriptionRequestUpgradeButton = "Demander la mise à niveau"
    override val subscriptionPendingBadge = "Demande en attente de validation"
    override val subscriptionApprovedBadge = "Mise à niveau approuvée"
    override val subscriptionRejectedBadge = "Refusée — soumettre à nouveau"
    override val adminSubscriptionQueueTitle = "Demandes d'abonnement (Admin)"
    override val adminSubscriptionEmpty = "Aucune demande de mise à niveau"
    override val authGuestPreviewButton = "Accès rapide Invité (Aperçu)"
    override val guestPreviewBanner = "Mode Aperçu local (hors ligne Firebase)"
    override val guestExitPreviewButton = "Connexion Google"
    override val guestCloudRequiresSignIn = "Mode Aperçu local — connectez-vous avec Google pour synchroniser."
    override val authBiometricUnlockButton = "Déverrouiller par biométrie"
    override val protectInnovationButton = "Protéger mon innovation"
    override val protectInnovationSubtitle = "Dépôt immédiat dans le Coffre SHA-256 & certificat"
    override val hubFeedTitle = "Fil & Communauté"
    override val hubFeedSubtitle = "Publications, mentions J'aime, commentaires et partage"
    override val hubMessagesTitle = "Messages & Appels"
    override val hubMessagesSubtitle = "Discussions, médias, notes vocales .m4a et appels Jitsi"
    override val hubAiTitle = "Assistant INNOVA AI"
    override val hubAiSubtitle = "Analyse d'idées et structuration de pitch par IA"
    override val postEditAction = "Modifier"
    override val postDeleteAction = "Supprimer"
    override val postEditSheetTitle = "Modifier la publication"
    override val postDeleteConfirmTitle = "Supprimer la publication ?"
    override val postDeleteConfirmBody = "Cette publication sera définitivement supprimée du fil."
    override val notificationsMarkAllRead = "Tout marquer comme lu"
    override val notificationsFcmActiveBadge = "Notifications Cloud FCM + Room actives"
    override val settingsPoliciesTitle = "Politiques, Confidentialité & Conditions"
    override val settingsPoliciesSubtitle = "Politique de confidentialité, conditions et portée juridique"
    override val settingsPoliciesPrivacyBody = "INNOVA LINK protège les données des chercheurs et étudiants selon une isolation zéro-confiance Firestore. Aucune donnée du Coffre n'est envoyée à l'IA sans consentement explicite."
    override val settingsPoliciesTermsBody = "L'empreinte SHA-256 et l'horodatage attestent uniquement la date de dépôt sur la plateforme et ne remplacent pas un brevet officiel auprès de l'INAPI ou de l'OMPI."
    override val settingsPermissionsTitle = "Gestion des permissions"
    override val permissionCameraLabel = "Caméra (photos & appels vidéo)"
    override val permissionMicLabel = "Microphone (audio .m4a & appels)"
    override val permissionNotifLabel = "Notifications (FCM)"
    override val permissionGrantedStatus = "Accordée"
    override val permissionNeedsActionStatus = "Requise"
    override val permissionOpenAppSettings = "Paramètres système de l'app"
    override val profileDeleteAccount = "Supprimer le compte"
    override val profileDeleteConfirmTitle = "Supprimer définitivement le compte ?"
    override val profileDeleteConfirmBody = "Votre profil, demandes de vérification, abonnements et jetons seront supprimés. Les preuves horodatées du Coffre restent archivées."
    override val profileDeleteConfirmAction = "Supprimer"
    override val profileReauthRequired = "Veuillez vous reconnecter avec Google avant de supprimer votre compte."
}

object EnglishStrings : AppStrings {
    override val brandName = "INNOVA LINK"
    override val brandTagline = "Academic & Technological Innovation Network"
    override val splashSubtitle = "Connecting innovators with universities and institutions"
    override val navHome = "Home"
    override val navExplore = "Explore"
    override val navPublish = "Publish"
    override val navMessages = "Messages"
    override val navProfile = "Profile"
    override val authWelcomeTitle = "Welcome to INNOVA LINK"
    override val authWelcomeSubtitle = "The native innovation ecosystem uniting students, researchers, incubators, and industry across Algeria and globally."
    override val authTabLogin = "Sign In"
    override val authTabRegister = "Register"
    override val authTabRecovery = "Recovery"
    override val authGoogleSignIn = "Continue with Google"
    override val authGoogleRegister = "Create Account with Google"
    override val authAccountTypeLabel = "Profile Type"
    override val authUniversityLabel = "University or Institution"
    override val authSpecializationLabel = "Academic or Technical Specialization"
    override val authRecoveryTitle = "Account Security & Recovery"
    override val authRecoveryDescription = "INNOVA LINK uses Google Sign-In and hardware-backed Credential Manager for secure access. To recover your password or manage passkeys, use the official Google Account Recovery portal."
    override val authRecoveryButton = "Open Google Account Recovery"
    override val authLoading = "Verifying session..."
    override val authCancelledMsg = "Sign-in cancelled. Select an account to continue."
    override val authSecurityBadge = "Encrypted Auth • App Check"
    override val roleStudent = "Student"
    override val roleResearcher = "Researcher"
    override val roleDeveloper = "Developer"
    override val roleEntrepreneur = "Entrepreneur"
    override val roleInvestor = "Investor"
    override val roleInstitution = "Institution"
    override val homeGreetingPrefix = "Hello,"
    override val homeHeroTitle = "Turn Bold Ideas Into Impact"
    override val homeHeroSubtitle = "Timestamp your concepts, connect with universities, and refine pitches with AI."
    override val homeQuickVault = "Innovation Vault"
    override val homeQuickVaultSub = "SHA-256 Stamp"
    override val homeQuickAi = "AI Assistant"
    override val homeQuickAiSub = "Pitch & Refine"
    override val homeQuickCampus = "Universities"
    override val homeQuickCampusSub = "Khenchela & Global"
    override val homeStatPosts = "Live Projects"
    override val homeStatVault = "Vault Secured"
    override val homeStatInstitutions = "Institutions"
    override val homeFeedTitle = "Innovation Community Feed"
    override val homeFilterAll = "All"
    override val homeFilterTrending = "Trending"
    override val homeLike = "Like"
    override val homeComment = "Comment"
    override val homeShare = "Share"
    override val homeAddCommentHint = "Add constructive feedback..."
    override val homeSendComment = "Post"
    override val homeEmptyFeedTitle = "No Community Posts Yet"
    override val homeEmptyFeedBody = "Be the first to share a breakthrough project or research update."
    override val exploreTitle = "Explore Ecosystem"
    override val exploreSearchHint = "Search by name, university, specialty, field..."
    override val exploreTabProjects = "Projects"
    override val exploreTabInnovators = "Innovators"
    override val exploreTabCollaborations = "Collaborate"
    override val exploreTabInstitutions = "Institutions"
    override val exploreFollow = "Follow"
    override val exploreFollowing = "Following"
    override val exploreApplyCollab = "Request Collaboration"
    override val exploreAppliedCollab = "Request Sent"
    override val exploreNeededRoles = "Needed Roles"
    override val exploreNeededSkills = "Required Skills"
    override val exploreOpportunities = "Opportunities & Programs"
    override val exploreAnnouncement = "Official Announcement"
    override val exploreVerified = "Verified"
    override val exploreUnverified = "Unverified"
    override val explorePending = "Pending Review"
    override val exploreEmptyTitle = "No Matching Results"
    override val exploreEmptyBody = "Try adjusting your search query or category filter."
    override val exploreMessagesDisabled = "This user has disabled collaboration messages."
    override val publishTitle = "Innovation & Publish Studio"
    override val publishModeFeed = "Community Post"
    override val publishModeVault = "Vault Protection"
    override val publishModeCollab = "Collaboration Call"
    override val publishFieldTitle = "Project or Post Title"
    override val publishFieldDescription = "Detailed description, problem statement & solution"
    override val publishFieldCategory = "Category / Field"
    override val publishFieldHashtags = "Hashtags (e.g. #Algeria #Khenchela #AI)"
    override val publishAttachImage = "Attach Image"
    override val publishAttachDocument = "Attach Document"
    override val publishCapturePhoto = "Take Photo"
    override val publishSubmitPost = "Publish to Feed"
    override val publishSubmitCollab = "Publish Collaboration Call"
    override val publishNeededRolesHint = "Needed roles (e.g. Developer, Researcher)"
    override val publishNeededSkillsHint = "Required skills (e.g. Kotlin, AI, IoT)"
    override val publishTargetAudience = "Target Audience"
    override val publishEnhanceWithAi = "Organize & Polish with AI"
    override val vaultHeaderTitle = "Innovation Protection & Timestamp Vault"
    override val vaultHeaderSubtitle = "Register ideas with a unique reference number, SHA-256 digest, and exportable receipt."
    override val vaultAccessLevelLabel = "Access Control"
    override val vaultAccessPrivate = "Private (Only Me)"
    override val vaultAccessInstitutional = "Selected Universities & Incubators"
    override val vaultAccessPublic = "Public Showcase"
    override val vaultShareWithInstitutions = "Share with Institutions"
    override val vaultDisclaimerText = "I understand that timestamping and registration receipts only record submission timing on this platform and do not constitute guaranteed legal intellectual-property protection."
    override val vaultDisclaimerAccept = "I acknowledge this legal disclaimer"
    override val vaultSubmitButton = "Issue Digital Registration Certificate"
    override val vaultCertificateTitle = "Digital Innovation Registration Certificate"
    override val vaultRefLabel = "Reference Code"
    override val vaultTimestampLabel = "Submission Timestamp"
    override val vaultDigestLabel = "SHA-256 Integrity Digest"
    override val vaultExportReceipt = "Export & Share Receipt"
    override val vaultLegalNoticeTitle = "Important Legal Notice"
    override val vaultLegalNoticeBody = "A timestamp or registration receipt records platform submission metadata only and is not guaranteed legal intellectual-property protection or a substitute for formal patent/IP filing (e.g., INAPI / WIPO)."
    override val vaultMySubmissions = "Previous Vault Submissions"
    override val vaultShowAllButton = "Show all submissions"
    override val vaultShowLessButton = "Show fewer"
    override val vaultEmptyTitle = "Your Vault Is Empty"
    override val vaultEmptyBody = "Register an innovative idea to generate a timestamped certificate and exportable receipt."
    override val messagesTitle = "Messages & Teams"
    override val messagesNewChat = "New Conversation"
    override val messagesPrivateType = "Private"
    override val messagesGroupType = "Group"
    override val messagesChatTitleHint = "Conversation or team title"
    override val messagesRecipientLabel = "Select Innovator"
    override val messagesInputHint = "Write a message..."
    override val messagesVoiceNote = "Voice Note"
    override val messagesRecordingStop = "Stop & Attach Voice"
    override val messagesRecordingActive = "Recording voice note..."
    override val messagesSend = "Send"
    override val messagesOnline = "Real-time Cloud Sync"
    override val messagesReadReceipt = "Read"
    override val messagesEmptyTitle = "No Conversations Yet"
    override val messagesEmptyBody = "Start a private or group conversation with researchers, developers, or incubators."
    override val profileTitle = "Profile & Settings"
    override val profileEdit = "Edit Profile"
    override val profileSave = "Save Changes"
    override val profileBioLabel = "Biography"
    override val profileSkillsLabel = "Skills (comma separated)"
    override val profileInterestsLabel = "Research & Innovation Interests"
    override val profileVerificationTitle = "Account Verification"
    override val profileVerificationSubmit = "Submit Verification Request"
    override val profileVerificationDocHint = "Credential label (Student ID / Lab Affiliation)"
    override val profileSettingsTitle = "Settings, Privacy & Security"
    override val profileLanguageLabel = "App Language"
    override val profileThemeLabel = "Appearance"
    override val profileThemeSystem = "System"
    override val profileThemeLight = "Light"
    override val profileThemeDark = "Dark"
    override val profilePrivacyPublic = "Discoverable in Innovator Network"
    override val profilePrivacyMessages = "Allow Collaboration Messages"
    override val profilePrivacyAiConsent = "Explicit AI Processing Consent"
    override val profilePrivacyAnalytics = "Privacy-Preserving Usage Analytics"
    override val profileBiometricLock = "Biometric Vault Lock"
    override val profileBackupSyncTitle = "Backup & Synchronization"
    override val profileBackupSyncBody = "Synced with Cloud Firestore and backed up locally via Room for offline receipt access."
    override val profileSubscriptionTitle = "Future Plans & Premium Tiers"
    override val profileSubscriptionBody = "Current Plan: Free Innovator • Coming Soon: Pro Researcher & Institutional Tiers."
    override val profileSignOut = "Sign Out"
    override val aiTitle = "INNOVA AI Assistant"
    override val aiSubtitle = "Organize ideas, refine descriptions, find gaps, and build presentations"
    override val aiConsentTitle = "Explicit AI Privacy Consent"
    override val aiConsentBody = "Private project data is never sent to Gemini AI services (Firebase AI Logic) without your explicit consent. You can revoke consent anytime in Profile Settings."
    override val aiConsentAccept = "Consent & Enable AI Assistant"
    override val aiConsentDecline = "Decline (Keep Data Private)"
    override val aiPromptHint = "Describe your raw idea or paste a project draft..."
    override val aiSelectVaultOptional = "Optional: include a Vault project with your consent"
    override val aiActionOrganize = "Organize Idea"
    override val aiActionImprove = "Improve Description"
    override val aiActionMissing = "Missing Sections"
    override val aiActionCollaborators = "Suggest Collaborators"
    override val aiActionCategories = "Find Categories"
    override val aiActionPresentation = "Prepare Pitch"
    override val aiApplyToDraft = "Apply to Publish Draft"
    override val aiStreamingLabel = "Streaming live analysis..."
    override val loadingText = "Loading..."
    override val retryText = "Retry"
    override val cancelText = "Cancel"
    override val closeText = "Close"
    override val offlineBannerText = "Offline — showing locally cached data"
    override val permissionCameraDenied = "Camera permission denied. Enable it in system settings to capture project photos."
    override val permissionMicDenied = "Microphone permission is required to record voice messages."
    override val permissionNotificationsGranted = "Notifications enabled."
    override val successSaved = "Saved and synced."
    override val biometricPromptTitle = "Unlock INNOVA LINK"
    override val biometricPromptSubtitle = "Verify your identity to access the Innovation Vault"
    override val biometricUnavailable = "Biometric authentication is not configured on this device."
    override val seedDemoEcosystem = "Load University Ecosystem (Khenchela)"
    override val notificationsTitle = "Notifications"
    override val notificationsEmpty = "No notifications yet"
    override val attachImageLabel = "📷 Image attachment"
    override val attachDocLabel = "📄 Document attachment"
    override val voicePlayLocal = "Play"
    override val voiceStopPlay = "Stop"
    override val voiceLocalOnlyHint = "Audio saved locally on the sender's device (Firebase Storage is required for cloud audio playback)."
    override val vaultSaveAccessButton = "Update Access Control"
    override val noBrowserError = "No browser app available to open this link."
    override val backText = "Back"
    override val offlineReceiptsHint = "Locally cached receipts (Room)"
    override val uploadingMediaText = "Uploading to cloud storage..."
    override val openAttachmentText = "Open attachment"
    override val voiceStreamingText = "Play cloud voice note"
    override val attachVerificationDocButton = "Attach Proof Document (Image / PDF)"
    override val adminVerificationTitle = "Admin Verification Queue"
    override val adminVerificationEmpty = "No pending verification requests"
    override val adminApproveButton = "Approve Badge"
    override val adminRejectButton = "Reject"
    override val adminReviewNotesHint = "Review notes (optional)"
    override val verificationRejectedLabel = "Rejected — Resubmit"
    override val vaultCopyReceiptButton = "Copy Reference & SHA-256"
    override val vaultCopiedToast = "Reference code & SHA-256 copied"
    override val vaultAntiLeakBadge = "Anti-leak screen shield active (screenshots & recording blocked)"
    override val vaultAttachAudio = "Attach Audio (.m4a)"
    override val hubButtonLabel = "3D Hub"
    override val hubOverlayTitle = "3D Innovation Hub"
    override val hubSwipeHint = "Swipe left or right to spin the wheel"
    override val hubOpenDestination = "Open Space"
    override val hubVaultTitle = "Innovation Vault"
    override val hubVaultSubtitle = "SHA-256 prior-art proof & protected receipts"
    override val hubUniversitiesTitle = "Universities Space"
    override val hubUniversitiesSubtitle = "Academic labs, Decision 1275 & campus hubs"
    override val hubIncubatorsTitle = "Incubators & Labs"
    override val hubIncubatorsSubtitle = "Startup cohorts, mentoring & seed programs"
    override val hubMakersTitle = "Tech Makers"
    override val hubMakersSubtitle = "Build cross-campus engineering teams"
    override val hubInvestorsTitle = "Investors & Innovators"
    override val hubInvestorsSubtitle = "Verified founders, researchers & backers"
    override val hubVerificationTitle = "Verification & Trust"
    override val hubVerificationSubtitle = "Academic badge review & security vault lock"
    override val vaultRecordVoice = "Record (.m4a)"
    override val vaultFileHashLabel = "SHA-256"
    override val vaultHashingInProgress = "Computing digest..."
    override val vaultPlayAudioAttachment = "Play Audio"
    override val vaultStopAudioAttachment = "Stop Audio"
    override val vaultReviewersTitle = "Approved Reviewers (approved_viewers)"
    override val vaultReviewersHint = "Grant or revoke confidential read access for specific university or investor reviewers."
    override val vaultReviewersEmpty = "No approved reviewers assigned yet."
    override val vaultAddReviewerUidHint = "Reviewer UID or pick profile"
    override val vaultAddReviewerButton = "Grant Access"
    override val vaultRemoveReviewer = "Revoke"
    override val callAudioButton = "Audio Call"
    override val callVideoButton = "Video Call"
    override val callRingingLabel = "Live Call — Ringing"
    override val callActiveLabel = "Live WebRTC / Jitsi Room"
    override val callJoinRoomButton = "Join Live Room (Jitsi)"
    override val callEndButton = "End Call"
    override val callJitsiSubtitle = "Encrypted live WebRTC audio & video meeting room"
    override val permissionCallDenied = "Microphone and Camera permissions are required for live calls."
    override val subscriptionViewPlansButton = "View Plans & Upgrade Account"
    override val subscriptionSheetTitle = "Membership Tiers & Upgrade"
    override val subscriptionCurrentBadge = "Active Plan"
    override val subscriptionFreeTitle = "FREE • Innovator"
    override val subscriptionFreeDesc = "Up to 5 Vault deposits, Community Feed, Collaborations, and offline Room receipts."
    override val subscriptionProTitle = "PRO • Researcher & Founder"
    override val subscriptionProDesc = "Unlimited Proof-of-Prior-Art deposits, priority Gemini AI tools, live WebRTC rooms, and reviewer access."
    override val subscriptionInstTitle = "INSTITUTIONAL • Universities & Incubators"
    override val subscriptionInstDesc = "Decision 1275 cohort space, multi-reviewer Vault audit workflows, and institutional badge."
    override val subscriptionBillingMonthly = "Monthly"
    override val subscriptionBillingAnnual = "Annual"
    override val subscriptionInstNameHint = "University or incubator (optional)"
    override val subscriptionNotesHint = "Upgrade notes (optional)"
    override val subscriptionRequestUpgradeButton = "Request Upgrade"
    override val subscriptionPendingBadge = "Upgrade Request Pending"
    override val subscriptionApprovedBadge = "Plan Upgrade Approved"
    override val subscriptionRejectedBadge = "Rejected — Resubmit"
    override val adminSubscriptionQueueTitle = "Subscription Requests (Admin)"
    override val adminSubscriptionEmpty = "No pending subscription upgrades"
    override val authGuestPreviewButton = "Quick Guest Preview"
    override val guestPreviewBanner = "Local Preview Mode (Offline / No Firebase)"
    override val guestExitPreviewButton = "Sign in with Google"
    override val guestCloudRequiresSignIn = "Local Preview Mode — sign in with Google to sync to the cloud."
    override val authBiometricUnlockButton = "Unlock with Biometrics"
    override val protectInnovationButton = "Protect My Innovation"
    override val protectInnovationSubtitle = "Instant Vault deposit with SHA-256 fingerprint & receipt"
    override val hubFeedTitle = "Community Feed"
    override val hubFeedSubtitle = "Projects, live posts, likes, comments & sharing"
    override val hubMessagesTitle = "Messages & Calls"
    override val hubMessagesSubtitle = "Chat, media, .m4a voice notes & Jitsi live rooms"
    override val hubAiTitle = "INNOVA AI Assistant"
    override val hubAiSubtitle = "Idea structuring, gap analysis & pitch drafting"
    override val postEditAction = "Edit Post"
    override val postDeleteAction = "Delete Post"
    override val postEditSheetTitle = "Edit Post"
    override val postDeleteConfirmTitle = "Delete Post?"
    override val postDeleteConfirmBody = "This post will be permanently removed from the feed."
    override val notificationsMarkAllRead = "Mark all read"
    override val notificationsFcmActiveBadge = "Cloud FCM + Local Room Notifications Active"
    override val settingsPoliciesTitle = "Policies, Privacy & Terms"
    override val settingsPoliciesSubtitle = "Privacy policy, terms of use & legal timestamp notice"
    override val settingsPoliciesPrivacyBody = "INNOVA LINK safeguards academic and startup records with strict zero-trust Firestore rules. Vault content is never sent to AI without explicit user consent."
    override val settingsPoliciesTermsBody = "SHA-256 digests and server timestamps record digital deposit timing inside INNOVA LINK only and do not substitute formal IP filings with INAPI or WIPO."
    override val settingsPermissionsTitle = "Device Permissions Manager"
    override val permissionCameraLabel = "Camera (photos & video calls)"
    override val permissionMicLabel = "Microphone (.m4a audio & live calls)"
    override val permissionNotifLabel = "Push Notifications (FCM)"
    override val permissionGrantedStatus = "Granted"
    override val permissionNeedsActionStatus = "Required"
    override val permissionOpenAppSettings = "Open System App Settings"
    override val profileDeleteAccount = "Delete Account Permanently"
    override val profileDeleteConfirmTitle = "Confirm Account Deletion"
    override val profileDeleteConfirmBody = "Your profile, verification requests, subscription records, and notification tokens will be permanently deleted. Immutable Vault audit entries remain locked."
    override val profileDeleteConfirmAction = "Delete Forever"
    override val profileReauthRequired = "Please sign in again with Google before deleting your account."
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.AR -> ArabicStrings
    AppLanguage.FR -> FrenchStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }
