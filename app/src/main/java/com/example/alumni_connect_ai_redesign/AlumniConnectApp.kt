package com.example.alumni_connect_ai_redesign

import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.core.designsystem.component.DemoDataBanner
import com.example.alumni_connect_ai_redesign.core.localization.AppLocalization
import com.example.alumni_connect_ai_redesign.core.localization.LanguageResolver
import com.example.alumni_connect_ai_redesign.core.navigation.AppNavHost
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme
import com.example.alumni_connect_ai_redesign.feature.academic.di.AcademicFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.account.di.AccountFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.activity.di.ActivityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.application.di.ApplicationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.apply.di.ApplyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.auth.di.AuthFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.community.di.CommunityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.cv.di.CvFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.admin.di.AdminFeatureDependencies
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
import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.registration.di.RegistrationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.splash.di.SplashFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.di.StudentDashboardFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.verify.di.VerifyFeatureDependencies
import java.util.Locale

/**
 * نقطة الدخول الوحيدة للواجهة.
 *
 * الترتيب مقصود:
 * 1. حسم اللغة (تفضيل محفوظ ← لغة النظام ← الإنجليزية).
 * 2. توفير اللغة والاتجاه لكل الشجرة قبل أي نص.
 * 3. الثيم من التصميم المعتمد.
 * 4. الرسم البياني للتنقّل (اللي بيبدأ بشاشة البداية).
 *
 * كل حزمة feature بتاخد اعتمادياتها ككائن واحد ([SplashFeatureDependencies]،
 * [AuthFeatureDependencies]، [RegisterFeatureDependencies]، [VerifyFeatureDependencies]،
 * [HomeFeatureDependencies]، [IdentitiesFeatureDependencies])
 * مبني من الـ container،
 * فالشجرة ما تعرفش أي مستودع بتستخدمه أي شاشة.
 */
@Composable
fun AlumniConnectApp() {
    val application = LocalContext.current.applicationContext as AlumniConnectApplication
    val container = remember(application) { application.container }

    // نسخة من غير سيرفر: شريط ثابت فوق كل الشاشات بدل ما البيانات الوهمية تبان حقيقية.
    val showDemoBanner = container.isDemoData

    val persistedLanguage by container.languagePreferences.language.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val systemLocales = remember(configuration) { configuration.locales.toLocaleList() }
    val language = remember(persistedLanguage, systemLocales) {
        LanguageResolver.resolve(persistedLanguage, systemLocales)
    }

    val splashDependencies = remember(container) {
        SplashFeatureDependencies(sessionRepository = container.sessionRepository)
    }
    val authDependencies = remember(container) {
        AuthFeatureDependencies(
            authRepository = container.authRepository,
            sessionRepository = container.sessionRepository
        )
    }
    val registerDependencies = remember(container) {
        RegisterFeatureDependencies(
            authRepository = container.authRepository,
            pendingRegistrationStore = container.pendingRegistrationStore
        )
    }
    val verifyDependencies = remember(container) {
        VerifyFeatureDependencies(
            authRepository = container.authRepository,
            sessionRepository = container.sessionRepository,
            pendingRegistrationStore = container.pendingRegistrationStore
        )
    }
    val homeDependencies = remember(container) {
        HomeFeatureDependencies(homeRepository = container.homeRepository)
    }
    val entryDependencies = remember(container) {
        EntryFeatureDependencies(accountEntryRepository = container.accountEntryRepository)
    }
    val identitiesDependencies = remember(container) {
        IdentitiesFeatureDependencies(identityRepository = container.identityRepository)
    }
    val opportunitiesDependencies = remember(container) {
        OpportunitiesFeatureDependencies(opportunityRepository = container.opportunityRepository)
    }

    val applyDependencies = remember(container) {
        ApplyFeatureDependencies(applicationRepository = container.applicationRepository)
    }
    val applicationDependencies = remember(container) {
        ApplicationFeatureDependencies(applicationRepository = container.applicationRepository)
    }

    val activityDependencies = remember(container) {
        ActivityFeatureDependencies(activityRepository = container.activityRepository)
    }

    val programDependencies = remember(container) {
        ProgramFeatureDependencies(programRepository = container.programRepository)
    }
    val registrationDependencies = remember(container) {
        RegistrationFeatureDependencies(programRepository = container.programRepository)
    }

    val recommendationsDependencies = remember(container) {
        RecommendationsFeatureDependencies(
            recommendationRepository = container.recommendationRepository
        )
    }
    val insightsDependencies = remember(container) {
        InsightsFeatureDependencies(insightRepository = container.insightRepository)
    }

    val cvDependencies = remember(container) {
        CvFeatureDependencies(cvRepository = container.cvRepository)
    }

    val profileDependencies = remember(container) {
        ProfileFeatureDependencies(
            profileRepository = container.profileRepository,
            studentDashboardRepository = container.studentDashboardRepository
        )
    }

    val academicDependencies = remember(container) {
        AcademicFeatureDependencies(academicRepository = container.academicRepository)
    }

    val credentialsDependencies = remember(container) {
        CredentialsFeatureDependencies(
            credentialsRepository = container.credentialsRepository,
            projectsRepository = container.projectsRepository
        )
    }

    val notificationsDependencies = remember(container) {
        NotificationsFeatureDependencies(
            notificationRepository = container.notificationRepository
        )
    }

    val settingsDependencies = remember(container) {
        SettingsFeatureDependencies(
            settingsRepository = container.settingsRepository,
            languagePreferences = container.languagePreferences,
            sessionRepository = container.sessionRepository
        )
    }

    val studentDashboardDependencies = remember(container) {
        StudentDashboardFeatureDependencies(
            studentDashboardRepository = container.studentDashboardRepository
        )
    }

    val facultyDependencies = remember(container) {
        FacultyFeatureDependencies(facultyRepository = container.facultyRepository)
    }

    val companyDependencies = remember(container) {
        CompanyFeatureDependencies(
            companyRepository = container.companyRepository,
            accessRepository = container.companyAccessRepository,
            teamRepository = container.companyTeamRepository,
            opportunityRepository = container.companyOpportunityRepository,
            applicantRepository = container.applicantRepository
        )
    }

    val adminDependencies = remember(container) {
        AdminFeatureDependencies(
            dashboardRepository = container.adminDashboardRepository,
            companyReviewRepository = container.adminCompanyReviewRepository,
            identityReviewRepository = container.adminIdentityReviewRepository,
            moderationRepository = container.adminModerationRepository,
            platformJobRepository = container.adminPlatformJobRepository,
            deletionRepository = container.adminDeletionRepository,
            permissionRepository = container.adminPermissionRepository,
            ownershipRepository = container.adminOwnershipRepository
        )
    }

    val communityDependencies = remember(container) {
        CommunityFeatureDependencies(
            communityRepository = container.communityRepository,
            commentRepository = container.commentRepository
        )
    }

    val accountDependencies = remember(container) {
        AccountFeatureDependencies(sessionRepository = container.sessionRepository)
    }

    AppLocalization(language = language) {
        AlumniConnectTheme {
            Column(modifier = Modifier.fillMaxSize()) {
                if (showDemoBanner) {
                    DemoDataBanner()
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (showDemoBanner) {
                                // الشريط بياخد شريط الحالة جواه، فمفيش حشو مكرر تحته.
                                Modifier.consumeWindowInsets(WindowInsets.statusBars)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    AppNavHost(
                        splashDependencies = splashDependencies,
                        entryDependencies = entryDependencies,
                        authDependencies = authDependencies,
                        registerDependencies = registerDependencies,
                        verifyDependencies = verifyDependencies,
                        homeDependencies = homeDependencies,
                        identitiesDependencies = identitiesDependencies,
                        opportunitiesDependencies = opportunitiesDependencies,
                        applyDependencies = applyDependencies,
                        applicationDependencies = applicationDependencies,
                        activityDependencies = activityDependencies,
                        programDependencies = programDependencies,
                        registrationDependencies = registrationDependencies,
                        recommendationsDependencies = recommendationsDependencies,
                        insightsDependencies = insightsDependencies,
                        cvDependencies = cvDependencies,
                        communityDependencies = communityDependencies,
                        profileDependencies = profileDependencies,
                        academicDependencies = academicDependencies,
                        credentialsDependencies = credentialsDependencies,
                        notificationsDependencies = notificationsDependencies,
                        settingsDependencies = settingsDependencies,
                        studentDashboardDependencies = studentDashboardDependencies,
                        facultyDependencies = facultyDependencies,
                        companyDependencies = companyDependencies,
                        adminDependencies = adminDependencies,
                        accountDependencies = accountDependencies
                    )
                }
            }
        }
    }
}

/** `LocaleList` مش `Iterable`، فبنحوّله لقائمة عادية للاستخدام في الحسم. */
private fun LocaleList.toLocaleList(): List<Locale> = (0 until size()).map { get(it) }
