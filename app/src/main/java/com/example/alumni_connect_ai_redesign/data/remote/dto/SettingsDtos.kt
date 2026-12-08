package com.example.alumni_connect_ai_redesign.data.remote.dto

/** تفضيلات الخصوصية زي ما الباك إند بيبعتها. */
data class PrivacyPreferencesDto(
    val city_hidden: Boolean,
    val interests_hidden: Boolean,
    val work_prefs_hidden: Boolean,
    val photo_hidden: Boolean
)

/** رد طلب حذف الحساب — وقت التسجيل بس، والتنفيذ بعد المراجعة. */
data class AccountDeletionRequestDto(
    val requested_at: String
)
