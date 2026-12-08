package com.example.alumni_connect_ai_redesign.domain.model

/**
 * حالة المتقدم (إطارات ٤٨ و٥٠). الانتقالات المسموحة بيحدّدها السيرفر
 * ([ApplicantDetail.allowedNext]) مش الواجهة.
 */
enum class ApplicantStatus { NEW, REVIEW, SHORTLISTED, INTERVIEW, ACCEPTED, REJECTED }

/** فلتر القائمة (إطار ٤٨): الكل، جديد، مراجعة، مقابلة. */
enum class ApplicantFilter {
    ALL,
    NEW,
    REVIEW,
    INTERVIEW;

    fun matches(status: ApplicantStatus): Boolean = when (this) {
        ALL -> true
        NEW -> status == ApplicantStatus.NEW
        REVIEW -> status == ApplicantStatus.REVIEW
        INTERVIEW -> status == ApplicantStatus.INTERVIEW
    }
}

/**
 * سطر متقدم. التصميم بيعرض "متقدم N" من غير اسم، فالنموذج مفيهوش اسم.
 * [ageDays] عدد الأيام من التقديم (0 = "تم الإرسال" اللي في إطار ٤٨).
 */
data class ApplicantSummary(
    val id: String,
    val number: Int,
    val opportunityTitle: String,
    val ageDays: Int,
    val status: ApplicantStatus
)

data class ApplicantCv(
    val fileName: String,
    val sizeKb: Int,
    val active: Boolean
)

data class ApplicantEvent(
    val status: ApplicantStatus?,
    val atEpochMillis: Long
)

/** مراجعة متقدم (إطار ٥٠). [status] null في الحدث = "تم الإرسال". */
data class ApplicantDetail(
    val id: String,
    val number: Int,
    val opportunityTitle: String,
    val ageDays: Int,
    val status: ApplicantStatus,
    val cv: ApplicantCv?,
    val history: List<ApplicantEvent>,
    val allowedNext: Set<ApplicantStatus>,
    val canDecide: Boolean
) {
    fun canMoveTo(target: ApplicantStatus): Boolean = canDecide && target in allowedNext
}

/** ترتيب أزرار القرار في الشريط المقسّم (إطار ٥٠). */
val DecisionStatuses: List<ApplicantStatus> = listOf(
    ApplicantStatus.REVIEW,
    ApplicantStatus.SHORTLISTED,
    ApplicantStatus.INTERVIEW,
    ApplicantStatus.ACCEPTED,
    ApplicantStatus.REJECTED
)
