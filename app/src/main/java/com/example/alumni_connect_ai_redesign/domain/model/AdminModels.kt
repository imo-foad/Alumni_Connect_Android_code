package com.example.alumni_connect_ai_redesign.domain.model

/** أرقام لوحة الإدارة الأربعة (إطار ٥١). */
data class AdminDashboard(
    val companiesToReview: Int,
    val openReports: Int,
    val deletionRequests: Int,
    val platformJobs: Int
)

/** قرار الأدمن على شركة (إطار ٥٢): توثيق أو رفض أو تعليق. */
enum class CompanyDecision { VERIFY, REJECT, SUSPEND }

/** شركة في طابور المراجعة (إطار ٥٢). */
data class ReviewCompany(
    val id: String,
    val name: String,
    val initial: String,
    val creatorName: String,
    val createdAtMillis: Long,
    val verification: CompanyVerification,
    val history: List<VerificationEvent>
)

/** قرار الأدمن على طلب هوية (إطار ٥٣). */
enum class IdentityDecision { APPROVE, REJECT }

/** طلب هوية تجريبية في الطابور (إطار ٥٣). [maskedRef] مخفي جزئيًا من السيرفر. */
data class IdentityRequest(
    val id: String,
    val kind: IdentityKind,
    val department: String,
    val graduationYear: Int?,
    val requestedAtMillis: Long,
    val maskedRef: String
)

enum class ReportReason { SPAM, HARASSMENT, MISINFORMATION, OTHER }

enum class ReportTarget { POST, COMMENT }

/** إجراء الإشراف. التصميم بيرسم الإخفاء والتجاهل؛ الإزالة موجودة في العقد. */
enum class ModerationAction { HIDE, REMOVE, DISMISS }

/** بلاغ في طابور الإشراف (إطار ٥٤). */
data class ModerationReport(
    val id: String,
    val reason: ReportReason,
    val target: ReportTarget,
    val reportCount: Int,
    val ageHours: Int,
    val excerpt: String
)

/** سطر في سجل الإشراف. [canRestore] لما المحتوى لسه مخفي. */
data class ModerationLogEntry(
    val id: String,
    val action: ModerationAction,
    val target: ReportTarget,
    val reason: String,
    val atMillis: Long,
    val canRestore: Boolean
)

enum class PlatformJobStatus { DRAFT, PUBLISHED, CLOSED }

/** وظيفة منصة (إطار ٥٥). النوع دايمًا JOB. */
data class PlatformJob(
    val id: String,
    val title: String,
    val description: String,
    val status: PlatformJobStatus,
    val applicantCount: Int
)

data class PlatformJobDraft(
    val title: String = "",
    val description: String = ""
)

enum class PlatformJobFieldError { TITLE_REQUIRED, DESCRIPTION_REQUIRED }

enum class DeletionDecision { APPROVE, REJECT }

/** طلب حذف حساب (إطار ٥٦). الطلب مجهول الاسم في التصميم، فمفيش غير رقمه وتاريخه. */
data class DeletionRequest(
    val id: String,
    val requestedAtMillis: Long
)

enum class AdminGrantAction { GRANT, REVOKE }

/** إيصال منح أو سحب صلاحية الأدمن. */
data class AdminGrantReceipt(
    val userId: String,
    val action: AdminGrantAction,
    val atMillis: Long
)

/** نقل مالك الشركة ونقل منشئها عمليتين مستقلتين (إطار ٥٧). */
enum class OwnershipKind { OWNER, CREATOR }

data class OwnershipTransferDraft(
    val companyId: String = "",
    val newUserId: String = "",
    val reason: String = ""
)

data class OwnershipReceipt(
    val companyId: String,
    val kind: OwnershipKind,
    val newUserId: String,
    val atMillis: Long
)

/** أخطاء حقول "السبب" و"المعرّف" المشتركة بين شاشات الأدمن. */
enum class ReasonError { REQUIRED, TOO_SHORT, TOO_LONG }

enum class UserIdError { REQUIRED, INVALID }

/**
 * حدود "السبب" المكتوبة في الإطارات: الإشراف ٥-١٠٠٠ (٥٤)، حذف الحساب والصلاحيات
 * ٨-١٠٠٠ (٥٦ و٥٧). قرارا الشركات والهويات (٥٢ و٥٣) مكتوب فيهما "إلزامي" بس، فاستخدمنا
 * ٥-١٠٠٠ (مستنتج). السيرفر بيتحقق بنفس الحدود.
 */
object AdminReasonLimits {
    const val DECISION_MIN = 5
    const val MODERATION_MIN = 5
    const val DELETION_MIN = 8
    const val PERMISSION_MIN = 8
    const val MAX = 1000
}
