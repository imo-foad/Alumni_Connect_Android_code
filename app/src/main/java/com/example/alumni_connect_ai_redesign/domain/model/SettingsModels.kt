package com.example.alumni_connect_ai_redesign.domain.model

/** صف خصوصية واحد في الإعدادات (الإطار ٣٦). */
enum class PrivacySetting {
    LOCATION,
    INTERESTS,
    WORK_PREFERENCES,
    PHOTO
}

/**
 * تفضيلات الخصوصية للملف المهني.
 *
 * كل قيمة معناها "مخفي عن الآخرين" — نفس اللي المفتاح في التصميم بيقوله
 * (المفتاح مفتوح = الحاجة مخفية، زي "تظهر الأحرف الأولى للآخرين").
 */
data class PrivacyPreferences(
    val locationHidden: Boolean = false,
    val interestsHidden: Boolean = false,
    val workPreferencesHidden: Boolean = false,
    val photoHidden: Boolean = false
) {
    fun isHidden(setting: PrivacySetting): Boolean = when (setting) {
        PrivacySetting.LOCATION -> locationHidden
        PrivacySetting.INTERESTS -> interestsHidden
        PrivacySetting.WORK_PREFERENCES -> workPreferencesHidden
        PrivacySetting.PHOTO -> photoHidden
    }

    fun with(setting: PrivacySetting, hidden: Boolean): PrivacyPreferences = when (setting) {
        PrivacySetting.LOCATION -> copy(locationHidden = hidden)
        PrivacySetting.INTERESTS -> copy(interestsHidden = hidden)
        PrivacySetting.WORK_PREFERENCES -> copy(workPreferencesHidden = hidden)
        PrivacySetting.PHOTO -> copy(photoHidden = hidden)
    }
}

/** طلب حذف حساب اتسجّل — الإدارة هي اللي بتراجعه قبل أي تنفيذ. */
data class AccountDeletionRequest(
    val requestedAt: AppInstant
)
