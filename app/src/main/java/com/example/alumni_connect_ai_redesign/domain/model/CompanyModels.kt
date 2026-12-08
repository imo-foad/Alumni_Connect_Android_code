package com.example.alumni_connect_ai_redesign.domain.model

/**
 * حالة توثيق الشركة (إطارات ٣٩ و٤٠ و٤٢).
 *
 * الإطار ٤٢ بيعرض الحالات الأربع كشارات. النشر مفتوح للحالة [VERIFIED] بس
 * ([canPublish])، وده مصدر القاعدة لكل الشاشات.
 */
enum class CompanyVerification {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED;

    val canPublish: Boolean get() = this == VERIFIED
}

/**
 * دور المستخدم في الشركة (إطارات ٤٣ و٤٤).
 *
 * الدور جاي من السيرفر، والشاشة بتقرا الصلاحيات من هنا بدل ما تقارن بالأسماء.
 * "كمالك، يمكنك تعديل الوظائف وإغلاقها" (إطار ٤٥) بتحصر التعديل والإغلاق في
 * المالك؛ والمشاهد للقراءة فقط (إطارات ٤٤ و٥٠).
 */
enum class CompanyRole {
    OWNER,
    RECRUITER,
    VIEWER;

    val canManageTeam: Boolean get() = this == OWNER
    val canEditOpportunities: Boolean get() = this == OWNER
    val canCreateOpportunities: Boolean get() = this != VIEWER
    val canDecideApplicants: Boolean get() = this != VIEWER
}

/** التحقق + الدور — اللي كل شاشة محتاجاها عشان تقفل أو تفتح أزرارها. */
data class CompanyAccess(
    val verification: CompanyVerification,
    val role: CompanyRole
)

/** نوع حدث في "سجل التوثيق" (إطار ٤٢). */
enum class VerificationEventKind { CREATED, VERIFIED, REJECTED, SUSPENDED }

data class VerificationEvent(
    val kind: VerificationEventKind,
    val atEpochMillis: Long
)

/** ملف الشركة للقراءة فقط (إطار ٤٢). */
data class CompanyProfile(
    val id: String,
    val name: String,
    val initial: String,
    val sector: String,
    val city: String,
    val website: String?,
    val description: String,
    val verification: CompanyVerification,
    val role: CompanyRole,
    val history: List<VerificationEvent>
)

/** أرقام اللوحة الأربعة (إطار ٣٩). */
data class CompanyStats(
    val publishedCount: Int,
    val draftCount: Int,
    val teamCount: Int,
    val newApplicants: Int
)

data class CompanyDashboard(
    val profile: CompanyProfile,
    val stats: CompanyStats
)

/** مسودة إنشاء شركة (إطار ٤١): الاسم إلزامي، والوصف والموقع اختياريين. */
data class CompanyDraft(
    val name: String = "",
    val description: String = "",
    val website: String = ""
)

enum class CompanyFieldError { NAME_REQUIRED, WEBSITE_INVALID }

/** عضو في الفريق (إطار ٤٣). */
data class TeamMember(
    val userId: String,
    val name: String,
    val initial: String,
    val email: String,
    val role: CompanyRole
)

/** الفريق + دور اللي فاتح الشاشة ([myRole]) من السيرفر. */
data class CompanyTeam(
    val members: List<TeamMember>,
    val myRole: CompanyRole
) {
    val canManage: Boolean get() = myRole.canManageTeam
}

/**
 * مسودة إضافة عضو (إطار ٤٣): معرّف المستخدم UUID إلزامي، والدور RECRUITER أو
 * VIEWER فقط — المالك مش بيتضاف.
 */
data class NewMemberDraft(
    val userId: String = "",
    val role: CompanyRole = CompanyRole.RECRUITER
) {
    companion object {
        /** الأدوار المتاحة عند الإضافة، بنفس ترتيب الشريط المقسّم في التصميم. */
        val AssignableRoles: List<CompanyRole> = listOf(CompanyRole.RECRUITER, CompanyRole.VIEWER)
    }
}

enum class MemberFieldError { USER_ID_REQUIRED, USER_ID_INVALID, ROLE_NOT_ASSIGNABLE }
