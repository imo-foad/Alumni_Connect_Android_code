package com.example.alumni_connect_ai_redesign.domain.model

/** شدة فجوة المهارة في رؤى مهنية (الإطار ٢٠). */
enum class SkillGapSeverity { GAP, MEDIUM }

/** فجوة مهارة واحدة: اسم المهارة + سبب مختصر + شدتها. */
data class SkillGap(
    val skill: String,
    val note: String,
    val severity: SkillGapSeverity
)

/** عمود في رسم "الطلب على المهارات": اختصار + عدد الفرص + تمييز العمود. */
data class SkillDemand(
    val label: String,
    val openRoles: Int,
    val highlighted: Boolean = false
)

/** البرنامج المقترح للتعلّم، وبيعتح تفاصيل البرنامج (١٥/١٦). */
data class SuggestedLearning(
    val programId: String,
    val title: String,
    val kind: ProgramKind,
    val startsAt: AppInstant
)

/**
 * كل أرقام شاشة ٢٠ في كائن واحد.
 *
 * [openRolesTotalLabel] هو سطر "OPEN ROLES" اللي المستند بيحطه تحت الرسم،
 * و[demandHint] الملاحظة اللي بتوضّح مصدر الأرقام.
 */
data class CareerInsights(
    val gaps: List<SkillGap>,
    val demand: List<SkillDemand>,
    val suggested: SuggestedLearning?
)
