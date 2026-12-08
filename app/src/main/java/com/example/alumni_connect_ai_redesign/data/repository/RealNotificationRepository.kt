package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.NotificationMapper
import com.example.alumni_connect_ai_redesign.data.mapper.NotificationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository

/**
 * الإشعارات من جدول `notifications` (الأحدث الأول).
 *
 * - القراءة بتفلتر على الأنواع اللي الواجهة تعرضها ([NotificationRowMapper]).
 * - "مقروء": PATCH على `is_read` بس (الوحيد المسموح). "الكل مقروء": PATCH واحد بفلتر
 *   `is_read=eq.false` (مفيش RPC لده)، وبعده بنرجّع القائمة من أول صفحة.
 */
class RealNotificationRepository(
    private val gateway: BackendGateway
) : NotificationRepository {

    override suspend fun loadNotifications(request: PageRequest): AppResult<Page<AppNotification>> {
        val query = linkedMapOf(
            "select" to NotificationRowMapper.SELECT,
            "type" to NotificationRowMapper.TYPE_FILTER,
            "order" to "created_at.desc"
        )
        query.putAll(OffsetPaging.query(request))
        val rows = gateway.rows("rest/v1/notifications", query).getOrReturn { return it }
        val items = rows.mapNotNull { row -> NotificationRowMapper.dto(row)?.let { NotificationMapper.toDomain(it) } }
        return AppResult.Success(OffsetPaging.page(items, request))
    }

    override suspend fun markRead(notificationId: String): AppResult<AppNotification> {
        if (!AppRows.isUuid(notificationId)) return notFound()
        val rows = gateway.update(
            "rest/v1/notifications",
            mapOf("id" to "eq.$notificationId"),
            mapOf("is_read" to true)
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return notFound()
        val dto = NotificationRowMapper.dto(row) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(NotificationMapper.toDomain(dto))
    }

    override suspend fun markAllRead(): AppResult<List<AppNotification>> {
        gateway.update(
            "rest/v1/notifications",
            mapOf("is_read" to "eq.false"),
            mapOf("is_read" to true)
        ).getOrReturn { return it }
        val page = loadNotifications(PageRequest(limit = OffsetPaging.MAX_LIMIT)).getOrReturn { return it }
        return AppResult.Success(page.items)
    }

    private fun notFound(): AppResult.Failure = AppResult.Failure(AppError.NotFound(NOT_FOUND_CODE))

    companion object {
        const val NOT_FOUND_CODE = "notification_not_found"
    }
}
