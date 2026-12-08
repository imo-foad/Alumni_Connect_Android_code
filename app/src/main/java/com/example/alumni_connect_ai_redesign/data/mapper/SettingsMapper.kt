package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountDeletionRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PrivacyPreferencesDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountDeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting

/** التحويل من شكل الشبكة لتفضيلات الخصوصية وطلب الحذف. */
object SettingsMapper {

    fun toDomain(dto: PrivacyPreferencesDto): PrivacyPreferences = PrivacyPreferences(
        locationHidden = dto.city_hidden,
        interestsHidden = dto.interests_hidden,
        workPreferencesHidden = dto.work_prefs_hidden,
        photoHidden = dto.photo_hidden
    )

    fun toDomain(dto: AccountDeletionRequestDto): AccountDeletionRequest =
        AccountDeletionRequest(
            requestedAt = AppInstant(Iso8601.parseMillis(dto.requested_at))
        )

    /** قيم `graduate_profiles.hidden_fields` المسموحة في العقد. */
    const val HIDDEN_LOCATION = "location"
    const val HIDDEN_INTERESTS = "career_interests"
    const val HIDDEN_WORK_PREFERENCES = "work_preferences"
    const val HIDDEN_PHOTO = "avatar_url"

    /** مفتاح الخصوصية في السجل الحقيقي — مش نفس اسم [PrivacySetting]. */
    fun hiddenFieldOf(setting: PrivacySetting): String = when (setting) {
        PrivacySetting.LOCATION -> HIDDEN_LOCATION
        PrivacySetting.INTERESTS -> HIDDEN_INTERESTS
        PrivacySetting.WORK_PREFERENCES -> HIDDEN_WORK_PREFERENCES
        PrivacySetting.PHOTO -> HIDDEN_PHOTO
    }

    /** السجل بيحفظ المخفي بس، فالمفاتيح اللي مش موجودة معناها "ظاهر". */
    fun toDomain(hiddenFields: Set<String>): PrivacyPreferences = PrivacyPreferences(
        locationHidden = HIDDEN_LOCATION in hiddenFields,
        interestsHidden = HIDDEN_INTERESTS in hiddenFields,
        workPreferencesHidden = HIDDEN_WORK_PREFERENCES in hiddenFields,
        photoHidden = HIDDEN_PHOTO in hiddenFields
    )
}
