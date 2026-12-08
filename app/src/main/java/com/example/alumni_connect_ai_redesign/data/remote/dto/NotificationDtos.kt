package com.example.alumni_connect_ai_redesign.data.remote.dto

/** إشعار واحد زي ما الباك إند بيبعته. */
data class NotificationDto(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val created_at: String,
    val read: Boolean
)

/** صفحة إشعارات — نفس شكل [NotificationDto] مع مؤشر الصفحة اللي بعدها. */
data class NotificationPageDto(
    val items: List<NotificationDto>,
    val has_more: Boolean,
    val next_cursor: String?
)
