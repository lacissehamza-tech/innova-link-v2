package com.example.ui.screens.home

import com.example.core.i18n.AppLanguage

enum class GuideInterestDomain {
    AGRITECH,
    HEALTH,
    EDTECH,
    FINTECH,
    CLEANTECH,
    AI_IOT,
    TOURISM_HERITAGE,
    SMART_CITY
}

enum class GuideAcademicTrack {
    CS_ENG,
    LIFE_SCIENCES,
    ECONOMICS_LAW,
    ENERGY_ENV,
    HUMANITIES
}

enum class GuideReadinessStage {
    NO_IDEA,
    EARLY_IDEA,
    PROTOTYPE
}

data class GuideProjectIdeaSuggestion(
    val id: String,
    val title: String,
    val problem: String,
    val solution: String,
    val targetUsers: String,
    val recommendedDomain: GuideInterestDomain
)

data class GuideOfficialStep(
    val number: String,
    val title: String,
    val authority: String,
    val details: String
)

data class InnovaGuideCopy(
    val title: String,
    val subtitle: String,
    val tabDiscover: String,
    val tabIdeas: String,
    val tabRoadmap: String,
    val tabAlgeriaPath: String,
    val stageQuestion: String,
    val stageNoIdea: String,
    val stageEarlyIdea: String,
    val stagePrototype: String,
    val interestQuestion: String,
    val trackQuestion: String,
    val seeSuggestionsCta: String,
    val ideasNotice: String,
    val selectIdeaLabel: String,
    val selectedIdeaLabel: String,
    val problemLabel: String,
    val solutionLabel: String,
    val usersLabel: String,
    val refineWithAiCta: String,
    val roadmapTitle: String,
    val roadmapProgressPrefix: String,
    val roadmapItems: List<String>,
    val officialTitle: String,
    val officialDisclaimer: String,
    val openIncubatorCta: String,
    val openAllInstitutionsCta: String,
    val openOpportunitiesCta: String,
    val openVaultCta: String,
    val openComposerCta: String,
    val nextStepCta: String,
    val prevStepCta: String
)

fun GuideInterestDomain.label(lang: AppLanguage): String = when (lang) {
    AppLanguage.AR -> when (this) {
        GuideInterestDomain.AGRITECH -> "الزراعة الذكية"
        GuideInterestDomain.HEALTH -> "الصحة والتقنية الطبية"
        GuideInterestDomain.EDTECH -> "التعليم والتكوين"
        GuideInterestDomain.FINTECH -> "المالية والتجارة"
        GuideInterestDomain.CLEANTECH -> "الطاقة والمياه"
        GuideInterestDomain.AI_IOT -> "الذكاء وإنترنت الأشياء"
        GuideInterestDomain.TOURISM_HERITAGE -> "السياحة والتراث"
        GuideInterestDomain.SMART_CITY -> "المدن والخدمات"
    }
    AppLanguage.FR -> when (this) {
        GuideInterestDomain.AGRITECH -> "AgriTech"
        GuideInterestDomain.HEALTH -> "Santé & MedTech"
        GuideInterestDomain.EDTECH -> "EdTech"
        GuideInterestDomain.FINTECH -> "FinTech & Commerce"
        GuideInterestDomain.CLEANTECH -> "Énergie & Eau"
        GuideInterestDomain.AI_IOT -> "IA & IoT"
        GuideInterestDomain.TOURISM_HERITAGE -> "Tourisme & Patrimoine"
        GuideInterestDomain.SMART_CITY -> "Ville intelligente"
    }
    AppLanguage.EN -> when (this) {
        GuideInterestDomain.AGRITECH -> "AgriTech"
        GuideInterestDomain.HEALTH -> "HealthTech"
        GuideInterestDomain.EDTECH -> "EdTech"
        GuideInterestDomain.FINTECH -> "FinTech & Commerce"
        GuideInterestDomain.CLEANTECH -> "CleanTech & Water"
        GuideInterestDomain.AI_IOT -> "AI & IoT"
        GuideInterestDomain.TOURISM_HERITAGE -> "Tourism & Heritage"
        GuideInterestDomain.SMART_CITY -> "Smart City"
    }
}

fun GuideAcademicTrack.label(lang: AppLanguage): String = when (lang) {
    AppLanguage.AR -> when (this) {
        GuideAcademicTrack.CS_ENG -> "إعلام آلي وهندسة"
        GuideAcademicTrack.LIFE_SCIENCES -> "علوم طبيعية وطبية"
        GuideAcademicTrack.ECONOMICS_LAW -> "اقتصاد وحقوق"
        GuideAcademicTrack.ENERGY_ENV -> "طاقة وبيئة"
        GuideAcademicTrack.HUMANITIES -> "آداب وعلوم إنسانية"
    }
    AppLanguage.FR -> when (this) {
        GuideAcademicTrack.CS_ENG -> "Informatique & Ingénierie"
        GuideAcademicTrack.LIFE_SCIENCES -> "Sciences de la vie"
        GuideAcademicTrack.ECONOMICS_LAW -> "Économie & Droit"
        GuideAcademicTrack.ENERGY_ENV -> "Énergie & Environnement"
        GuideAcademicTrack.HUMANITIES -> "Lettres & Sciences humaines"
    }
    AppLanguage.EN -> when (this) {
        GuideAcademicTrack.CS_ENG -> "CS & Engineering"
        GuideAcademicTrack.LIFE_SCIENCES -> "Life & Medical Sciences"
        GuideAcademicTrack.ECONOMICS_LAW -> "Economics & Law"
        GuideAcademicTrack.ENERGY_ENV -> "Energy & Environment"
        GuideAcademicTrack.HUMANITIES -> "Humanities & Social"
    }
}

fun innovaGuideCopyFor(lang: AppLanguage): InnovaGuideCopy = when (lang) {
    AppLanguage.AR -> InnovaGuideCopy(
        title = "مسار INNOVA GUIDE",
        subtitle = "دليل تفاعلي عملي من الصفر حتى الحاضنة والعلامة الرسمية بالجزائر",
        tabDiscover = "اكتشف",
        tabIdeas = "الأفكار",
        tabRoadmap = "الخطة",
        tabAlgeriaPath = "المسار الرسمي",
        stageQuestion = "أين أنت اليوم في رحلتك؟",
        stageNoIdea = "لا أملك فكرة بعد",
        stageEarlyIdea = "لدي فكرة أولية",
        stagePrototype = "لدي نموذج أولي",
        interestQuestion = "اختر مجال الاهتمام الأقرب إليك",
        trackQuestion = "اختر تخصصك أو خلفيتك",
        seeSuggestionsCta = "عرض المجالات والمشكلات المقترحة",
        ideasNotice = "مقترحات إرشادية تساعدك على الانطلاق ويمكنك تعديلها أو تطويرها حسب واقع ولايتك.",
        selectIdeaLabel = "اعتمد هذه الفكرة",
        selectedIdeaLabel = "فكرة مختارة",
        problemLabel = "المشكلة",
        solutionLabel = "اتجاه الحل",
        usersLabel = "الفئة المستهدفة",
        refineWithAiCta = "تطوير الفكرة عبر INNOVA AI",
        roadmapTitle = "قائمة تجهيز ملف المشروع",
        roadmapProgressPrefix = "التقدم:",
        roadmapItems = listOf(
            "صياغة المشكلة بوضوح في جملتين بناءً على حاجة واقعية.",
            "مقابلة 5 إلى 10 مستخدمين محتملين لتأكيد المشكلة.",
            "تحديد أبسط نسخة أولية (MVP) قابلة للتجربة.",
            "إعداد نموذج العمل ومصادر القيمة والاستدامة.",
            "تكوين فريق متكامل عبر قسم فرص التعاون.",
            "توثيق مسودة الملف تقنياً في INNOVA VAULT (دليل أسبقية مساعد فقط)."
        ),
        officialTitle = "خطوات إنشاء مشروع مبتكر وعلامة رسمية في الجزائر",
        officialDisclaimer = "هذه الخطوات تلخيص إرشادي للمسار الرسمي المعمول به في الجزائر، ويُنصح بالتحقق من آخر الشروط عبر البوابة الرسمية startup.dz وحاضنة جامعتك.",
        openIncubatorCta = "حاضنة جامعة عباس لغرور بخنشلة",
        openAllInstitutionsCta = "تصفّح دليل المؤسسات والحاضنات",
        openOpportunitiesCta = "ابحث عن فريق في التعاونات",
        openVaultCta = "افتح خزنة INNOVA VAULT",
        openComposerCta = "انشر مشروعك للمجتمع",
        nextStepCta = "التالي",
        prevStepCta = "السابق"
    )
    AppLanguage.FR -> InnovaGuideCopy(
        title = "Parcours INNOVA GUIDE",
        subtitle = "Guide interactif pratique, de l'idée jusqu'à l'incubateur et au label officiel",
        tabDiscover = "Profil",
        tabIdeas = "Idées",
        tabRoadmap = "Plan",
        tabAlgeriaPath = "Officiel DZ",
        stageQuestion = "Où en êtes-vous aujourd'hui ?",
        stageNoIdea = "Je n'ai pas encore d'idée",
        stageEarlyIdea = "J'ai une idée initiale",
        stagePrototype = "J'ai un prototype",
        interestQuestion = "Choisissez votre domaine d'intérêt",
        trackQuestion = "Choisissez votre spécialité",
        seeSuggestionsCta = "Voir les pistes et problèmes suggérés",
        ideasNotice = "Suggestions d'orientation adaptables aux besoins réels de votre région.",
        selectIdeaLabel = "Choisir cette piste",
        selectedIdeaLabel = "Sélectionnée",
        problemLabel = "Problème",
        solutionLabel = "Piste de solution",
        usersLabel = "Public cible",
        refineWithAiCta = "Affiner avec INNOVA AI",
        roadmapTitle = "Checklist du dossier de projet",
        roadmapProgressPrefix = "Progression :",
        roadmapItems = listOf(
            "Formuler clairement le problème en 2 phrases.",
            "Valider le besoin auprès de 5 à 10 utilisateurs potentiels.",
            "Définir le produit minimum viable (MVP).",
            "Préparer le modèle économique et la proposition de valeur.",
            "Former une équipe complémentaire via Opportunités.",
            "Horodater le brouillon dans INNOVA VAULT (preuve technique interne uniquement)."
        ),
        officialTitle = "Créer un projet innovant & obtenir le label en Algérie",
        officialDisclaimer = "Synthèse indicative du parcours officiel algérien. Vérifiez toujours les conditions à jour sur startup.dz et auprès de votre incubateur universitaire.",
        openIncubatorCta = "Incubateur Univ. Abbes Laghrour (Khenchela)",
        openAllInstitutionsCta = "Ouvrir l'annuaire des institutions",
        openOpportunitiesCta = "Trouver des coéquipiers",
        openVaultCta = "Ouvrir INNOVA VAULT",
        openComposerCta = "Publier mon projet",
        nextStepCta = "Suivant",
        prevStepCta = "Précédent"
    )
    AppLanguage.EN -> InnovaGuideCopy(
        title = "INNOVA GUIDE Pathway",
        subtitle = "Practical interactive roadmap from zero idea to incubator & official Algeria label",
        tabDiscover = "Discover",
        tabIdeas = "Ideas",
        tabRoadmap = "Roadmap",
        tabAlgeriaPath = "Algeria Path",
        stageQuestion = "Where are you right now?",
        stageNoIdea = "No idea yet",
        stageEarlyIdea = "Early idea",
        stagePrototype = "Working prototype",
        interestQuestion = "Pick your primary interest domain",
        trackQuestion = "Pick your study or skill track",
        seeSuggestionsCta = "Show suggested innovation areas",
        ideasNotice = "Guided prompts designed to help you start; adapt them to real local needs.",
        selectIdeaLabel = "Select this track",
        selectedIdeaLabel = "Selected",
        problemLabel = "Problem",
        solutionLabel = "Solution direction",
        usersLabel = "Target users",
        refineWithAiCta = "Refine with INNOVA AI",
        roadmapTitle = "Project dossier checklist",
        roadmapProgressPrefix = "Progress:",
        roadmapItems = listOf(
            "Write a clear 2-sentence problem statement rooted in reality.",
            "Interview 5–10 potential users to confirm the pain point.",
            "Define the smallest testable MVP scope.",
            "Outline your value proposition and sustainability model.",
            "Recruit complementary teammates in Collaborations.",
            "Record a technical draft timestamp in INNOVA VAULT (auxiliary evidence only)."
        ),
        officialTitle = "Official steps for Innovative Project & Startup labels in Algeria",
        officialDisclaimer = "Informational summary of Algeria's official pathway. Always verify latest criteria on startup.dz and with your university incubator.",
        openIncubatorCta = "Abbas Laghrour Univ. Incubator (Khenchela)",
        openAllInstitutionsCta = "Open Institutions Directory",
        openOpportunitiesCta = "Find Teammates",
        openVaultCta = "Open INNOVA VAULT",
        openComposerCta = "Publish Your Project",
        nextStepCta = "Next",
        prevStepCta = "Back"
    )
}

fun algeriaOfficialStartupSteps(lang: AppLanguage): List<GuideOfficialStep> = when (lang) {
    AppLanguage.AR -> listOf(
        GuideOfficialStep(
            number = "1",
            title = "الالتحاق بحاضنة جامعية (مسار القرار 1275)",
            authority = "حاضنة أعمال الجامعة (مثل جامعة عباس لغرور خنشلة)",
            details = "للطلاب في التخرج أو حاملي الأفكار: قدّم ملف الفكرة للحاضنة الجامعية للحصول على مرافقة علمية وبيداغوجية وتوجيه نحو نموذج أولي ومذكرة مؤسسة ناشئة أو براءة اختراع."
        ),
        GuideOfficialStep(
            number = "2",
            title = "الحصول على علامة «مشروع مبتكر»",
            authority = "اللجنة الوطنية لمنح العلامات — startup.dz",
            details = "تُمنح قبل تأسيس الشركة عند توفر فكرة ابتكارية واضحة، نموذج أولي أو عرض توضيحي، ودراسة أولية للمشكلة والسوق والفريق."
        ),
        GuideOfficialStep(
            number = "3",
            title = "تأسيس الشركة والحصول على علامة «مؤسسة ناشئة»",
            authority = "المركز الوطني للسجل التجاري (CNRC) + startup.dz",
            details = "بعد تأسيس الكيان القانوني وإثبات الطابع الابتكاري وقابلية النمو السريع، يمكنك التقدم لعلامة مؤسسة ناشئة للاستفادة من الامتيازات الجبائية وبرامج التمويل والمرافقة."
        ),
        GuideOfficialStep(
            number = "4",
            title = "الحماية القانونية الرسمية للملكية الفكرية",
            authority = "INAPI (الجزائر) أو WIPO / OMPI",
            details = "لتسجيل براءة اختراع أو علامة تجارية بحماية قانونية ملزمة يجب الإيداع رسمياً لدى المعهد الوطني الجزائري للملكية الصناعية (INAPI). تسجيل INNOVA VAULT يبقى دليلاً تقنياً مساعداً فقط."
        )
    )
    AppLanguage.FR -> listOf(
        GuideOfficialStep(
            number = "1",
            title = "Rejoindre un incubateur universitaire (Arrêté 1275)",
            authority = "Incubateur universitaire (ex. Abbes Laghrour, Khenchela)",
            details = "Déposez votre idée pour bénéficier d'un accompagnement méthodologique et technique menant vers un prototype ou un mémoire startup / brevet."
        ),
        GuideOfficialStep(
            number = "2",
            title = "Obtenir le label « Projet Innovant »",
            authority = "Comité national de labellisation — startup.dz",
            details = "Accessible avant la création de la société avec une innovation clairement décrite, un prototype/maquette et une équipe identifiée."
        ),
        GuideOfficialStep(
            number = "3",
            title = "Créer la société & demander le label « Startup »",
            authority = "CNRC + startup.dz",
            details = "Une fois l'entreprise immatriculée avec un potentiel de forte croissance et d'innovation avéré, sollicitez le label Startup pour accéder aux avantages et mécanismes de financement."
        ),
        GuideOfficialStep(
            number = "4",
            title = "Protection juridique officielle de la propriété intellectuelle",
            authority = "INAPI (Algérie) / OMPI (WIPO)",
            details = "Seul un dépôt officiel auprès de l'INAPI confère un brevet ou une marque juridiquement opposable. INNOVA VAULT fournit uniquement une preuve technique interne."
        )
    )
    AppLanguage.EN -> listOf(
        GuideOfficialStep(
            number = "1",
            title = "Join a University Incubator (Decree 1275 track)",
            authority = "University Business Incubator (e.g., Abbas Laghrour Univ., Khenchela)",
            details = "Submit your concept to receive academic and technical mentorship toward a prototype and a startup/patent graduation pathway."
        ),
        GuideOfficialStep(
            number = "2",
            title = "Apply for the \"Innovative Project\" Label",
            authority = "National Labeling Committee — startup.dz",
            details = "Available before company registration when you present a clear innovative concept, prototype or demo, market need, and team profile."
        ),
        GuideOfficialStep(
            number = "3",
            title = "Incorporate & Apply for the \"Startup\" Label",
            authority = "CNRC + startup.dz",
            details = "After legal company registration and proven innovation/scalability, apply for the Startup label to unlock official incentives and funding programs."
        ),
        GuideOfficialStep(
            number = "4",
            title = "Official Legal IP Protection",
            authority = "INAPI (Algeria) / WIPO",
            details = "Binding patent or trademark rights require formal filing with INAPI. INNOVA VAULT provides auxiliary technical timestamp evidence only."
        )
    )
}

fun guideRecommendationsFor(
    domain: GuideInterestDomain,
    track: GuideAcademicTrack,
    lang: AppLanguage
): List<GuideProjectIdeaSuggestion> {
    val trackHint = track.label(lang)
    return when (lang) {
        AppLanguage.AR -> when (domain) {
            GuideInterestDomain.AGRITECH -> listOf(
                GuideProjectIdeaSuggestion(
                    "agri_1",
                    "مساعد الري الذكي لبساتين الزيتون والتفاح",
                    "هدر المياه وتذبذب الرطوبة في المناطق الفلاحية مثل خنشلة والأوراس.",
                    "حساسات رطوبة وتنبيهات بسيطة عبر الهاتف لتحديد توقيت وكمية السقي (مناسب لتخصص $trackHint).",
                    "الفلاحون الصغار والتعاونيات الفلاحية",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "agri_2",
                    "سوق رقمي مباشر بين المنتج والمستهلك المحلي",
                    "تعدد الوسطاء وضياع جزء من المحصول الطازج قبل وصوله للمستهلك.",
                    "تطبيق حجز موسمي وتتبع طلبات يربط المزرعة مباشرة بالزبون والمطاعم المحلية.",
                    "المنتجون المحليون والمتاجر",
                    domain
                )
            )
            GuideInterestDomain.HEALTH -> listOf(
                GuideProjectIdeaSuggestion(
                    "health_1",
                    "منصة متابعة المواعيد وتذكير الأدوية بالعربية والفرنسية",
                    "نسيان جرعات الدواء وصعوبة تنظيم مواعيد العيادات المحلية.",
                    "تطبيق مبسط للتذكير الصوتي وبطاقة طبية قابلة للمشاركة مع الطبيب (مع مراعاة خصوصية البيانات).",
                    "المرضى المزمنون والعيادات",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "health_2",
                    "أداة فرز أولي للتوجيه نحو الاختصاص الطبي المناسب",
                    "تأخر الوصول للعيادة المناسبة خارج المدن الكبرى.",
                    "دليل تفاعلي يوجّه المريض حسب الأعراض العامة والموقع الجغرافي دون تقديم تشخيص طبي.",
                    "المرضى والمراكز الصحية",
                    domain
                )
            )
            GuideInterestDomain.EDTECH -> listOf(
                GuideProjectIdeaSuggestion(
                    "edu_1",
                    "مخبر محاكاة وتطبيقات عملية لطلبة الجامعة",
                    "نقص الوسائل المخبرية والتجارب التفاعلية لبعض التخصصات.",
                    "وحدات محاكاة خفيفة وتجارب موجهة متوافقة مع تخصص $trackHint.",
                    "طلبة الليسانس والماستر والأساتذة",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "edu_2",
                    "منصة مشاريع تخرج وربط الطلبة بحاجات المؤسسات",
                    "تكرار أفكار مذكرات التخرج وبُعدها أحياناً عن حاجات السوق.",
                    "بنك مشكلات حقيقية تطرحها المؤسسات المحلية مع فرق طلابية متعددة التخصصات.",
                    "الجامعات والشركات المحلية",
                    domain
                )
            )
            GuideInterestDomain.FINTECH -> listOf(
                GuideProjectIdeaSuggestion(
                    "fin_1",
                    "دفتر مالي مبسط للمشاريع المصغرة والحرفيين",
                    "غياب تتبع واضح للتكاليف والأرباح لدى أصحاب الورشات الصغيرة.",
                    "تطبيق فواتير وتقارير شهرية سهلة الاستخدام دون تعقيد محاسبي.",
                    "التجار والحرفيون والمقاولون الذاتيون",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "fin_2",
                    "أداة تقدير تكاليف وتسعير لمشاريع الناشئة",
                    "صعوبة تسعير المنتجات الجديدة في السوق المحلي.",
                    "حاسبة ذكية تجمع تكلفة المواد والشحن والهامش لبناء دراسة جدوى أولية.",
                    "حاملو الأفكار والمؤسسات المصغرة",
                    domain
                )
            )
            GuideInterestDomain.CLEANTECH -> listOf(
                GuideProjectIdeaSuggestion(
                    "clean_1",
                    "نظام مراقبة استهلاك الطاقة الشمسية للمباني",
                    "ضعف متابعة أداء الألواح الشمسية واكتشاف الأعطال مبكراً.",
                    "لوحة مبسطة وتنبيهات عند انخفاض الإنتاجية أو الحاجة للصيانة.",
                    "المدارس والمزارع والمؤسسات",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "clean_2",
                    "منصة جمع وإعادة تدوير النفايات البلاستيكية بالجامعات",
                    "ضياع المواد القابلة للتدوير وغياب الحافز للفرز.",
                    "خريطة نقاط جمع داخل الحرم مع نظام نقاط وتقارير أثر بيئي.",
                    "الطلبة ومؤسسات التدوير المحلية",
                    domain
                )
            )
            GuideInterestDomain.AI_IOT -> listOf(
                GuideProjectIdeaSuggestion(
                    "ai_1",
                    "نظام إنذار مبكر لحرائق الغابات والمراقبة البيئية",
                    "خطر الحرائق الصيفية في الغابات الجبلية مثل الأوراس.",
                    "عقد استشعار حرارة ودخان منخفضة الطاقة ترسل تنبيهاً فورياً للجهات المختصة.",
                    "الغابات والمصالح المحلية",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "ai_2",
                    "مساعد تلخيص وتنظيم الوثائق الأكاديمية للباحثين",
                    "كثرة الأوراق البحثية وصعوبة استخراج النقاط الأساسية بسرعة.",
                    "أداة فهرسة وتنظيم مراجع متوافقة مع العربية والفرنسية والإنجليزية.",
                    "طلبة الدكتوراه والباحثون",
                    domain
                )
            )
            GuideInterestDomain.TOURISM_HERITAGE -> listOf(
                GuideProjectIdeaSuggestion(
                    "tour_1",
                    "دليل تفاعلي للمسارات السياحية والتراثية بالأوراس",
                    "قلة المحتوى الرقمي المنظم حول المواقع التاريخية والسياحية المحلية.",
                    "خريطة مسارات مع صور ومعلومات تاريخية موثقة ودليل للحرفيين.",
                    "السياح والجمعيات الثقافية",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "tour_2",
                    "منصة عرض وتسويق الصناعات التقليدية",
                    "محدودية وصول الحرفيين لأسواق خارج ولاياتهم.",
                    "متجر تعريفي يروي قصة الحرفة ويسمح بالطلب المباشر.",
                    "الحرفيون والزبائن داخل وخارج الجزائر",
                    domain
                )
            )
            GuideInterestDomain.SMART_CITY -> listOf(
                GuideProjectIdeaSuggestion(
                    "city_1",
                    "منصة إبلاغ عن أعطال الإنارة والطرقات بالحي",
                    "بطء وصول بلاغات الأعطال اليومية إلى الجهات المعنية.",
                    "تطبيق بسيط يرسل الموقع والصورة ويتابع حالة المعالجة.",
                    "المواطنون والبلديات",
                    domain
                ),
                GuideProjectIdeaSuggestion(
                    "city_2",
                    "تنظيم النقل الجامعي ومواعيد الحافلات",
                    "غموض مواعيد الحافلات وتكدس الطلبة في أوقات الذروة.",
                    "خريطة خطوط وتقدير زمن الوصول بناءً على بلاغات السائقين أو الطلبة.",
                    "الطلبة وإدارة الإقامات والخدمات الجامعية",
                    domain
                )
            )
        }
        AppLanguage.FR -> listOf(
            GuideProjectIdeaSuggestion(
                "${domain.name}_fr_1",
                "Solution locale en ${domain.label(lang)}",
                "Besoin concret identifié dans votre région lié au domaine ${domain.label(lang)}.",
                "Concevoir un prototype léger (MVP) combinant votre spécialité ($trackHint) et des tests terrain.",
                "Utilisateurs locaux, PME ou étudiants",
                domain
            ),
            GuideProjectIdeaSuggestion(
                "${domain.name}_fr_2",
                "Plateforme d'optimisation et suivi (${domain.label(lang)})",
                "Processus manuels entraînant des pertes de temps ou de ressources.",
                "Outil mobile simple d'enregistrement, alertes et tableau de suivi clair.",
                "Associations, artisans ou institutions",
                domain
            )
        )
        AppLanguage.EN -> listOf(
            GuideProjectIdeaSuggestion(
                "${domain.name}_en_1",
                "Local ${domain.label(lang)} Problem Solver",
                "Real operational friction in ${domain.label(lang)} across local communities and campuses.",
                "Build a focused MVP combining your background ($trackHint) with quick user interviews.",
                "Local users, small businesses, or students",
                domain
            ),
            GuideProjectIdeaSuggestion(
                "${domain.name}_en_2",
                "Smart Monitoring & Workflow Tool (${domain.label(lang)})",
                "Manual tracking creates avoidable waste, delays, or poor visibility.",
                "Lightweight mobile tracker with clear alerts and measurable impact reporting.",
                "Cooperatives, campuses, or local institutions",
                domain
            )
        )
    }
}
