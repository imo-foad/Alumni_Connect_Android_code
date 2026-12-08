package com.example.alumni_connect_ai_redesign.domain.model

/** حالة الفرصة في قائمة الشركة (إطار ٤٥). */
enum class CompanyOpportunityStatus { DRAFT, PUBLISHED, CLOSED }

/** فلتر القائمة (الشريط المقسّم في إطار ٤٥). */
enum class OpportunityFilter {
    ALL,
    DRAFT,
    PUBLISHED,
    CLOSED;

    fun matches(status: CompanyOpportunityStatus): Boolean = when (this) {
        ALL -> true
        DRAFT -> status == CompanyOpportunityStatus.DRAFT
        PUBLISHED -> status == CompanyOpportunityStatus.PUBLISHED
        CLOSED -> status == CompanyOpportunityStatus.CLOSED
    }
}

/**
 * فرصة الشركة. [deadlineEpochMillis] اختياري، و[requiresCv] false افتراضيًا
 * (إطار ٤٦).
 */
data class CompanyOpportunity(
    val id: String,
    val title: String,
    val kind: OpportunityKind,
    val status: CompanyOpportunityStatus,
    val description: String,
    val deadlineEpochMillis: Long?,
    val requiresCv: Boolean,
    val applicantCount: Int
)

/**
 * قواعد ما يمكن عمله في فرصة — دالة نقية من الفرصة والصلاحية، فمفيش شاشة
 * بتحسبها لوحدها (إطار ٤٥ و٤٦ و٤٧).
 *
 * - التدريب الداخلي بيتنشأ كمسودة بس: لا تعديل ولا نشر ولا إغلاق من الواجهة.
 * - النشر لـ JOB بس، وبعد توثيق الشركة.
 * - التعديل والإغلاق للمالك على JOB.
 */
object OpportunityRules {

    fun canPublish(opportunity: CompanyOpportunity, access: CompanyAccess): Boolean =
        opportunity.kind == OpportunityKind.JOB &&
            opportunity.status == CompanyOpportunityStatus.DRAFT &&
            access.verification.canPublish &&
            access.role.canCreateOpportunities

    fun canClose(opportunity: CompanyOpportunity, access: CompanyAccess): Boolean =
        opportunity.kind == OpportunityKind.JOB &&
            opportunity.status == CompanyOpportunityStatus.PUBLISHED &&
            access.role.canEditOpportunities

    fun canEdit(opportunity: CompanyOpportunity, access: CompanyAccess): Boolean =
        opportunity.kind == OpportunityKind.JOB &&
            opportunity.status != CompanyOpportunityStatus.CLOSED &&
            access.role.canEditOpportunities

    /** نشر فرصة جديدة من نموذج الإنشاء (زر "نشر"). */
    fun canPublishNew(kind: OpportunityKind, access: CompanyAccess): Boolean =
        kind == OpportunityKind.JOB &&
            access.verification.canPublish &&
            access.role.canCreateOpportunities
}

/** أنواع الفرص في نموذج الإنشاء (إطار ٤٦): وظيفة أو تدريب داخلي. */
val CreatableKinds: List<OpportunityKind> = listOf(OpportunityKind.JOB, OpportunityKind.INTERNSHIP)

/**
 * مسودة الفرصة (إطارا ٤٦ و٤٧). [deadlineText] نص بصيغة `YYYY-MM-DD HH:MM`
 * زي التصميم، وبيتحقق منه في الـvalidation.
 */
data class CompanyOpportunityDraft(
    val kind: OpportunityKind = OpportunityKind.JOB,
    val title: String = "",
    val description: String = "",
    val deadlineText: String = "",
    val requiresCv: Boolean = false
)

enum class CompanyOpportunityFieldError { TITLE_REQUIRED, DESCRIPTION_REQUIRED, DEADLINE_INVALID }

/** صيغة الموعد النهائي في النموذج: `YYYY-MM-DD HH:MM` بتوقيت الجهاز. دوال نقية. */
object DeadlineText {

    private val pattern = Regex("^(\\d{4})-(\\d{2})-(\\d{2}) (\\d{2}):(\\d{2})$")

    /** المللي ثانية، أو null لو الصيغة أو التاريخ غلط. */
    fun parse(text: String): Long? {
        val match = pattern.matchEntire(text.trim()) ?: return null
        val (year, month, day, hour, minute) = match.destructured
        return try {
            java.util.Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(year.toInt(), month.toInt() - 1, day.toInt(), hour.toInt(), minute.toInt())
            }.timeInMillis
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** عكس [parse] — بيملأ الحقل لما فرصة بتتفتح للتعديل. */
    fun format(epochMillis: Long): String {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = epochMillis }
        fun two(v: Int) = v.toString().padStart(2, '0')
        return "${c.get(java.util.Calendar.YEAR)}-${two(c.get(java.util.Calendar.MONTH) + 1)}-" +
            "${two(c.get(java.util.Calendar.DAY_OF_MONTH))} " +
            "${two(c.get(java.util.Calendar.HOUR_OF_DAY))}:${two(c.get(java.util.Calendar.MINUTE))}"
    }
}
