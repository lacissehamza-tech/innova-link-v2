package com.example.core.i18n

import com.example.data.model.InstitutionType
import com.example.data.model.MentorshipStatus
import com.example.data.model.PartnershipStatus

data class Phase3Strings(
    // Explore Search & Filters (University, Specialization, Domain)
    val filterUniversityLabel: String,
    val filterAllUniversities: String,
    val filterSpecializationLabel: String,
    val filterAllSpecializations: String,
    val filterDomainLabel: String,
    val filterAllDomains: String,
    val filterInstitutionTypeLabel: String,
    val filterAllTypes: String,
    val filterClearAll: String,

    // Institution Partnership & Incubator Readiness
    val partnershipListed: String,
    val partnershipInDiscussion: String,
    val partnershipOfficial: String,
    val partnershipNoticeInDiscussion: String,
    val incubatorProgramLabel: String,
    val supportedDomainsLabel: String,
    val contactEmailLabel: String,
    val mentorshipAvailableBadge: String,
    val instTypeUniversity: String,
    val instTypeIncubator: String,
    val instTypeLab: String,
    val instTypeCompany: String,
    val instTypeGovernment: String,

    // Mentorship Requests & Status Tracking
    val mentorshipSectionTitle: String,
    val mentorshipRequestButton: String,
    val mentorshipProjectTitleLabel: String,
    val mentorshipDomainLabel: String,
    val mentorshipUniversityLabel: String,
    val mentorshipSpecializationLabel: String,
    val mentorshipSummaryLabel: String,
    val mentorshipSubmitButton: String,
    val mentorshipSubmittedSuccess: String,
    val mentorshipEmptyMyRequests: String,
    val mentorshipMyRequestsTitle: String,
    val mentorshipReviewTitle: String,
    val mentorshipCancelButton: String,
    val mentorshipCancelledMsg: String,
    val mentorshipMarkUnderReview: String,
    val mentorshipAcceptButton: String,
    val mentorshipDeclineButton: String,
    val mentorshipReviewerNotesLabel: String,
    val mentorshipStatusPending: String,
    val mentorshipStatusUnderReview: String,
    val mentorshipStatusAccepted: String,
    val mentorshipStatusDeclined: String,

    // Prominent Vault Legal Disclaimer
    val vaultLegalWarningTitle: String,
    val vaultLegalWarningBody: String
)

fun phase3StringsFor(language: AppLanguage): Phase3Strings = when (language) {
    AppLanguage.AR -> Phase3Strings(
        filterUniversityLabel = "الجامعة",
        filterAllUniversities = "كل الجامعات",
        filterSpecializationLabel = "التخصص",
        filterAllSpecializations = "كل التخصصات",
        filterDomainLabel = "المجال",
        filterAllDomains = "كل المجالات",
        filterInstitutionTypeLabel = "نوع المؤسسة",
        filterAllTypes = "الكل",
        filterClearAll = "مسح الفلاتر",

        partnershipListed = "مدرجة بالدليل",
        partnershipInDiscussion = "شراكة قيد الإعداد",
        partnershipOfficial = "شريك رسمي موثّق",
        partnershipNoticeInDiscussion = "بنية شراكة جاهزة للربط المؤسسي مع حاضنة أعمال جامعة عباس لغرور بخنشلة؛ التوثيق الرسمي يُفعَّل فقط بعد المصادقة الإدارية.",
        incubatorProgramLabel = "برنامج الحاضنة",
        supportedDomainsLabel = "المجالات المدعومة",
        contactEmailLabel = "البريد الرسمي",
        mentorshipAvailableBadge = "التوجيه متاح",
        instTypeUniversity = "جامعة",
        instTypeIncubator = "حاضنة أعمال",
        instTypeLab = "مخبر بحث",
        instTypeCompany = "مؤسسة",
        instTypeGovernment = "هيئة وطنية",

        mentorshipSectionTitle = "طلبات التوجيه والمرافقة",
        mentorshipRequestButton = "طلب توجيه من المؤسسة",
        mentorshipProjectTitleLabel = "عنوان المشروع",
        mentorshipDomainLabel = "المجال / القطاع",
        mentorshipUniversityLabel = "الجامعة",
        mentorshipSpecializationLabel = "التخصص",
        mentorshipSummaryLabel = "ملخص المشروع وما تحتاجه من توجيه",
        mentorshipSubmitButton = "إرسال طلب التوجيه",
        mentorshipSubmittedSuccess = "تم إرسال طلب التوجيه بنجاح وحفظه للمتابعة.",
        mentorshipEmptyMyRequests = "لا توجد طلبات توجيه مسجلة لهذه المؤسسة بعد.",
        mentorshipMyRequestsTitle = "تتبع طلباتك",
        mentorshipReviewTitle = "مراجعة طلبات التوجيه الواردة",
        mentorshipCancelButton = "إلغاء الطلب",
        mentorshipCancelledMsg = "تم إلغاء طلب التوجيه.",
        mentorshipMarkUnderReview = "قيد المراجعة",
        mentorshipAcceptButton = "قبول",
        mentorshipDeclineButton = "اعتذار",
        mentorshipReviewerNotesLabel = "ملاحظات المراجع",
        mentorshipStatusPending = "قيد الانتظار",
        mentorshipStatusUnderReview = "قيد المراجعة",
        mentorshipStatusAccepted = "مقبول",
        mentorshipStatusDeclined = "مرفوض",

        vaultLegalWarningTitle = "إخلاء مسؤولية قانونية مهم",
        vaultLegalWarningBody = "تسجيل المشروع وتوليد بصمة SHA-256 والختم الزمني داخل INNOVA VAULT يُعدّ دليلاً تقنياً مساعداً على تاريخ الإيداع فقط، وليس بديلاً عن الحماية القانونية الرسمية أو براءة الاختراع المسجّلة لدى الهيئات المختصة مثل المعهد الوطني الجزائري للملكية الصناعية (INAPI) أو المنظمة العالمية للملكية الفكرية (WIPO)."
    )

    AppLanguage.FR -> Phase3Strings(
        filterUniversityLabel = "Université",
        filterAllUniversities = "Toutes les universités",
        filterSpecializationLabel = "Spécialité",
        filterAllSpecializations = "Toutes spécialités",
        filterDomainLabel = "Domaine",
        filterAllDomains = "Tous domaines",
        filterInstitutionTypeLabel = "Type",
        filterAllTypes = "Tous",
        filterClearAll = "Réinitialiser",

        partnershipListed = "Répertorié",
        partnershipInDiscussion = "Partenariat en préparation",
        partnershipOfficial = "Partenaire officiel vérifié",
        partnershipNoticeInDiscussion = "Structure de partenariat prête pour l'incubateur de l'Université Abbes Laghrour de Khenchela ; le statut officiel n'est activé qu'après validation administrative.",
        incubatorProgramLabel = "Programme d'incubation",
        supportedDomainsLabel = "Domaines accompagnés",
        contactEmailLabel = "Contact",
        mentorshipAvailableBadge = "Mentorat ouvert",
        instTypeUniversity = "Université",
        instTypeIncubator = "Incubateur",
        instTypeLab = "Laboratoire",
        instTypeCompany = "Entreprise",
        instTypeGovernment = "Agence nationale",

        mentorshipSectionTitle = "Demandes de mentorat & suivi",
        mentorshipRequestButton = "Demander un mentorat",
        mentorshipProjectTitleLabel = "Titre du projet",
        mentorshipDomainLabel = "Domaine / Secteur",
        mentorshipUniversityLabel = "Université",
        mentorshipSpecializationLabel = "Spécialité",
        mentorshipSummaryLabel = "Résumé du projet et besoin d'accompagnement",
        mentorshipSubmitButton = "Envoyer la demande",
        mentorshipSubmittedSuccess = "Demande de mentorat envoyée et enregistrée.",
        mentorshipEmptyMyRequests = "Aucune demande de mentorat pour cette institution.",
        mentorshipMyRequestsTitle = "Suivi de vos demandes",
        mentorshipReviewTitle = "Examiner les demandes reçues",
        mentorshipCancelButton = "Annuler",
        mentorshipCancelledMsg = "Demande de mentorat annulée.",
        mentorshipMarkUnderReview = "En examen",
        mentorshipAcceptButton = "Accepter",
        mentorshipDeclineButton = "Refuser",
        mentorshipReviewerNotesLabel = "Notes du responsable",
        mentorshipStatusPending = "En attente",
        mentorshipStatusUnderReview = "En cours d'examen",
        mentorshipStatusAccepted = "Acceptée",
        mentorshipStatusDeclined = "Refusée",

        vaultLegalWarningTitle = "Avertissement juridique important",
        vaultLegalWarningBody = "L'enregistrement, l'empreinte SHA-256 et l'horodatage dans INNOVA VAULT constituent uniquement une preuve technique d'antériorité interne et ne remplacent pas une protection juridique officielle ni un brevet déposé auprès des organismes compétents (INAPI / OMPI)."
    )

    AppLanguage.EN -> Phase3Strings(
        filterUniversityLabel = "University",
        filterAllUniversities = "All Universities",
        filterSpecializationLabel = "Specialization",
        filterAllSpecializations = "All Specializations",
        filterDomainLabel = "Field / Domain",
        filterAllDomains = "All Domains",
        filterInstitutionTypeLabel = "Institution Type",
        filterAllTypes = "All",
        filterClearAll = "Clear Filters",

        partnershipListed = "Directory Listing",
        partnershipInDiscussion = "Partnership in Setup",
        partnershipOfficial = "Verified Official Partner",
        partnershipNoticeInDiscussion = "Partnership structure prepared for the Abbas Laghrour University Business Incubator (Khenchela); official partner status is granted only after administrative verification.",
        incubatorProgramLabel = "Incubator Program",
        supportedDomainsLabel = "Supported Domains",
        contactEmailLabel = "Contact Email",
        mentorshipAvailableBadge = "Mentorship Open",
        instTypeUniversity = "University",
        instTypeIncubator = "Incubator",
        instTypeLab = "Research Lab",
        instTypeCompany = "Company",
        instTypeGovernment = "National Agency",

        mentorshipSectionTitle = "Mentorship Requests & Tracking",
        mentorshipRequestButton = "Request Mentorship",
        mentorshipProjectTitleLabel = "Project Title",
        mentorshipDomainLabel = "Field / Domain",
        mentorshipUniversityLabel = "University",
        mentorshipSpecializationLabel = "Specialization",
        mentorshipSummaryLabel = "Project summary & mentorship needs",
        mentorshipSubmitButton = "Submit Request",
        mentorshipSubmittedSuccess = "Mentorship request submitted and saved for tracking.",
        mentorshipEmptyMyRequests = "No mentorship requests submitted for this institution yet.",
        mentorshipMyRequestsTitle = "Track Your Requests",
        mentorshipReviewTitle = "Review Incoming Requests",
        mentorshipCancelButton = "Cancel Request",
        mentorshipCancelledMsg = "Mentorship request cancelled.",
        mentorshipMarkUnderReview = "Mark Under Review",
        mentorshipAcceptButton = "Accept",
        mentorshipDeclineButton = "Decline",
        mentorshipReviewerNotesLabel = "Reviewer Notes",
        mentorshipStatusPending = "Pending",
        mentorshipStatusUnderReview = "Under Review",
        mentorshipStatusAccepted = "Accepted",
        mentorshipStatusDeclined = "Declined",

        vaultLegalWarningTitle = "Important Legal Disclaimer",
        vaultLegalWarningBody = "Registering a project with SHA-256 hashing and server timestamping in INNOVA VAULT provides technical evidence of deposit timing only. It is NOT a substitute for official legal intellectual-property protection or patent filing with competent authorities (such as INAPI or WIPO)."
    )
}

fun PartnershipStatus.localizedLabel(s: Phase3Strings): String = when (this) {
    PartnershipStatus.LISTED -> s.partnershipListed
    PartnershipStatus.IN_DISCUSSION -> s.partnershipInDiscussion
    PartnershipStatus.OFFICIAL_PARTNER -> s.partnershipOfficial
}

fun MentorshipStatus.localizedLabel(s: Phase3Strings): String = when (this) {
    MentorshipStatus.PENDING -> s.mentorshipStatusPending
    MentorshipStatus.UNDER_REVIEW -> s.mentorshipStatusUnderReview
    MentorshipStatus.ACCEPTED -> s.mentorshipStatusAccepted
    MentorshipStatus.DECLINED -> s.mentorshipStatusDeclined
}

fun InstitutionType.localizedLabel(s: Phase3Strings): String = when (this) {
    InstitutionType.UNIVERSITY -> s.instTypeUniversity
    InstitutionType.INCUBATOR -> s.instTypeIncubator
    InstitutionType.LAB -> s.instTypeLab
    InstitutionType.COMPANY -> s.instTypeCompany
    InstitutionType.GOVERNMENT -> s.instTypeGovernment
}
