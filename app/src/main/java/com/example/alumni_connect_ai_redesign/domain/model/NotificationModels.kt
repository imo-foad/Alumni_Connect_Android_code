package com.example.alumni_connect_ai_redesign.domain.model

/**
 * نوع الإشعار — هو اللي بيحدّد لون النقطة في القائمة (الإطار ٣٥).
 *
 * الأنواع جاية من أحداث حقيقية على المنصة: حالة طلب، ترقية من قائمة انتظار،
 * توصية، تحليل سيرة، وتعليق على منشور.
 */
enum class NotificationKind {
    APPLICATION_STATUS,
    WAITLIST_PROMOTION,
    RECOMMENDATION,
    CV_ANALYSIS,
    POST_COMMENT
}

/**
 * إشعار واحد.
 *
 * [createdAt] نوع دومين ([AppInstant]) والتجميع (اليوم/أمس/أقدم) بيحصل في
 * طبقة العرض حسب توقيت الجهاز، مش في الباك إند — عشان الحدود تتحرك مع الوقت.
 */
data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val createdAt: AppInstant,
    val isRead: Boolean
)
