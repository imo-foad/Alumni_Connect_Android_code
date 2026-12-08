package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationPageDto
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.model.NotificationKind

/** التحويل من شكل الشبكة للإشعارات. */
object NotificationMapper {

    fun toDomain(dto: NotificationPageDto): Page<AppNotification> = Page(
        items = dto.items.map { toDomain(it) },
        hasMore = dto.has_more,
        nextCursor = dto.next_cursor
    )

    fun toDomain(dto: NotificationDto): AppNotification = AppNotification(
        id = dto.id,
        kind = when (dto.kind) {
            "application_status" -> NotificationKind.APPLICATION_STATUS
            "waitlist_promotion" -> NotificationKind.WAITLIST_PROMOTION
            "recommendation" -> NotificationKind.RECOMMENDATION
            "cv_analysis" -> NotificationKind.CV_ANALYSIS
            "post_comment" -> NotificationKind.POST_COMMENT
            else -> throw TransportFailure(TransportError.Parse)
        },
        title = dto.title,
        body = dto.body,
        createdAt = AppInstant(Iso8601.parseMillis(dto.created_at)),
        isRead = dto.read
    )
}
