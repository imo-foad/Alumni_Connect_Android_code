package com.example.alumni_connect_ai_redesign.domain.model

/** التبويبات التلاتة في شاشة نشاطي (الإطار ١٤). */
enum class ActivityList { APPLICATIONS, REGISTRATIONS, SAVED }

/**
 * حالة السطر في نشاطي.
 *
 * مختلفة عن [ActivityStatus] اللي لوحة الخريج بتستخدمها: الشاشة دي بتعرض
 * حالات أكتر (قائمة مختصرة، مقابلة، تم السحب) زي ما المستند بيرسمها.
 */
enum class ActivityRecordStatus {
    UNDER_REVIEW, SHORTLISTED, INTERVIEW, ACCEPTED, REJECTED, WITHDRAWN
}

/** خلفية الحرف الرمزي — المستند بيلوّن كل جهة بدرجة مختلفة. */
enum class ActivityAvatarTone { NEUTRAL, SAND, SAGE }

/** سطر واحد في نشاطي: مسمى، جهة، وقت، وحالة. */
data class ActivityRecord(
    val id: String,
    val title: String,
    val organizationName: String,
    val organizationInitial: String,
    val avatarTone: ActivityAvatarTone,
    val sinceEpochMillis: Long,
    val status: ActivityRecordStatus
)

/** كل نشاط المستخدم في تحميل واحد، مقسّم على التبويبات. */
data class ActivityFeed(
    val applications: List<ActivityRecord> = emptyList(),
    val registrations: List<ActivityRecord> = emptyList(),
    val saved: List<ActivityRecord> = emptyList()
) {
    fun forList(list: ActivityList): List<ActivityRecord> = when (list) {
        ActivityList.APPLICATIONS -> applications
        ActivityList.REGISTRATIONS -> registrations
        ActivityList.SAVED -> saved
    }
}
