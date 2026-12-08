package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification

/**
 * عقد الإشعارات (الإطار ٣٥).
 *
 * القراءة بصفحات (مؤشر + [Page.hasMore]) لأن القائمة بتكبر، وأوامر القراءة
 * بترجّع الحالة المحدّثة عشان الشاشة تستبدل اللي عندها من غير طلب تاني.
 */
interface NotificationRepository {

    suspend fun loadNotifications(
        page: PageRequest = PageRequest.First
    ): AppResult<Page<AppNotification>>

    /** تعليم إشعار واحد كمقروء — بيرجّع الإشعار بعد التحديث. */
    suspend fun markRead(notificationId: String): AppResult<AppNotification>

    /** تعليم الكل كمقروء — بيرجّع القائمة المحدّثة كلها. */
    suspend fun markAllRead(): AppResult<List<AppNotification>>
}
