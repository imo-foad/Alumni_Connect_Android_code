package com.example.alumni_connect_ai_redesign.domain.model

/** حالة الطلب كما يسجّلها النظام (شاشة ١٣). */
enum class ApplicationStatus { SUBMITTED, UNDER_REVIEW, SHORTLISTED, INTERVIEW, ACCEPTED, REJECTED, WITHDRAWN }

/**
 * سيرة ذاتية في مكتبة المستخدم (شاشة ١٢).
 *
 * [isActive] هي السيرة النشطة اللي بيتكتب جانبها "نشطة"، و[isParsed] معناها
 * إن الملف اتحلل؛ لو مش متحلل الشاشة بتكتب "لم تُحلَّل" زي المستند.
 */
data class CvDocument(
    val id: String,
    val fileName: String,
    val uploadedAtEpochMillis: Long,
    val sizeKb: Int,
    val isActive: Boolean,
    val isParsed: Boolean
)

/** حدث في سجل الحالات: الحالة ووقتها. */
data class ApplicationEvent(
    val status: ApplicationStatus,
    val atEpochMillis: Long
)

/**
 * الفرصة اللي بنقدّم عليها — ملخص رأس شاشة التقديم.
 *
 * [referenceCode] هو الكود اللي المستند بيعرضه على الشمال (`#A-2041`)،
 * و[requiresCv] هو مفتاح `requires_cv` اللي بيحوّل السيرة من اختيارية
 * لإلزامية.
 */
data class ApplicationTarget(
    val opportunityId: String,
    val title: String,
    val organizationName: String,
    val kind: OpportunityKind,
    val referenceCode: String,
    val requiresCv: Boolean
)

/** مسودة التقديم قبل الإرسال — كل اللي المستخدم اختاره في شاشة ١٢. */
data class ApplicationDraft(
    val opportunityId: String,
    val cvDocumentId: String?,
    val note: String,
    val consentAccepted: Boolean
)

/** الطلب بعد الإرسال، وكل اللي شاشة ١٣ بتحتاجه. */
data class Application(
    val id: String,
    val target: ApplicationTarget,
    val status: ApplicationStatus,
    val submittedAtEpochMillis: Long,
    val attachedCv: CvDocument?,
    val events: List<ApplicationEvent>
)
