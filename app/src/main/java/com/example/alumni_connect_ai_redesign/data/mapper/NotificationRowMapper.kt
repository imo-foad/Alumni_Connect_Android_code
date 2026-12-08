package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationDto

/**
 * صفوف `notifications` إلى [NotificationDto].
 *
 * أنواع السيرفر اللي الواجهة تعرضها (الباقي بيتفلتر في الطلب نفسه):
 * - طلبات التقديم والتسجيل في التدريب: APPLICATION_* و EVENT_* و TRAINING_REGISTERED/CANCELLED
 *   بتتعرض كـ "حالة طلب".
 * - TRAINING_WAITLIST_PROMOTED = ترقية من قائمة الانتظار.
 * مفيش في الباك إند حاليًا إشعارات للتوصيات ولا تحليل السيرة ولا تعليقات المنشورات.
 */
object NotificationRowMapper {
    const val SELECT = "id,type,title,body,is_read,created_at"

    private val STATUS_TYPES = listOf(
        "APPLICATION_SUBMITTED",
        "APPLICATION_WITHDRAWN",
        "APPLICATION_STATUS_UPDATED",
        "EVENT_REGISTERED",
        "EVENT_CANCELLED",
        "TRAINING_REGISTERED",
        "TRAINING_CANCELLED"
    )
    private const val WAITLIST_TYPE = "TRAINING_WAITLIST_PROMOTED"

    /** قيمة فلتر PostgREST: `type=in.(...)`. */
    val TYPE_FILTER: String = "in.(" + (STATUS_TYPES + WAITLIST_TYPE).joinToString(",") + ")"

    fun kind(type: String?): String? = when (type) {
        null -> null
        WAITLIST_TYPE -> "waitlist_promotion"
        in STATUS_TYPES -> "application_status"
        else -> null
    }

    fun dto(row: Map<String, Any?>): NotificationDto? {
        val id = AppRows.text(row, "id") ?: return null
        val kind = kind(AppRows.text(row, "type")) ?: return null
        val createdAt = AppRows.millis(row, "created_at") ?: return null
        return NotificationDto(
            id = id,
            kind = kind,
            title = AppRows.text(row, "title") ?: "",
            body = AppRows.text(row, "body") ?: "",
            created_at = Iso8601.format(createdAt),
            read = AppRows.flag(row, "is_read") ?: false
        )
    }
}
