package com.example.alumni_connect_ai_redesign.domain.model

/** عنصر ناقص في الملف المهني — التصميم بيسميه في سطر "ينقصك". */
enum class CompletionItem { PROJECT, CERTIFICATE, SKILL, PHOTO }

/** نسبة اكتمال الملف المهني والعناصر الناقصة. */
data class ProfileCompletion(
    val percent: Int,
    val missingItems: List<CompletionItem> = emptyList()
) {
    /** بيتحسب في الدومين مش في الشاشة — نفس الرقم اللي بيتعرض في الشارة. */
    val missingCount: Int get() = missingItems.size
}

/** نوع التوصية زي ما بيتكتب في وصف الصف ("وظيفة"، "برنامج تدريبي"). */
enum class RecommendationKind { JOB, TRAINING_PROGRAM, TRAINING }

/**
 * توصية معروضة في لوحة الخريج.
 *
 * [score] هي درجة المطابقة اللي بتتعرض في آخر الصف (٨٨، ٨١...)،
 * و[avatarTint] لون خلفية المربع لو التصميم بيدّي لون مختلف.
 */
data class Recommendation(
    val id: String,
    val title: String,
    val source: String,
    val kind: RecommendationKind,
    val score: Int,
    val avatarInitial: String,
    val avatarTint: Long? = null
)

/** حالة الطلب في آخر نشاط. */
enum class ActivityStatus { UNDER_REVIEW, ACCEPTED, REJECTED }

/** آخر نشاط: طلب اتقدّم على فرصة، ووقته وحالته. */
data class ActivityEntry(
    val id: String,
    val title: String,
    val submittedAtEpochMillis: Long,
    val status: ActivityStatus
)

/**
 * كل اللي لوحة الخريج محتاجاه في تحميل واحد.
 *
 * [latestActivity] nullable لأن الحساب الجديد ممكن مايكونش قدّم حاجة.
 */
data class HomeSnapshot(
    val displayName: String,
    val avatarInitial: String,
    val identityKind: IdentityKind,
    val program: String,
    val completion: ProfileCompletion,
    val recommendations: List<Recommendation> = emptyList(),
    val latestActivity: ActivityEntry? = null
)
