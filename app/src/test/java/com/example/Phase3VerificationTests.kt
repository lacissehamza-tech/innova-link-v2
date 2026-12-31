package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.localizedLabel
import com.example.core.i18n.phase3StringsFor
import com.example.core.search.SearchNormalizer
import com.example.data.model.InstitutionType
import com.example.data.model.MentorshipStatus
import com.example.data.model.PartnershipStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3VerificationTests {

    @Test
    fun searchNormalizerMatchesArabicUniversitySpecializationAndDomain() {
        val university = "جامعة عباس لغرور خنشلة"
        val specialization = "الذكاء الاصطناعي وتعلم الآلة"
        val domain = "التقنية الزراعية الذكية"

        // Alef/hamza/diacritic/ta-marbuta tolerant Arabic matching
        assertTrue(SearchNormalizer.matchesQuery("جامعة عباس لغرور", university, specialization, domain))
        assertTrue(SearchNormalizer.matchesQuery("الذكاء الاصطناعى", university, specialization, domain))
        assertTrue(SearchNormalizer.matchesQuery("التقنيه الزراعيه", university, specialization, domain))
        assertTrue(SearchNormalizer.matchesQuery("خنشلة ذكاء", university, specialization, domain))
        assertFalse(SearchNormalizer.matchesQuery("الطب البيطري", university, specialization, domain))
    }

    @Test
    fun searchNormalizerMatchesFrenchAndEnglishAccentsAcrossDomains() {
        val nameFr = "Université Abbes Laghrour, Khenchela"
        val specFr = "Réseaux & Sécurité Informatique"
        val domainEn = "AgriTech IoT"

        assertTrue(SearchNormalizer.matchesQuery("universite khenchela", nameFr, specFr, domainEn))
        assertTrue(SearchNormalizer.matchesQuery("reseaux securite", nameFr, specFr, domainEn))
        assertTrue(SearchNormalizer.matchesQuery("agritech iot", nameFr, specFr, domainEn))
        assertFalse(SearchNormalizer.matchesQuery("blockchain finance", nameFr, specFr, domainEn))
    }

    @Test
    fun phase3StringsAreCompleteAndLegalDisclaimerCoversOfficialAuthoritiesInAllLocales() {
        AppLanguage.entries.forEach { lang ->
            val s = phase3StringsFor(lang)
            assertTrue(s.filterUniversityLabel.isNotBlank())
            assertTrue(s.filterSpecializationLabel.isNotBlank())
            assertTrue(s.filterDomainLabel.isNotBlank())
            assertTrue(s.filterClearAll.isNotBlank())
            assertTrue(s.partnershipNoticeInDiscussion.isNotBlank())
            assertTrue(s.mentorshipSubmitButton.isNotBlank())
            assertTrue(s.vaultLegalWarningTitle.isNotBlank())
            assertTrue(s.vaultLegalWarningBody.isNotBlank())

            // Prominent legal disclaimer must explicitly cite official IP offices (INAPI / WIPO or OMPI)
            assertTrue("Missing INAPI reference in $lang", s.vaultLegalWarningBody.contains("INAPI"))
            assertTrue(
                "Missing WIPO/OMPI reference in $lang",
                s.vaultLegalWarningBody.contains("WIPO") || s.vaultLegalWarningBody.contains("OMPI")
            )

            // Every enum maps to a non-blank localized label
            PartnershipStatus.entries.forEach { assertTrue(it.localizedLabel(s).isNotBlank()) }
            MentorshipStatus.entries.forEach { assertTrue(it.localizedLabel(s).isNotBlank()) }
            InstitutionType.entries.forEach { assertTrue(it.localizedLabel(s).isNotBlank()) }
        }
    }

    @Test
    fun phase3EnumsFallBackSafelyOnUnknownValues() {
        assertEquals(PartnershipStatus.LISTED, PartnershipStatus.safeValueOf(null))
        assertEquals(PartnershipStatus.LISTED, PartnershipStatus.safeValueOf("UNKNOWN_PARTNER"))
        assertEquals(PartnershipStatus.IN_DISCUSSION, PartnershipStatus.safeValueOf("IN_DISCUSSION"))
        assertEquals(PartnershipStatus.OFFICIAL_PARTNER, PartnershipStatus.safeValueOf("OFFICIAL_PARTNER"))

        assertEquals(MentorshipStatus.PENDING, MentorshipStatus.safeValueOf(null))
        assertEquals(MentorshipStatus.PENDING, MentorshipStatus.safeValueOf("INVALID_STATUS"))
        assertEquals(MentorshipStatus.UNDER_REVIEW, MentorshipStatus.safeValueOf("UNDER_REVIEW"))
        assertEquals(MentorshipStatus.ACCEPTED, MentorshipStatus.safeValueOf("ACCEPTED"))
        assertEquals(MentorshipStatus.DECLINED, MentorshipStatus.safeValueOf("DECLINED"))
    }

    @Test
    fun appPreferencesDefaultsToLightModeWhileKeepingDarkAndSystemOptions() {
        val defaults = com.example.data.local.AppPreferences()
        assertEquals(com.example.data.model.ThemeMode.LIGHT, defaults.themeMode)
        assertEquals(com.example.data.model.ThemeMode.DARK, com.example.data.model.ThemeMode.safeValueOf("DARK"))
        assertEquals(com.example.data.model.ThemeMode.SYSTEM, com.example.data.model.ThemeMode.safeValueOf("SYSTEM"))
    }

    @Test
    fun innovaGuideRecommendationsAndAlgeriaOfficialStepsAreCompleteInAllLocales() {
        AppLanguage.entries.forEach { lang ->
            val copy = com.example.ui.screens.home.innovaGuideCopyFor(lang)
            assertTrue(copy.title.isNotBlank())
            assertTrue(copy.roadmapItems.size >= 5)
            assertTrue(copy.openIncubatorCta.isNotBlank())

            com.example.ui.screens.home.GuideInterestDomain.entries.forEach { domain ->
                val recs = com.example.ui.screens.home.guideRecommendationsFor(
                    domain = domain,
                    track = com.example.ui.screens.home.GuideAcademicTrack.CS_ENG,
                    lang = lang
                )
                assertTrue("No recommendations for $domain in $lang", recs.isNotEmpty())
                recs.forEach {
                    assertTrue(it.title.isNotBlank())
                    assertTrue(it.problem.isNotBlank())
                    assertTrue(it.solution.isNotBlank())
                }
            }

            val official = com.example.ui.screens.home.algeriaOfficialStartupSteps(lang)
            assertTrue(official.size >= 4)
            val combined = official.joinToString(" ") { "${it.title} ${it.authority} ${it.details}" }
            assertTrue("Missing 1275 decree track in $lang", combined.contains("1275"))
            assertTrue("Missing startup.dz portal in $lang", combined.contains("startup.dz"))
            assertTrue("Missing INAPI reference in $lang", combined.contains("INAPI"))
            assertTrue("Missing Khenchela incubator example in $lang", combined.contains("خنشلة") || combined.contains("Khenchela"))
        }
    }
}
