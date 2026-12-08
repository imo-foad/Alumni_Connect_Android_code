package com.example.alumni_connect_ai_redesign.domain.model

/** حالة ملف السيرة زي ما بتظهر في شارة الإطار ٢١. */
enum class CvFileStatus { ACTIVE, UNPARSED }

/**
 * ملف سيرة ذاتية.
 *
 * [uploadedAt] نوع دومين ([AppInstant]) والتنسيق في طبقة العرض، و[isPdf] جاية
 * من النوع اللي رجّعه السيرفر (PDF أو DOCX).
 */
/** parse_status from the server (cv_documents.parse_status). */
enum class CvParseState { PENDING, PROCESSING, DONE, FAILED }

data class CvFile(
    val id: String,
    val fileName: String,
    val sizeKb: Int,
    val uploadedAt: AppInstant,
    val status: CvFileStatus,
    val parseState: CvParseState = CvParseState.PENDING,
    /** error_message of a FAILED parse (a server code such as CV_NO_TEXT_FOUND). */
    val errorCode: String? = null
)

/** أنواع اقتراحات السيرة (الإطار ٢٢) — نفس ترتيب التبويبات. */
enum class CvSuggestionType { SKILL, EXPERIENCE, CERTIFICATION, COURSE }

/** قرار المراجعة على اقتراح واحد. */
enum class CvSuggestionDecision { PENDING, ACCEPTED, REJECTED }

/**
 * اقتراح مستخرج من السيرة.
 *
 * [detail] هو السطر الصغير تحت العنوان (سنة الخبرة، أو تصنيف الشهادة)،
 * و[decision] هي حالة المراجعة الحالية.
 */
/**
 * الحقول اللي المستخدم يقدر يعدّلها قبل تأكيد المراجعة (جولة ٣٤).
 * [title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس.
 */
data class CvSuggestionFields(
    val level: SkillLevel? = null,
    val title: String? = null,
    val company: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val isCurrent: Boolean = false,
    val issuer: String? = null,
    val issueDate: String? = null
)

data class CvSuggestion(
    val id: String,
    val type: CvSuggestionType,
    val title: String,
    val detail: String?,
    val decision: CvSuggestionDecision = CvSuggestionDecision.PENDING,
    val fields: CvSuggestionFields = CvSuggestionFields()
) {
    /**
     * الاقتراح ناقصه بيانات بيشترطها السيرفر للتأكيد (نفس قاعدة review_cv_suggestions):
     * الخبرة محتاجة شركة ومسمى وبداية (ونهاية لو مش حالية)، والشهادة/الكورس محتاجين اسم.
     * قبول عنصر ناقص بيفتح المحرّر بدل ما يفشل.
     */
    val needsReview: Boolean
        get() = when (type) {
            CvSuggestionType.SKILL -> false
            CvSuggestionType.EXPERIENCE ->
                fields.company.isNullOrBlank() || fields.title.isNullOrBlank() ||
                    fields.startDate.isNullOrBlank() || (!fields.isCurrent && fields.endDate.isNullOrBlank())
            CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> fields.title.isNullOrBlank()
        }
}

/** اقتراحات ملف واحد + اسم الملف اللي جت منه (بيظهر في اللافتة). */
data class CvSuggestionSet(
    val cvId: String,
    val fileName: String,
    val suggestions: List<CvSuggestion>
) {
    fun ofType(type: CvSuggestionType): List<CvSuggestion> = suggestions.filter { it.type == type }

    fun countOf(type: CvSuggestionType): Int = ofType(type).size

    /** عدد العناصر اللي لسه محتاجة قرار — هو رقم زرار التأكيد. */
    val pendingCount: Int get() = suggestions.count { it.decision == CvSuggestionDecision.PENDING }
}
