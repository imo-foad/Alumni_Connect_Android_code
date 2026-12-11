package com.example.alumni_connect_ai_redesign

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alumni_connect_ai_redesign.core.di.AppContainer
import com.example.alumni_connect_ai_redesign.core.localization.AppLanguage
import com.example.alumni_connect_ai_redesign.core.localization.AppLocalization
import com.example.alumni_connect_ai_redesign.core.navigation.AppNavHost
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme
import com.example.alumni_connect_ai_redesign.feature.academic.di.AcademicFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.activity.di.ActivityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.application.di.ApplicationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.apply.di.ApplyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.auth.di.AuthFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.community.di.CommunityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.cv.di.CvFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.admin.di.AdminFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.account.di.AccountFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.company.di.CompanyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.faculty.di.FacultyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.home.di.HomeFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.entry.di.EntryFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.identities.di.IdentitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.insights.di.InsightsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.notifications.di.NotificationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.opportunities.di.OpportunitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.profile.di.ProfileFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.program.di.ProgramFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.recommendations.di.RecommendationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.register.di.RegisterFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.registration.di.RegistrationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.splash.di.SplashFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.di.StudentDashboardFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.verify.di.VerifyFeatureDependencies
import org.junit.AfterClass
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * فحص دخان لكل مسار في [AppRoutes] على جهاز حقيقي أو محاكي.
 *
 * لكل مسار: بنفتح الرسم البياني من نفس المسار، بنستنى الشاشة تتركّب، وبنسجّل
 * المسار + هل اتركّبت + أول نص ظهر فيها. المسارات الخمسة اللي جوه تبويبات
 * [AppRoutes.MAIN] بتتفتح من MAIN وبعدين بنروح للمسار بالـnavController، لأن
 * نقطة البداية في NavHost لازم تكون وجهة في الرسم الجذري.
 *
 * مفيش أي اعتمادية جديدة هنا: compose-ui-test-junit4 وui-test-manifest موجودين
 * في build.gradle.kts من الأول، وAppNavHost بياخد startDestination.
 */
@RunWith(AndroidJUnit4::class)
class ScreenSmokeTest {

    @get:Rule
    val rule = createComposeRule()

    private val container: AppContainer
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .applicationContext
            .let { it as AlumniConnectApplication }
            .container

    private fun smoke(route: String, viaTab: Boolean) {
        var nav: NavHostController? = null
        rule.setContent {
            val controller = rememberNavController()
            nav = controller
            AppLocalization(language = AppLanguage.ARABIC) {
                AlumniConnectTheme {
                    SmokeGraph(
                        container = container,
                        startDestination = if (viaTab) AppRoutes.MAIN else route,
                        navController = controller
                    )
                }
            }
        }

        if (viaTab) {
            rule.runOnUiThread { nav?.navigate(route) }
        }

        val composed = runCatching {
            rule.waitUntil(TIMEOUT_MILLIS) { hasContent() }
            true
        }.getOrDefault(false)

        val text = firstText()
        when {
            composed && text.isNotEmpty() -> {
                passed += 1
                ScreenSmokeReport.pass(route, "أول نص ظاهر: $text")
            }

            composed -> {
                passed += 1
                ScreenSmokeReport.pass(route, "اتركّبت من غير نص ظاهر (شاشة تحميل أو رسم)")
            }

            else -> {
                failed += 1
                ScreenSmokeReport.fail(route, "الشاشة ما ظهرتش خلال $TIMEOUT_MILLIS مللي")
            }
        }

        assertTrue("المسار $route لازم يتركّب ويظهر محتواه", composed)
    }

    private fun hasContent(): Boolean = runCatching {
        rule.onRoot().printToString(PRINT_DEPTH).contains("Text = ")
    }.getOrDefault(false)

    private fun firstText(): String = runCatching {
        val tree = rule.onRoot().printToString(PRINT_DEPTH)
        Regex("Text = \\[(.*?)\\]").find(tree)?.groupValues?.get(1)?.take(60).orEmpty()
    }.getOrDefault("")

    companion object {
        private const val TIMEOUT_MILLIS = 10_000L
        private const val PRINT_DEPTH = 80

        private var passed = 0
        private var failed = 0

        @JvmStatic
        @AfterClass
        fun printSummary() {
            ScreenSmokeReport.summary(passed + failed, passed, failed)
        }
    }

    // ---- المسارات ----

    @Test
    fun splash() = smoke(AppRoutes.SPLASH, viaTab = false)

    @Test
    fun entry() = smoke(AppRoutes.ENTRY, viaTab = false)

    @Test
    fun signIn() = smoke(AppRoutes.SIGN_IN, viaTab = false)

    @Test
    fun register() = smoke(AppRoutes.REGISTER, viaTab = false)

    @Test
    fun verifyPending() = smoke("auth/verify/pending/sara", viaTab = false)

    @Test
    fun verifyConfirmed() = smoke("auth/verify/confirmed/sara", viaTab = false)

    @Test
    fun main() = smoke(AppRoutes.MAIN, viaTab = false)

    @Test
    fun home() = smoke(AppRoutes.HOME, viaTab = true)

    @Test
    fun identities() = smoke(AppRoutes.IDENTITIES, viaTab = false)

    @Test
    fun opportunities() = smoke(AppRoutes.OPPORTUNITIES, viaTab = true)

    @Test
    fun opportunityDetail() = smoke("opportunities/opp-data-analyst", viaTab = false)

    @Test
    fun apply() = smoke("apply/opp-data-analyst", viaTab = false)

    @Test
    fun activity() = smoke(AppRoutes.ACTIVITY, viaTab = false)

    @Test
    fun programDetail() = smoke("programs/program-python-data", viaTab = false)

    @Test
    fun registrationDetail() = smoke("registrations/reg-python-data", viaTab = false)

    @Test
    fun community() = smoke(AppRoutes.COMMUNITY, viaTab = true)

    @Test
    fun createPost() = smoke(AppRoutes.CREATE_POST, viaTab = false)

    @Test
    fun thread() = smoke("community/post-nile-analyst/thread", viaTab = false)

    @Test
    fun recommendations() = smoke(AppRoutes.RECOMMENDATIONS, viaTab = true)

    @Test
    fun cvFiles() = smoke(AppRoutes.CV_FILES, viaTab = false)

    @Test
    fun cvSuggestions() = smoke("cv/suggestions/cv-1", viaTab = false)

    @Test
    fun insights() = smoke(AppRoutes.INSIGHTS, viaTab = false)

    @Test
    fun profile() = smoke(AppRoutes.PROFILE, viaTab = true)

    @Test
    fun profileProfessional() = smoke(AppRoutes.PROFILE_PROFESSIONAL, viaTab = false)

    @Test
    fun profileSkills() = smoke(AppRoutes.PROFILE_SKILLS, viaTab = false)

    @Test
    fun profileCareer() = smoke(AppRoutes.PROFILE_CAREER, viaTab = false)


    @Test
    fun profileAcademic() = smoke(AppRoutes.PROFILE_ACADEMIC, viaTab = false)

    @Test
    fun settings() = smoke(AppRoutes.SETTINGS, viaTab = false)

    @Test
    fun studentDashboard() = smoke(AppRoutes.STUDENT_DASHBOARD, viaTab = false)

    @Test
    fun facultyDashboard() = smoke(AppRoutes.DASHBOARD_FACULTY, viaTab = false)

    @Test
    fun facultyAcademic() = smoke(AppRoutes.FACULTY_ACADEMIC, viaTab = false)

    @Test
    fun facultyProjects() = smoke(AppRoutes.FACULTY_PROJECTS, viaTab = false)

    @Test
    fun notifications() = smoke(AppRoutes.NOTIFICATIONS, viaTab = false)

    @Test
    fun companyDashboard() = smoke(AppRoutes.COMPANY_DASHBOARD, viaTab = false)

    @Test
    fun companyNew() = smoke(AppRoutes.COMPANY_NEW, viaTab = false)

    @Test
    fun companyProfile() = smoke(AppRoutes.COMPANY_PROFILE, viaTab = false)

    @Test
    fun companyTeam() = smoke(AppRoutes.COMPANY_TEAM, viaTab = false)

    @Test
    fun companyOpportunities() = smoke(AppRoutes.COMPANY_OPPORTUNITIES, viaTab = false)

    @Test
    fun companyOpportunityNew() = smoke(AppRoutes.COMPANY_OPPORTUNITY_NEW, viaTab = false)

    @Test
    fun companyOpportunityEdit() = smoke(AppRoutes.companyOpportunityEdit("opp-2"), viaTab = false)

    @Test
    fun companyApplicants() = smoke(AppRoutes.COMPANY_APPLICANTS, viaTab = false)

    @Test
    fun companyApplicant() = smoke(AppRoutes.companyApplicant("app-1"), viaTab = false)

    @Test
    fun adminDashboard() = smoke(AppRoutes.ADMIN_DASHBOARD, viaTab = false)

    @Test
    fun adminCompanies() = smoke(AppRoutes.ADMIN_COMPANIES, viaTab = false)

    @Test
    fun adminIdentities() = smoke(AppRoutes.ADMIN_IDENTITIES, viaTab = false)

    @Test
    fun adminModeration() = smoke(AppRoutes.ADMIN_MODERATION, viaTab = false)

    @Test
    fun adminPermissions() = smoke(AppRoutes.ADMIN_PERMISSIONS, viaTab = false)

    @Test
    fun adminJobs() = smoke(AppRoutes.ADMIN_JOBS, viaTab = false)

    @Test
    fun adminJobNew() = smoke(AppRoutes.ADMIN_JOB_NEW, viaTab = false)

    @Test
    fun adminDeletions() = smoke(AppRoutes.ADMIN_DELETIONS, viaTab = false)

    @Test
    fun adminJobEdit() = smoke(AppRoutes.adminJobEdit("job-1"), viaTab = false)

    @Test
    fun adminOwnershipOwner() = smoke(AppRoutes.adminOwnership("OWNER"), viaTab = false)

    @Test
    fun adminOwnershipCreator() = smoke(AppRoutes.adminOwnership("CREATOR"), viaTab = false)

    @Test
    fun applicationDetail() = smoke("applications/app-op-1", viaTab = false)
}

/**
 * نفس تجميع `AlumniConnectApp` بالظبط، بس بناخد المسار الأول كوسيط عشان نقدر
 * نفتح أي شاشة على حدة.
 */
@Composable
private fun SmokeGraph(
    container: AppContainer,
    startDestination: String,
    navController: NavHostController
) {
    AppNavHost(
        splashDependencies = SplashFeatureDependencies(container.sessionRepository),
        entryDependencies = EntryFeatureDependencies(container.accountEntryRepository),
        authDependencies = AuthFeatureDependencies(
            authRepository = container.authRepository,
            sessionRepository = container.sessionRepository
        ),
        registerDependencies = RegisterFeatureDependencies(
            authRepository = container.authRepository,
            pendingRegistrationStore = container.pendingRegistrationStore
        ),
        verifyDependencies = VerifyFeatureDependencies(
            authRepository = container.authRepository,
            sessionRepository = container.sessionRepository,
            pendingRegistrationStore = container.pendingRegistrationStore
        ),
        homeDependencies = HomeFeatureDependencies(container.homeRepository),
        identitiesDependencies = IdentitiesFeatureDependencies(container.identityRepository),
        opportunitiesDependencies = OpportunitiesFeatureDependencies(container.opportunityRepository),
        applyDependencies = ApplyFeatureDependencies(container.applicationRepository),
        applicationDependencies = ApplicationFeatureDependencies(container.applicationRepository),
        activityDependencies = ActivityFeatureDependencies(container.activityRepository),
        programDependencies = ProgramFeatureDependencies(container.programRepository),
        registrationDependencies = RegistrationFeatureDependencies(container.programRepository),
        recommendationsDependencies = RecommendationsFeatureDependencies(container.recommendationRepository),
        insightsDependencies = InsightsFeatureDependencies(container.insightRepository),
        cvDependencies = CvFeatureDependencies(container.cvRepository),
        communityDependencies = CommunityFeatureDependencies(
            communityRepository = container.communityRepository,
            commentRepository = container.commentRepository
        ),
        profileDependencies = ProfileFeatureDependencies(container.profileRepository),
        academicDependencies = AcademicFeatureDependencies(container.academicRepository),
        credentialsDependencies = CredentialsFeatureDependencies(
            credentialsRepository = container.credentialsRepository,
            projectsRepository = container.projectsRepository
        ),
        notificationsDependencies = NotificationsFeatureDependencies(container.notificationRepository),
        settingsDependencies = SettingsFeatureDependencies(
            settingsRepository = container.settingsRepository,
            languagePreferences = container.languagePreferences,
            sessionRepository = container.sessionRepository
        ),
        studentDashboardDependencies = StudentDashboardFeatureDependencies(container.studentDashboardRepository),
        facultyDependencies = FacultyFeatureDependencies(container.facultyRepository),
        companyDependencies = CompanyFeatureDependencies(
            companyRepository = container.companyRepository,
            accessRepository = container.companyAccessRepository,
            teamRepository = container.companyTeamRepository,
            opportunityRepository = container.companyOpportunityRepository,
            applicantRepository = container.applicantRepository
        ),
        adminDependencies = AdminFeatureDependencies(
            dashboardRepository = container.adminDashboardRepository,
            companyReviewRepository = container.adminCompanyReviewRepository,
            identityReviewRepository = container.adminIdentityReviewRepository,
            moderationRepository = container.adminModerationRepository,
            platformJobRepository = container.adminPlatformJobRepository,
            deletionRepository = container.adminDeletionRepository,
            permissionRepository = container.adminPermissionRepository,
            ownershipRepository = container.adminOwnershipRepository
        ),
        accountDependencies = AccountFeatureDependencies(sessionRepository = container.sessionRepository),
        navController = navController,
        startDestination = startDestination
    )
}
