package com.example.alumni_connect_ai_redesign.core.navigation

import android.net.Uri

/**
 * معرّفات المسارات الثابتة لكل الوجهات.
 *
 * الغرض: مصدر واحد للمسارات، عشان الشاشات ما تكتبش نصاً حراً. أي وجهة جديدة
 * بتتضاف هنا وفي [AppNavHost] فقط.
 *
 * مسارات تأكيد البريد بتاخد البريد كوسيط في المسار، ففيه دالتين بتبنوا المسار
 * النهائي بعد ترميز البريد ([Uri.encode]) — الاستخدام من الشاشات عن طريقهم
 * بس، مش بكتابة النص.
 */
object AppRoutes {
    /** شاشة البداية — نقطة الإقلاع الوحيدة. */
    const val SPLASH = "splash"

    const val SIGN_IN = "auth/sign-in"
    const val REGISTER = "auth/register"

    /** شاشة ٠٥ — بانتظار فتح رابط تأكيد البريد. */
    const val VERIFY_PENDING = "auth/verify/pending/{email}"

    /** شاشة ٠٦ — تم تأكيد البريد. */
    const val VERIFY_CONFIRMED = "auth/verify/confirmed/{email}"

    /** اسم وسيط البريد في المسارين. */
    const val VERIFY_EMAIL_ARG = "email"

    /**
     * الرسم الفرعي للتبويبات الخمسة.
     *
     * ده اللي شاشة البداية والدخول وتأكيد البريد بيروحوا له بعد النجاح، وبيتسجّل
     * كـ`navigation(startDestination = HOME, route = MAIN)`. أهميته إن HOME بيبقى
     * مضمون إنه على الـ back stack طول ما إحنا جوه التبويبات، فالتبديل بينها
     * بيعمل `popUpTo(HOME)` على وجهة موجودة فعلاً.
     */
    const val MAIN = "main"

    /** قرار ما بعد الدخول: بيجيب هويات الحساب وبيوجّه (هوية واحدة لصفحتها، أكتر لشاشة الهويات). */
    const val ENTRY = "entry"

    /** لوحة الخريج — تبويب "الرئيسية". */
    const val HOME = "home"

    /** الهويات الموثّقة (الإطارين ٠٨ و٠٩). */
    const val IDENTITIES = "identities"

    /** تبويب "الفرص" — قائمة الفرص (الإطار ١٠). */
    const val OPPORTUNITIES = "opportunities"

    /** تفاصيل الفرصة (الإطار ١١) — معرّف الفرصة وسيط في المسار. */
    const val OPPORTUNITY_DETAIL = "opportunities/{opportunityId}"

    /** اسم وسيط معرّف الفرصة. */
    const val OPPORTUNITY_ID_ARG = "opportunityId"

    /** مسار التقديم على فرصة (الإطار ١٢ وحزمة التقديم). */
    const val APPLY = "apply/{opportunityId}"

    /** نشاطي (الإطار ١٤) — طلباتي / تسجيلاتي / المحفوظة. */
    const val ACTIVITY = "activity"

    /** تفاصيل البرنامج (الإطارين ١٥ و١٦) — معرّف البرنامج وسيط في المسار. */
    const val PROGRAM_DETAIL = "programs/{programId}"

    /** اسم وسيط معرّف البرنامج. */
    const val PROGRAM_ID_ARG = "programId"

    /** تسجيلي (الإطارين ١٧ و١٨) — معرّف التسجيل وسيط في المسار. */
    const val REGISTRATION_DETAIL = "registrations/{registrationId}"

    /** اسم وسيط معرّف التسجيل. */
    const val REGISTRATION_ID_ARG = "registrationId"

    /** تبويب "الاجتماعي" — تغذية المجتمع (الإطار ٢٣). */
    const val COMMUNITY = "community"

    /** إنشاء منشور (الإطار ٢٥). */
    const val CREATE_POST = "community/create"

    /** خيط المنشور (الإطاران ٢٦ و٢٧) — معرّف المنشور وسيط في المسار. */
    const val THREAD = "community/{postId}/thread"

    /** اسم وسيط معرّف المنشور في مسار الخيط. */
    const val THREAD_POST_ID_ARG = "postId"

    /** تبويب "التوصيات". */
    const val RECOMMENDATIONS = "recommendations"

    /** سيري الذاتية (الإطار ٢١). */
    const val CV_FILES = "cv"

    /** اقتراحات السيرة (الإطار ٢٢) — معرّف الملف وسيط في المسار. */
    const val CV_SUGGESTIONS = "cv/suggestions/{cvId}"

    /** اسم وسيط معرّف ملف السيرة. */
    const val CV_ID_ARG = "cvId"

    /** رؤى مهنية (الإطار ٢٠). */
    const val INSIGHTS = "insights"

    /** تبويب "ملفي" — الملف الشخصي (الإطاران ٢٨ و٢٩). */
    const val PROFILE = "profile"

    /** الملف المهني (الإطار ٣٠). */
    const val PROFILE_PROFESSIONAL = "profile/professional"

    /** المهارات (الإطار ٣١). */
    const val PROFILE_SKILLS = "profile/skills"

    /** المسار الوظيفي (الإطار ٣٢). */
    const val PROFILE_CAREER = "profile/career"

    /**
     * الشهادات والدورات — تبويبان من الإطار ٣٣.
     * الصف اللي بيفتح المسار ده مش في التصميم (٢٨) واتضاف بنفس عناصر الصفوف.
     */
    const val PROFILE_CREDENTIALS = "profile/credentials"

    /** الإنجازات (الإطار ٣٣). */

    /** المعلومات الأكاديمية (الإطار ٣٤) — للقراءة فقط. */
    const val PROFILE_ACADEMIC = "profile/academic"

    /** الإعدادات: اللغة والخصوصية والحساب (الإطار ٣٦). */
    const val SETTINGS = "settings"
    const val ACCOUNT_ACTIONS = "account/actions"

    /** لوحة الطالب (الإطار ٣٧) — المسار المختلف لهوية الطالب. */
    const val STUDENT_DASHBOARD = "dashboard/student"

    /** لوحة هيئة التدريس (الإطار ٣٨) — المسار المختلف لهوية الهيئة. */
    const val DASHBOARD_FACULTY = "dashboard/faculty"

    /** السجل الأكاديمي لعضو هيئة التدريس (شاشة مش في التصميم). */
    const val FACULTY_ACADEMIC = "faculty/academic"

    /** مشاريع التخرج تحت الإشراف (شاشة مش في التصميم). */
    const val FACULTY_PROJECTS = "faculty/projects"

    /** صفحة "ملفي" لهيئة التدريس (شاشة مش في التصميم). */
    const val FACULTY_PROFILE = "faculty/profile"

    /** الإشعارات (الإطار ٣٥). */
    const val NOTIFICATIONS = "notifications"

    /** تفاصيل الطلب / سجل الحالات (الإطار ١٣). */
    const val APPLICATION_DETAIL = "applications/{applicationId}"

    /** اسم وسيط معرّف الطلب. */
    const val APPLICATION_ID_ARG = "applicationId"

    /** لوحة الشركة (الإطارين ٣٩ و٤٠). */
    const val COMPANY_DASHBOARD = "company/dashboard"

    /** إنشاء شركة (الإطار ٤١). */
    const val COMPANY_NEW = "company/new"

    /** ملف الشركة والتوثيق (الإطار ٤٢). */
    const val COMPANY_PROFILE = "company/profile"

    /** فريق الشركة (الإطارين ٤٣ و٤٤). */
    const val COMPANY_TEAM = "company/team"

    /** فرص الشركة (الإطار ٤٥). */
    const val COMPANY_OPPORTUNITIES = "company/opportunities"

    /** إنشاء فرصة (الإطارين ٤٦ و٤٧). */
    const val COMPANY_OPPORTUNITY_NEW = "company/opportunities/new"

    /** تعديل أو عرض فرصة شركة (من زر "تعديل" و"عرض التفاصيل" في الإطار ٤٥). */
    const val COMPANY_OPPORTUNITY_EDIT = "company/opportunities/{opportunityId}/edit"

    /** متقدمو الشركة كلها (الإطارين ٤٨ و٤٩). */
    const val COMPANY_APPLICANTS = "company/applicants"

    /** تفاصيل متقدم وقرار الشركة (الإطار ٥٠). */
    const val COMPANY_APPLICANT = "company/applicants/{applicantId}"

    /** اسم وسيط معرّف المتقدم. */
    const val APPLICANT_ID_ARG = "applicantId"

    /** لوحة الإدارة (الإطار ٥١). */
    const val ADMIN_DASHBOARD = "admin/dashboard"

    /** مراجعة الشركات (الإطار ٥٢). */
    const val ADMIN_COMPANIES = "admin/companies"

    /** مراجعة الهويات (الإطار ٥٣). */
    const val ADMIN_IDENTITIES = "admin/identities"

    /** الإشراف الاجتماعي (الإطار ٥٤). */
    const val ADMIN_MODERATION = "admin/moderation"

    /** الصلاحيات والملكية (الإطار ٥٧). */
    const val ADMIN_PERMISSIONS = "admin/permissions"

    /** وظائف المنصة (الإطار ٥٥). */
    const val ADMIN_JOBS = "admin/jobs"

    /** وظيفة منصة جديدة (من "وظيفة جديدة" في الإطار ٥٥؛ مفيش إطار للنموذج). */
    const val ADMIN_JOB_NEW = "admin/jobs/new"

    /** تعديل مسودة وظيفة منصة (من "تعديل المسودة" في الإطار ٥٥). */
    const val ADMIN_JOB_EDIT = "admin/jobs/{jobId}/edit"

    /** اسم وسيط معرّف وظيفة المنصة. */
    const val ADMIN_JOB_ID_ARG = "jobId"

    /** طلبات حذف الحساب (الإطار ٥٦). */
    const val ADMIN_DELETIONS = "admin/deletions"

    /** نقل ملكية شركة (من "فتح" في الإطار ٥٧؛ مفيش إطار للنموذج). */
    const val ADMIN_OWNERSHIP = "admin/ownership/{kind}"

    /** اسم وسيط نوع النقل (OWNER أو CREATOR). */
    const val ADMIN_KIND_ARG = "kind"

    fun adminJobEdit(jobId: String): String = "admin/jobs/$jobId/edit"

    fun adminOwnership(kind: String): String = "admin/ownership/$kind"

    /** مسار تعديل أو عرض فرصة شركة معيّنة. */
    fun companyOpportunityEdit(opportunityId: String): String =
        "company/opportunities/${Uri.encode(opportunityId)}/edit"

    /** مسار متقدم معيّن. */
    fun companyApplicant(applicantId: String): String =
        "company/applicants/${Uri.encode(applicantId)}"

    /** مسار خيط منشور معيّن. */
    fun thread(postId: String): String = "community/${Uri.encode(postId)}/thread"

    /** مسار تفاصيل فرصة معيّنة. */
    fun opportunityDetail(opportunityId: String): String =
        "opportunities/${Uri.encode(opportunityId)}"

    /** مسار التقديم على فرصة معيّنة. */
    fun opportunityApply(opportunityId: String): String = "apply/${Uri.encode(opportunityId)}"

    /** مسار تفاصيل طلب معيّن. */
    fun applicationDetail(applicationId: String): String =
        "applications/${Uri.encode(applicationId)}"

    /** مسار اقتراحات ملف سيرة معيّن. */
    fun cvSuggestions(cvId: String): String = "cv/suggestions/${Uri.encode(cvId)}"

    /** مسار تفاصيل برنامج معيّن. */
    fun programDetail(programId: String): String = "programs/${Uri.encode(programId)}"

    /** مسار تسجيل معيّن. */
    fun registrationDetail(registrationId: String): String =
        "registrations/${Uri.encode(registrationId)}"

    /** مسار شاشة ٠٥ لبريد معيّن. */
    fun verifyPending(email: String): String = "auth/verify/pending/${Uri.encode(email)}"

    /** مسار شاشة ٠٦ لبريد معيّن. */
    fun verifyConfirmed(email: String): String = "auth/verify/confirmed/${Uri.encode(email)}"

    /** كل المسارات المعروفة، مفيدة في اختبارات التسجيل. */
    val all: Set<String> = setOf(
        SPLASH,
        ENTRY,
        SIGN_IN,
        REGISTER,
        VERIFY_PENDING,
        VERIFY_CONFIRMED,
        MAIN,
        HOME,
        IDENTITIES,
        OPPORTUNITIES,
        OPPORTUNITY_DETAIL,
        APPLY,
        APPLICATION_DETAIL,
        COMMUNITY,
        RECOMMENDATIONS,
        PROFILE,
        PROFILE_PROFESSIONAL,
        PROFILE_SKILLS,
        PROFILE_CAREER,
        PROFILE_CREDENTIALS,
        PROFILE_ACADEMIC,
        SETTINGS,
        STUDENT_DASHBOARD,
        DASHBOARD_FACULTY,
        FACULTY_ACADEMIC,
        FACULTY_PROJECTS,
        FACULTY_PROFILE,
        NOTIFICATIONS,
        ACTIVITY,
        PROGRAM_DETAIL,
        REGISTRATION_DETAIL,
        INSIGHTS,
        CV_FILES,
        CV_SUGGESTIONS,
        CREATE_POST,
        THREAD,
        COMPANY_DASHBOARD,
        COMPANY_NEW,
        COMPANY_PROFILE,
        COMPANY_TEAM,
        COMPANY_OPPORTUNITIES,
        COMPANY_OPPORTUNITY_NEW,
        COMPANY_OPPORTUNITY_EDIT,
        COMPANY_APPLICANTS,
        COMPANY_APPLICANT,
        ADMIN_DASHBOARD,
        ADMIN_COMPANIES,
        ADMIN_IDENTITIES,
        ADMIN_MODERATION,
        ADMIN_PERMISSIONS,
        ADMIN_JOBS,
        ADMIN_JOB_NEW,
        ADMIN_JOB_EDIT,
        ADMIN_DELETIONS,
        ADMIN_OWNERSHIP
    )
}
