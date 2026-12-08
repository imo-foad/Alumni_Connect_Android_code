package com.example.alumni_connect_ai_redesign.feature.notifications.di

import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository

/** اعتماديات حزمة الإشعارات (الإطار ٣٥). */
data class NotificationsFeatureDependencies(
    val notificationRepository: NotificationRepository
)
