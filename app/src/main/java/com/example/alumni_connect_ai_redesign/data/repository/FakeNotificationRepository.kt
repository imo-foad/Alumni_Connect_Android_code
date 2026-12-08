package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.mapper.NotificationMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationPageDto
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository
import java.util.Calendar
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: إشعارات الإطار ٣٥ (٣ النهاردة غير مقروءة، ٢ إمبارح مقروءة).
 * - [EMPTY]: مفيش إشعارات — الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class NotificationScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للإشعارات — DTOs ثم mapper، ونفس مسار السيرفر.
 *
 * الحالة (مقروء/غير مقروء) محفوظة في الذاكرة عشان "قراءة الكل" تبان فوراً
 * من غير إعادة تشغيل التطبيق.
 */
class FakeNotificationRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: NotificationScenario = NotificationScenario.DEFAULT
) : NotificationRepository {

    private val items: MutableList<NotificationDto> =
        if (scenario == NotificationScenario.EMPTY) mutableListOf() else defaultItems()

    override suspend fun loadNotifications(
        page: PageRequest
    ): AppResult<Page<AppNotification>> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == NotificationScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        val offset = page.cursor?.toIntOrNull() ?: 0
        val end = minOf(offset + page.limit, items.size)
        val slice = if (offset >= items.size) emptyList() else items.subList(offset, end).toList()

        NotificationMapper.toDomain(
            NotificationPageDto(
                items = slice,
                has_more = end < items.size,
                next_cursor = if (end < items.size) end.toString() else null
            )
        )
    }

    override suspend fun markRead(notificationId: String): AppResult<AppNotification> =
        apiCall(dispatchers) {
            delay(latencyMillis / 2)
            if (scenario == NotificationScenario.ERROR) throw TransportFailure(TransportError.NoConnection)

            val index = items.indexOfFirst { it.id == notificationId }
            if (index < 0) {
                throw TransportFailure(TransportError.NotFound())
            }

            val updated = items[index].copy(read = true)
            items[index] = updated
            NotificationMapper.toDomain(updated)
        }

    override suspend fun markAllRead(): AppResult<List<AppNotification>> = apiCall(dispatchers) {
        delay(latencyMillis / 2)
        if (scenario == NotificationScenario.ERROR) throw TransportFailure(TransportError.NoConnection)

        for (index in items.indices) {
            items[index] = items[index].copy(read = true)
        }
        items.map { NotificationMapper.toDomain(it) }
    }

    /**
     * الإشعارات الخمسة زي الإطار ٣٥: ثلاث النهاردة (غير مقروءة) واثنان إمبارح
     * (مقروءة). الأوقات محسوبة من دلوقتي عشان التجميع يفضل صح أي يوم.
     */
    private fun defaultItems(): MutableList<NotificationDto> = mutableListOf(
        NotificationDto(
            id = "ntf-1",
            kind = "application_status",
            title = "تغيّرت حالة طلبك",
            body = "Data Analyst أصبح قيد المراجعة · 4:15 م",
            created_at = Iso8601.format(todayAt(hour = 16, minute = 15)),
            read = false
        ),
        NotificationDto(
            id = "ntf-2",
            kind = "waitlist_promotion",
            title = "تمت ترقيتك من قائمة الانتظار",
            body = "Python لتحليل البيانات · 2:02 م",
            created_at = Iso8601.format(todayAt(hour = 14, minute = 2)),
            read = false
        ),
        NotificationDto(
            id = "ntf-3",
            kind = "recommendation",
            title = "توصية جديدة",
            body = "وظيفة تطابق مهاراتك بنسبة 88%",
            created_at = Iso8601.format(todayAt(hour = 11, minute = 30)),
            read = false
        ),
        NotificationDto(
            id = "ntf-4",
            kind = "cv_analysis",
            title = "اكتمل تحليل السيرة",
            body = "4 اقتراحات بانتظار مراجعتك",
            created_at = Iso8601.format(daysAgoAt(days = 1, hour = 18, minute = 20)),
            read = true
        ),
        NotificationDto(
            id = "ntf-5",
            kind = "post_comment",
            title = "تعليق جديد على منشورك",
            body = "أحمد · «مبروك! نتمنى لك التوفيق»",
            created_at = Iso8601.format(daysAgoAt(days = 1, hour = 9, minute = 5)),
            read = true
        )
    )

    private fun todayAt(hour: Int, minute: Int): Long = timeAt(daysAgo = 0, hour = hour, minute = minute)

    private fun daysAgoAt(days: Int, hour: Int, minute: Int): Long =
        timeAt(daysAgo = days, hour = hour, minute = minute)

    private fun timeAt(daysAgo: Int, hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
