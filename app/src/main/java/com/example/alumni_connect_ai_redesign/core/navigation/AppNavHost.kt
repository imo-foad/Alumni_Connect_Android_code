package com.example.alumni_connect_ai_redesign.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.example.alumni_connect_ai_redesign.feature.account.di.AccountFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.account.navigation.accountActionsDestination
import com.example.alumni_connect_ai_redesign.feature.application.di.ApplicationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.application.navigation.applicationDetailDestination
import com.example.alumni_connect_ai_redesign.feature.apply.di.ApplyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.apply.navigation.applyDestination
import com.example.alumni_connect_ai_redesign.feature.academic.di.AcademicFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.academic.navigation.academicDestination
import com.example.alumni_connect_ai_redesign.feature.activity.di.ActivityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.activity.navigation.activityDestination
import com.example.alumni_connect_ai_redesign.feature.auth.di.AuthFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.auth.navigation.loginDestination
import com.example.alumni_connect_ai_redesign.feature.community.di.CommunityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.community.navigation.communityDestination
import com.example.alumni_connect_ai_redesign.feature.community.navigation.createPostDestination
import com.example.alumni_connect_ai_redesign.feature.community.navigation.threadDestination
import com.example.alumni_connect_ai_redesign.feature.cv.di.CvFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.cv.navigation.cvFilesDestination
import com.example.alumni_connect_ai_redesign.feature.faculty.di.FacultyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.faculty.navigation.facultyAcademicDestination
import com.example.alumni_connect_ai_redesign.feature.admin.di.AdminFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.admin.navigation.adminDestinations
import com.example.alumni_connect_ai_redesign.feature.company.di.CompanyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.company.navigation.companyDestinations
import com.example.alumni_connect_ai_redesign.feature.faculty.navigation.facultyDashboardDestination
import com.example.alumni_connect_ai_redesign.feature.faculty.navigation.facultyProjectsDestination
import com.example.alumni_connect_ai_redesign.feature.faculty.navigation.facultyProfileDestination
import com.example.alumni_connect_ai_redesign.feature.cv.navigation.cvSuggestionsDestination
import com.example.alumni_connect_ai_redesign.feature.home.di.HomeFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.home.navigation.homeDestination
import com.example.alumni_connect_ai_redesign.feature.entry.di.EntryFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.entry.navigation.entryDestination
import com.example.alumni_connect_ai_redesign.feature.identities.di.IdentitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.identities.navigation.identitiesDestination
import com.example.alumni_connect_ai_redesign.feature.insights.di.InsightsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.insights.navigation.insightsDestination
import com.example.alumni_connect_ai_redesign.feature.notifications.di.NotificationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.notifications.navigation.notificationsDestination
import com.example.alumni_connect_ai_redesign.feature.opportunities.di.OpportunitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.opportunities.navigation.opportunitiesDestination
import com.example.alumni_connect_ai_redesign.feature.opportunities.navigation.opportunityDetailDestination
import com.example.alumni_connect_ai_redesign.feature.profile.di.ProfileFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileCareerDestination
import com.example.alumni_connect_ai_redesign.feature.credentials.navigation.credentialsDestination
import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileDestination
import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileProfessionalDestination
import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileSkillsDestination
import com.example.alumni_connect_ai_redesign.feature.program.di.ProgramFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.recommendations.di.RecommendationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.recommendations.navigation.recommendationsDestination
import com.example.alumni_connect_ai_redesign.feature.program.navigation.programDetailDestination
import com.example.alumni_connect_ai_redesign.feature.register.di.RegisterFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.register.navigation.registerDestination
import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.settings.navigation.settingsDestination
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.di.StudentDashboardFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.navigation.studentDashboardDestination
import com.example.alumni_connect_ai_redesign.feature.registration.di.RegistrationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.registration.navigation.registrationDetailDestination
import com.example.alumni_connect_ai_redesign.feature.splash.di.SplashFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.splash.navigation.splashDestination
import com.example.alumni_connect_ai_redesign.feature.verify.di.VerifyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.verify.navigation.verifyConfirmedDestination
import com.example.alumni_connect_ai_redesign.feature.verify.navigation.verifyPendingDestination
import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies

/**
 * الرسم البياني الوحيد للتنقّل.
 *
 * البداية على شاشة البداية [AppRoutes.SPLASH]، وهي اللي بتقرر (بعد قراءة الجلسة)
 * هل المستخدم يروح لتسجيل الدخول ولا للمجتمع. شاشة البداية بتتشال من الـ back stack
 * عند الانتقال، فمفيش رجوع ليها.
 *
 * الحزم الجاهزة: الدخول (٠٢ و٠٣)، التسجيل (٠٤)، تأكيد البريد (٠٥ و٠٦)،
 * لوحة الخريج (٠٧)، الهويات (٠٨ و٠٩)، الفرص (١٠ و١١)، التقديم (١٢ و١٣)،
 * نشاطي (١٤)، تفاصيل البرنامج (١٥ و١٦)، وتسجيلي (١٧ و١٨).
 *
 * بعد الدخول (أو تأكيد البريد) الانتقال بيروح لـ[AppRoutes.MAIN]، وهو رسم فرعي
 * بتبدأ بـ[HOME] وبيضم التبويبات الخمسة. السبب: `popUpTo(HOME)` في تبديل
 * التبويبات لازم يلاقي HOME على الـ back stack، والرسم الفرعي بيضمن ده لأنه
 * بيدخل بنقطة بدايته. باقي الشاشات (التفاصيل، الخيط، الإعدادات، اللوحات)
 * مسجّلة بره الرسم ده، فبتتفتح فوق التبويب وترجع له بالـ back.
 *
 * التوصيات (١٩) والرؤى (٢٠) والسيرة (٢١ و٢٢) والمجتمع (٢٣ و٢٤ و٢٥ وخيطه ٢٦ و٢٧) بقوا
 * وجهات حقيقية. باقي التبويبات (ملفي) لسه وجهات مؤقتة ليها عنوان ورجوع.
 * ملفي المؤقت فيه وصلات تطوير مؤقتة للهويات ونشاطي والرؤى والسيرة، وبتتشال
 * كلها لما شاشة الملف الشخصي (٢١ في ترتيب الشاشات) تتبني.
 */
@Composable
fun AppNavHost(
    splashDependencies: SplashFeatureDependencies,
    entryDependencies: EntryFeatureDependencies,
    authDependencies: AuthFeatureDependencies,
    registerDependencies: RegisterFeatureDependencies,
    verifyDependencies: VerifyFeatureDependencies,
    homeDependencies: HomeFeatureDependencies,
    identitiesDependencies: IdentitiesFeatureDependencies,
    opportunitiesDependencies: OpportunitiesFeatureDependencies,
    applyDependencies: ApplyFeatureDependencies,
    applicationDependencies: ApplicationFeatureDependencies,
    activityDependencies: ActivityFeatureDependencies,
    programDependencies: ProgramFeatureDependencies,
    registrationDependencies: RegistrationFeatureDependencies,
    recommendationsDependencies: RecommendationsFeatureDependencies,
    insightsDependencies: InsightsFeatureDependencies,
    cvDependencies: CvFeatureDependencies,
    communityDependencies: CommunityFeatureDependencies,
    profileDependencies: ProfileFeatureDependencies,
    academicDependencies: AcademicFeatureDependencies,
    credentialsDependencies: CredentialsFeatureDependencies,
    notificationsDependencies: NotificationsFeatureDependencies,
    settingsDependencies: SettingsFeatureDependencies,
    studentDashboardDependencies: StudentDashboardFeatureDependencies,
    facultyDependencies: FacultyFeatureDependencies,
    companyDependencies: CompanyFeatureDependencies,
    adminDependencies: AdminFeatureDependencies,
    accountDependencies: AccountFeatureDependencies,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoutes.SPLASH
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        splashDestination(
            navController = navController,
            dependencies = splashDependencies
        )

        entryDestination(
            navController = navController,
            dependencies = entryDependencies
        )

        loginDestination(
            navController = navController,
            dependencies = authDependencies
        )

        registerDestination(
            navController = navController,
            dependencies = registerDependencies
        )

        verifyPendingDestination(
            navController = navController,
            dependencies = verifyDependencies
        )

        verifyConfirmedDestination(
            navController = navController,
            dependencies = verifyDependencies
        )


        // التبويبات الخمسة في رسم فرعي واحد: بيدخل من MAIN وبيرجع ليه، وHOME
        // هو نقطة بدايته فبيبقى دايماً على الـ back stack.
        navigation(
            startDestination = AppRoutes.HOME,
            route = AppRoutes.MAIN
        ) {
            homeDestination(
                navController = navController,
                dependencies = homeDependencies
            )
            opportunitiesDestination(
                navController = navController,
                dependencies = opportunitiesDependencies
            )
            communityDestination(
                navController = navController,
                dependencies = communityDependencies
            )
            recommendationsDestination(
                navController = navController,
                dependencies = recommendationsDependencies
            )
            profileDestination(
                navController = navController,
                dependencies = profileDependencies
            )
        }

        identitiesDestination(
            navController = navController,
            dependencies = identitiesDependencies
        )


        opportunityDetailDestination(
            navController = navController,
            dependencies = opportunitiesDependencies
        )

        applyDestination(
            navController = navController,
            dependencies = applyDependencies
        )

        applicationDetailDestination(
            navController = navController,
            dependencies = applicationDependencies
        )

        activityDestination(
            navController = navController,
            dependencies = activityDependencies
        )

        programDetailDestination(
            navController = navController,
            dependencies = programDependencies
        )

        registrationDetailDestination(
            navController = navController,
            dependencies = registrationDependencies
        )


        insightsDestination(
            navController = navController,
            dependencies = insightsDependencies
        )

        cvFilesDestination(
            navController = navController,
            dependencies = cvDependencies
        )

        cvSuggestionsDestination(
            navController = navController,
            dependencies = cvDependencies
        )


        createPostDestination(
            navController = navController,
            dependencies = communityDependencies
        )

        threadDestination(
            navController = navController,
            dependencies = communityDependencies
        )


        profileProfessionalDestination(
            navController = navController,
            dependencies = profileDependencies
        )

        profileSkillsDestination(
            navController = navController,
            dependencies = profileDependencies
        )

        profileCareerDestination(
            navController = navController,
            dependencies = profileDependencies
        )

        credentialsDestination(
            navController = navController,
            dependencies = credentialsDependencies
        )

        academicDestination(
            navController = navController,
            dependencies = academicDependencies
        )

        notificationsDestination(
            navController = navController,
            dependencies = notificationsDependencies
        )

        settingsDestination(
            navController = navController,
            dependencies = settingsDependencies
        )

        studentDashboardDestination(
            navController = navController,
            dependencies = studentDashboardDependencies
        )

        facultyDashboardDestination(
            navController = navController,
            dependencies = facultyDependencies
        )

        facultyAcademicDestination(
            navController = navController,
            dependencies = facultyDependencies
        )

        facultyProjectsDestination(
            navController = navController,
            dependencies = facultyDependencies
        )

        facultyProfileDestination(
            navController = navController,
            dependencies = facultyDependencies
        )

        companyDestinations(
            navController = navController,
            dependencies = companyDependencies
        )

        adminDestinations(
            navController = navController,
            dependencies = adminDependencies
        )
        accountActionsDestination(
            navController = navController,
            dependencies = accountDependencies
        )

    }
}
