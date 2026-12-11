package com.example.alumni_connect_ai_redesign.core.di

import android.content.Context
import com.example.alumni_connect_ai_redesign.BuildConfig
import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.SystemAppClock
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.core.network.UrlConnectionTransport
import com.example.alumni_connect_ai_redesign.core.security.KeystoreTokenStore
import com.example.alumni_connect_ai_redesign.core.security.JwtClaims
import com.example.alumni_connect_ai_redesign.data.remote.ContentUriMediaSource
import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealActivityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealApplicationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProgramRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealIdentityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealStudentDashboardRepository
import com.example.alumni_connect_ai_redesign.data.session.DefaultSessionRepository
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.data.session.SupabaseTokenRefresher
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.DefaultAppDispatchers
import com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences
import com.example.alumni_connect_ai_redesign.core.localization.SharedPreferencesLanguagePreferences
import com.example.alumni_connect_ai_redesign.data.repository.FakeAcademicRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeActivityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicationRepository
import com.example.alumni_connect_ai_redesign.data.repository.DemoAccount
import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommentRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCvRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicantRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminDashboardRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminDeletionRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminModerationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminPermissionRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAdminPlatformJobRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminDashboardRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminModerationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminPlatformJobRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminDeletionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminPermissionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeAdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyTeamRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealApplicantRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCompanyRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCompanyTeamRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeFacultyRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealFacultyRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeIdentityRepository
import com.example.alumni_connect_ai_redesign.core.platform.ContentResolverCvReader
import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCvRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealInsightRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealNotificationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealRecommendationRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeNotificationRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProgramRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeRecommendationRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeSettingsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeStudentDashboardRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository
import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AccountEntryRepository
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository
import com.example.alumni_connect_ai_redesign.domain.repository.MediaByteSource
import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository
import com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache
import com.example.alumni_connect_ai_redesign.data.repository.RealCommentRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCommunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealAcademicRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealSettingsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProjectsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/**
 * جذر التركيب اليدوي.
 *
 * ليه مش Hilt؟ المشروع لسه في بدايته وعدد الاعتماديات محدود؛ إضافة معالج
 * تعليقات توضيحية وkapt/KSP كاملين دلوقتي بتزيد وقت البناء والتعقيد بدون فايدة.
 * لما عدد الاعتماديات يكبر، الحد ده هو المكان الوحيد اللي هيتغيّر.
 *
 * كل شيء `lazy` عشان بدء التطبيق ما يفتحش تخزين ولا شبكة إلا عند أول استخدام.
 *
 * [sessionRepository] و[authRepository] دلوقتي تنفيذين في الذاكرة. لما الباك إند
 * يتوصل، بنكتب `DefaultSessionRepository` و`SupabaseAuthRepository` بنفس العقود
 * وبنبدّلهم هنا في سطرين — ولا شاشة ولا ViewModel هيتغيّر.
 */
interface AppContainer {
    val dispatchers: AppDispatchers
    val authRepository: AuthRepository

    /** true = التطبيق شغال على المستودعات الوهمية (مفيش SUPABASE_URL/مفتاح وقت البناء). */
    val isDemoData: Boolean

    val sessionRepository: SessionRepository

    /** بيانات آخر تسجيل مستني تأكيد البريد — في الذاكرة، بتستخدمها شاشة ٠٥. */
    val pendingRegistrationStore: PendingRegistrationStore
    val homeRepository: HomeRepository
    val identityRepository: IdentityRepository
    val accountEntryRepository: AccountEntryRepository
    val opportunityRepository: OpportunityRepository
    val applicationRepository: ApplicationRepository
    val activityRepository: ActivityRepository
    val programRepository: ProgramRepository
    val recommendationRepository: RecommendationRepository
    val insightRepository: InsightRepository
    val cvRepository: CvRepository
    val communityRepository: CommunityRepository
    val commentRepository: CommentRepository
    val profileRepository: ProfileRepository
    val academicRepository: AcademicRepository

    /** الإنجازات — الشهادات والدورات (الإطار ٣٣). */
    val credentialsRepository: CredentialsRepository

    /** المشاريع — التبويب الأول من الإطار ٣٣. */
    val projectsRepository: ProjectsRepository
    val notificationRepository: NotificationRepository
    val settingsRepository: SettingsRepository
    val studentDashboardRepository: StudentDashboardRepository
    val facultyRepository: FacultyRepository
    val companyRepository: CompanyRepository
    val companyAccessRepository: CompanyAccessRepository
    val companyTeamRepository: CompanyTeamRepository
    val companyOpportunityRepository: CompanyOpportunityRepository
    val applicantRepository: ApplicantRepository
    val adminDashboardRepository: AdminDashboardRepository
    val adminCompanyReviewRepository: AdminCompanyReviewRepository
    val adminIdentityReviewRepository: AdminIdentityReviewRepository
    val adminModerationRepository: AdminModerationRepository
    val adminPlatformJobRepository: AdminPlatformJobRepository
    val adminDeletionRepository: AdminDeletionRepository
    val adminPermissionRepository: AdminPermissionRepository
    val adminOwnershipRepository: AdminOwnershipRepository
    val languagePreferences: LanguagePreferences
}

class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext: Context = context.applicationContext

    override val dispatchers: AppDispatchers = DefaultAppDispatchers()

    /** ديمو: الدخول بيكتب البريد هنا والهويات بتقرأه. نفس الكائن للاتنين. */
    private val demoAccount = DemoAccount()

    /**
     * الدخول والهويات الحقيقيين على Supabase المحلي: بيشتغلوا بس لو `SUPABASE_URL`
     * و`SUPABASE_ANON_KEY` متظبطين (BuildConfig). غير كده كل حاجة وهمية زي الأول.
     */
    private val supabase: SupabaseConfig? by lazy {
        SupabaseConfig.fromBuildValues(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)
    }

    private val clock: AppClock = SystemAppClock()

    private val apiClient: ApiClient by lazy {
        ApiClient(requireNotNull(supabase), UrlConnectionTransport(timeoutMillis = 60_000)) {
            sessionRepository.currentAccessToken()
        }
    }

    private val realIdentityRepository: RealIdentityRepository? by lazy {
        if (supabase == null) null else RealIdentityRepository(apiClient, dispatchers)
    }

    override val authRepository: AuthRepository by lazy {
        val fake = FakeAuthRepository(dispatchers = dispatchers, demoAccount = demoAccount)
        if (supabase == null) fake else RealAuthRepository(apiClient, clock, dispatchers, fake)
    }

    /**
     * نفس شرط اختيار المستودعات الوهمية. الشريط اللي فوق الشاشات بيقرأه، عشان
     * نسخة اتكتبت من غير SUPABASE_URL تبان إنها تجريبية بدل ما تبان حقيقية.
     */
    override val isDemoData: Boolean
        get() = supabase == null

    override val pendingRegistrationStore: PendingRegistrationStore = PendingRegistrationStore()

    override val sessionRepository: SessionRepository by lazy {
        if (supabase == null) {
            FakeSessionRepository(dispatchers = dispatchers)
        } else {
            DefaultSessionRepository(
                store = KeystoreTokenStore(appContext),
                clock = clock,
                refresher = SupabaseTokenRefresher(apiClient, clock, dispatchers),
                dispatchers = dispatchers,
                onCleared = { realIdentityRepository?.reset() }
            )
        }
    }

    /**
     * لوحة الخريج — الحالة الافتراضية بتطابق الإطار ٠٧.
     * لتجربة حالات تانية بدّل `scenario` لـ `HomeScenario.NEW_PROFILE` أو
     * `HomeScenario.EMPTY` أو `HomeScenario.ERROR`.
     */
    override val homeRepository: HomeRepository by lazy {
        if (supabase == null) {
            FakeHomeRepository(dispatchers = dispatchers)
        } else {
            RealHomeRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /** نداءات الجداول والـ RPC المشتركة بين المستودعات الحقيقية. */
    private val backend: BackendGateway by lazy { BackendGateway(apiClient, dispatchers) }

    /**
     * الهويات — الحالة الافتراضية بتطابق الإطار ٠٨ (هويتان).
     * لتجربة الشاشة الفاضية بدّل `scenario` لـ `IdentityScenario.NONE`،
     * أو `IdentityScenario.ERROR` لحالة الخطأ.
     */
    private val fakeIdentityRepository: FakeIdentityRepository by lazy {
        FakeIdentityRepository(dispatchers = dispatchers, demoAccount = demoAccount)
    }

    override val identityRepository: IdentityRepository
        get() = realIdentityRepository ?: fakeIdentityRepository

    /** نفس الكائن، عشان الهوية النشطة في الدخول وفي شاشة الهويات تتطابق. */
    override val accountEntryRepository: AccountEntryRepository
        get() = realIdentityRepository ?: fakeIdentityRepository

    /**
     * الفرص — الحالة الافتراضية بتطابق الإطارين ١٠ و١١.
     * لتجربة القائمة الفاضية بدّل `scenario` لـ `OpportunityScenario.EMPTY`،
     * أو `OpportunityScenario.ERROR` لحالة الخطأ.
     */
    override val opportunityRepository: OpportunityRepository by lazy {
        if (supabase == null) {
            FakeOpportunityRepository(dispatchers = dispatchers)
        } else {
            RealOpportunityRepository(
                api = apiClient,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },
                clock = clock,
                dispatchers = dispatchers
            )
        }
    }

    /**
     * التقديم — بيانات الإطارين ١٢ و١٣.
     * لتجربة مكتبة سير فاضية بدّل `scenario` لـ `ApplicationScenario.NO_CV`،
     * أو `ApplicationScenario.ERROR` لحالة الخطأ، أو `requiresCv = true`
     * عشان السيرة تبقى إلزامية.
     */
    override val applicationRepository: ApplicationRepository by lazy {
        if (supabase == null) {
            FakeApplicationRepository(dispatchers = dispatchers)
        } else {
            RealApplicationRepository(gateway = backend)
        }
    }

    /**
     * نشاطي — بيانات الإطار ١٤.
     * لتجربة الحالة الفاضية بدّل `scenario` لـ `ActivityScenario.EMPTY`،
     * أو `ActivityScenario.ERROR` لحالة الخطأ.
     */
    override val activityRepository: ActivityRepository by lazy {
        if (supabase == null) {
            FakeActivityRepository(dispatchers = dispatchers)
        } else {
            RealActivityRepository(gateway = backend)
        }
    }

    /**
     * البرامج والتسجيلات — بيانات الإطارين ١٥ و١٧ (مسجّل).
     * لتجربة قائمة الانتظار (١٦ و١٨) بدّل `scenario` لـ `ProgramScenario.WAITLISTED`،
     * أو `ProgramScenario.ERROR` لحالة الخطأ.
     */
    override val programRepository: ProgramRepository by lazy {
        if (supabase == null) {
            FakeProgramRepository(dispatchers = dispatchers)
        } else {
            RealProgramRepository(gateway = backend, clock = clock)
        }
    }

    /**
     * التوصيات (١٩) — الحالة الافتراضية بتطابق الإطار.
     * لتجربة القائمة الفاضية بدّل `scenario` لـ `RecommendationScenario.EMPTY`،
     * أو `RecommendationScenario.ERROR` لحالة الخطأ.
     */
    override val recommendationRepository: RecommendationRepository by lazy {
        if (supabase == null) {
            FakeRecommendationRepository(dispatchers = dispatchers)
        } else {
            RealRecommendationRepository(gateway = backend)
        }
    }

    /**
     * الرؤى المهنية (٢٠) — أرقام الإطار.
     * لتجربة الحالة الفاضية بدّل `scenario` لـ `InsightScenario.EMPTY`،
     * أو `InsightScenario.ERROR` لحالة الخطأ.
     */
    override val insightRepository: InsightRepository by lazy {
        if (supabase == null) {
            FakeInsightRepository(dispatchers = dispatchers)
        } else {
            RealInsightRepository(gateway = backend, clock = clock)
        }
    }

    /**
     * السيرة الذاتية (٢١ و٢٢) — ملفان وأربع اقتراحات زي الإطارين.
     * لتجربة القائمة الفاضية بدّل `scenario` لـ `CvScenario.EMPTY`،
     * أو `CvScenario.ERROR` لحالة الخطأ.
     */
    override val cvRepository: CvRepository by lazy {
        if (supabase == null) {
            FakeCvRepository(dispatchers = dispatchers)
        } else {
            RealCvRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },
                reader = ContentResolverCvReader(appContext),
                dispatchers = dispatchers
            )
        }
    }

    /**
     * المجتمع (٢٣ و٢٤ و٢٥) — تغذية بست منشورات على صفحتين، وبطاقة إنجاز،
     * وهويتان للنشر. لتجربة الحالة الفاضية بدّل `scenario` لـ
     * `CommunityScenario.EMPTY`، أو `CommunityScenario.ERROR` لحالة الخطأ.
     */
    override val communityRepository: CommunityRepository by lazy {
        if (supabase == null) {
            FakeCommunityRepository(dispatchers = dispatchers)
        } else {
            realCommunityRepository
        }
    }

    /** نسخة واحدة عشان التغذية والخيط يتشاركوا كاش المنشورات والهويات. */
    private val mediaByteSource: MediaByteSource by lazy {
        ContentUriMediaSource(appContext)
    }

    private val realCommunityRepository: RealCommunityRepository by lazy {
        RealCommunityRepository(gateway = backend, cache = socialPostCache,
            mediaSource = mediaByteSource)
    }

    private val socialPostCache: SocialPostCache by lazy { SocialPostCache() }

    /**
     * خيط المنشور — الحالة الافتراضية بتطابق الإطار ٢٦ (٥ تعليقات ورد واحد).
     * لتجربة الحالات التانية بدّل `scenario` لـ `CommentScenario.EMPTY`
     * أو `CommentScenario.ERROR`.
     */
    override val commentRepository: CommentRepository by lazy {
        if (supabase == null) {
            FakeCommentRepository(dispatchers = dispatchers)
        } else {
            RealCommentRepository(
                gateway = backend,
                posts = socialPostCache,
                actors = { realCommunityRepository.loadedActors() }
            )
        }
    }

    /**
     * الملف الشخصي — الحالة الافتراضية بتطابق الإطارات ٢٨ و٣٠–٣٣.
     * لتجربة حالة الصورة المخفية (٢٩) بدّل `scenario` لـ
     * `ProfileScenario.HIDDEN_PHOTO`، أو `ProfileScenario.EMPTY` للحالة الفاضية،
     * أو `ProfileScenario.ERROR` لحالة الخطأ.
     */
    override val profileRepository: ProfileRepository by lazy {
        if (supabase == null) {
            FakeProfileRepository(dispatchers = dispatchers)
        } else {
            RealProfileRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * المعلومات الأكاديمية (٣٤) — بيانات الإطار نفسه.
     * لتجربة حالة الخطأ بدّل `scenario` لـ `AcademicScenario.ERROR`.
     */
    override val academicRepository: AcademicRepository by lazy {
        if (supabase == null) {
            FakeAcademicRepository(dispatchers = dispatchers)
        } else {
            RealAcademicRepository(gateway = backend)
        }
    }

    /**
     * الإشعارات (٣٥) — ثلاث النهاردة غير مقروءة واثنان إمبارح مقروءة.
     * للحالة الفاضية بدّل `scenario` لـ `NotificationScenario.EMPTY`،
     * أو `NotificationScenario.ERROR` لحالة الخطأ.
     */
    override val notificationRepository: NotificationRepository by lazy {
        if (supabase == null) {
            FakeNotificationRepository(dispatchers = dispatchers)
        } else {
            RealNotificationRepository(gateway = backend)
        }
    }

    /**
     * الشهادات والدورات — شهادة ودورة زي التصميم.
     * للحالة الفاضية بدّل `scenario` لـ `CredentialsScenario.EMPTY`،
     * أو `CredentialsScenario.ERROR` لحالة الخطأ.
     */
    override val credentialsRepository: CredentialsRepository by lazy {
        if (supabase == null) {
            FakeCredentialsRepository(dispatchers = dispatchers)
        } else {
            RealCredentialsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * المشاريع (٣٣) — مشروعين زي التصميم.
     * للحالة الفاضية بدّل `scenario` لـ `ProjectScenario.EMPTY`،
     * أو `ProjectScenario.ERROR` لحالة الخطأ.
     */
    override val projectsRepository: ProjectsRepository by lazy {
        if (supabase == null) {
            FakeProjectsRepository(dispatchers = dispatchers)
        } else {
            RealProjectsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * الإعدادات (٣٦) — مفاتيح الخصوصية الافتراضية زي الإطار.
     * لتجربة حالة الخطأ بدّل `scenario` لـ `SettingsScenario.ERROR`.
     */
    override val settingsRepository: SettingsRepository by lazy {
        if (supabase == null) {
            FakeSettingsRepository(dispatchers = dispatchers)
        } else {
            RealSettingsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },
                clock = clock
            )
        }
    }

    /**
     * لوحة الطالب (٣٧) — أرقام الإطار.
     * لتجربة حالة الخطأ بدّل `scenario` لـ `StudentDashboardScenario.ERROR`.
     */
    override val studentDashboardRepository: StudentDashboardRepository by lazy {
        if (supabase == null) {
            FakeStudentDashboardRepository(dispatchers = dispatchers)
        } else {
            RealStudentDashboardRepository(gateway = backend)
        }
    }

    /**
     * هيئة التدريس (٣٨) — سجل الإطار وثلاثة مشاريع.
     * للحالة الفاضية بدّل `scenario` لـ `FacultyScenario.EMPTY`، أو
     * `FacultyScenario.ERROR` لحالة الخطأ.
     */
    override val facultyRepository: FacultyRepository by lazy {
        if (supabase == null) {
            FakeFacultyRepository(dispatchers = dispatchers)
        } else {
            RealFacultyRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * الشركة (٣٩-٥٠): Supabase لو في إعداد، وإلا الـFake (بيانات الإطارات).
     * لتجربة حالات الـFake بدّل `scenario` في كل واحد منهم.
     */
    private val fakeCompanyRepository: FakeCompanyRepository by lazy {
        FakeCompanyRepository(dispatchers = dispatchers)
    }

    private val realCompanyRepository: RealCompanyRepository by lazy {
        RealCompanyRepository(
            gateway = backend,
            currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
        )
    }

    override val companyRepository: CompanyRepository
        get() = if (supabase == null) fakeCompanyRepository else realCompanyRepository

    /** نفس الكائن بتاع [companyRepository]: التحقق والدور من نفس الشركة. */
    override val companyAccessRepository: CompanyAccessRepository
        get() = if (supabase == null) fakeCompanyRepository else realCompanyRepository

    override val companyTeamRepository: CompanyTeamRepository by lazy {
        if (supabase == null) {
            FakeCompanyTeamRepository(dispatchers = dispatchers)
        } else {
            RealCompanyTeamRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    override val companyOpportunityRepository: CompanyOpportunityRepository by lazy {
        if (supabase == null) {
            FakeCompanyOpportunityRepository(dispatchers = dispatchers)
        } else {
            RealCompanyOpportunityRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    override val applicantRepository: ApplicantRepository by lazy {
        if (supabase == null) {
            FakeApplicantRepository(dispatchers = dispatchers)
        } else {
            RealApplicantRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }


    /**
     * الإدارة (٥١-٥٧): كل طابور وقرار محميّ بـRPC يتحقق من دور الأدمن في PostgreSQL.
     * بنحتفظ بالـFake فقط لما إعداد Supabase مش موجود، بنفس سياسة باقي التطبيق.
     */
    override val adminDashboardRepository: AdminDashboardRepository by lazy {
        if (supabase == null) FakeAdminDashboardRepository(dispatchers = dispatchers)
        else RealAdminDashboardRepository(gateway = backend, dispatchers = dispatchers)
    }

    override val adminCompanyReviewRepository: AdminCompanyReviewRepository by lazy {
        if (supabase == null) FakeAdminCompanyReviewRepository(dispatchers = dispatchers)
        else RealAdminCompanyReviewRepository(gateway = backend, dispatchers = dispatchers)
    }

    override val adminIdentityReviewRepository: AdminIdentityReviewRepository by lazy {
        if (supabase == null) FakeAdminIdentityReviewRepository(dispatchers = dispatchers)
        else RealAdminIdentityReviewRepository(gateway = backend, dispatchers = dispatchers)
    }

    override val adminModerationRepository: AdminModerationRepository by lazy {
        if (supabase == null) FakeAdminModerationRepository(dispatchers = dispatchers)
        else RealAdminModerationRepository(gateway = backend, dispatchers = dispatchers, clock = clock)
    }

    override val adminPlatformJobRepository: AdminPlatformJobRepository by lazy {
        if (supabase == null) FakeAdminPlatformJobRepository(dispatchers = dispatchers)
        else RealAdminPlatformJobRepository(gateway = backend, dispatchers = dispatchers)
    }

    override val adminDeletionRepository: AdminDeletionRepository by lazy {
        if (supabase == null) FakeAdminDeletionRepository(dispatchers = dispatchers)
        else RealAdminDeletionRepository(gateway = backend, dispatchers = dispatchers)
    }

    override val adminPermissionRepository: AdminPermissionRepository by lazy {
        if (supabase == null) FakeAdminPermissionRepository(dispatchers = dispatchers)
        else RealAdminPermissionRepository(gateway = backend, dispatchers = dispatchers, clock = clock)
    }

    override val adminOwnershipRepository: AdminOwnershipRepository by lazy {
        if (supabase == null) FakeAdminOwnershipRepository(dispatchers = dispatchers)
        else RealAdminOwnershipRepository(gateway = backend, dispatchers = dispatchers, clock = clock)
    }

    override val languagePreferences: LanguagePreferences by lazy {
        SharedPreferencesLanguagePreferences(
            appContext.getSharedPreferences(USER_PREFERENCES, Context.MODE_PRIVATE)
        )
    }

    private companion object {
        /** تفضيلات عادية غير حساسة (اللغة، إلخ). */
        const val USER_PREFERENCES = "alumni_connect_user"
    }
}
