package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.AccountDeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting

/**
 * عقد الإعدادات (الإطار ٣٦) — الخصوصية وطلب حذف الحساب.
 *
 * تغيير اللغة مش هنا: ليه مستودع خاص بيه ([com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences])
 * لأن التفضيل محلي على الجهاز مش على السيرفر.
 */
interface SettingsRepository {

    suspend fun loadPrivacy(): AppResult<PrivacyPreferences>

    /** بيقلب صف واحد — بيرجّع الحالة المحدّثة كلها عشان الشاشة تستبدل اللي عندها. */
    suspend fun setPrivacy(
        setting: PrivacySetting,
        hidden: Boolean
    ): AppResult<PrivacyPreferences>

    /** طلب حذف الحساب — بيتسجّل للمراجعة، ومش بيمسح حاجة فوراً. */
    suspend fun requestAccountDeletion(): AppResult<AccountDeletionRequest>
}
