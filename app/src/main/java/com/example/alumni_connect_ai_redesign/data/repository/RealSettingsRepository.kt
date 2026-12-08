package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.SettingsMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AccountDeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository

/**
 * الإعدادات من Supabase المحلي.
 *
 * - الخصوصية مش أربع أعمدة بوليان، لكن `graduate_profiles.hidden_fields`:
 *   مصفوفة نصوص مسموح فيها `location` و`career_interests` و`work_preferences`
 *   و`avatar_url` (الصورة = `avatar_url`). القراءة والكتابة على صف المستخدم بس
 *   لأن RLS هي اللي بتحدد الصف.
 * - أي حساب مالوش صف خريج بيرجع `Forbidden("GRADUATE_PROFILE_REQUIRED")`،
 *   زي الملف المهني بالظبط، لأن مفاتيح الخصوصية كلها على صف الخريج.
 * - حذف الحساب: `rpc/request_account_deletion` بيرجّع معرّف الطلب بس (مفيش وقت
 *   في الرد)، فبناخد وقت الطلب من ساعة الجهاز. السيرفر بيحوّل حالة الحساب
 *   لـ SUSPENDED فوراً، والتنفيذ نفسه بعد مراجعة الإدارة.
 */
class RealSettingsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?,
    private val clock: AppClock
) : SettingsRepository {

    override suspend fun loadPrivacy(): AppResult<PrivacyPreferences> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val row = graduateRow(uid).getOrReturn { return it }
        return AppResult.Success(SettingsMapper.toDomain(hiddenFields(row)))
    }

    override suspend fun setPrivacy(
        setting: PrivacySetting,
        hidden: Boolean
    ): AppResult<PrivacyPreferences> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val row = graduateRow(uid).getOrReturn { return it }
        val field = SettingsMapper.hiddenFieldOf(setting)
        val current = hiddenFields(row)
        val next = if (hidden) current + field else current - field
        val updated = gateway.update(
            "rest/v1/graduate_profiles",
            mapOf("profile_id" to "eq.$uid"),
            mapOf("hidden_fields" to next.sorted())
        ).getOrReturn { return it }.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(SettingsMapper.toDomain(hiddenFields(updated)))
    }

    override suspend fun requestAccountDeletion(): AppResult<AccountDeletionRequest> {
        val value = when (
            val result = gateway.rpcJson("request_account_deletion", mapOf("p_reason" to null))
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (value !is String || value.isBlank()) {
            return AppResult.Failure(AppError.MalformedResponse)
        }
        return AppResult.Success(
            AccountDeletionRequest(
                requestedAt = AppInstant(clock.nowEpochSeconds() * MILLIS_PER_SECOND)
            )
        )
    }

    private suspend fun graduateRow(uid: String): AppResult<Map<String, Any?>> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to HIDDEN_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(row)
    }

    private fun hiddenFields(row: Map<String, Any?>): Set<String> =
        MiniJson.asList(row["hidden_fields"]).orEmpty().filterIsInstance<String>().toSet()

    private fun graduateRequired(): AppResult.Failure =
        AppResult.Failure(AppError.Forbidden(GRADUATE_REQUIRED_CODE))

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private companion object {
        const val HIDDEN_SELECT = "profile_id,hidden_fields"
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
        const val MILLIS_PER_SECOND = 1_000L
    }
}
