package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.SettingsMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountDeletionRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PrivacyPreferencesDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountDeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: مفاتيح الإطار ٣٦ (الموقع مقفول، الاهتمامات مفتوحة،
 *   تفضيلات العمل مقفولة، الصورة مخفية).
 * - [ERROR]: فشل شبكة.
 */
enum class SettingsScenario { DEFAULT, ERROR, SAVE_FAILS }

/**
 * تنفيذ مؤقت للإعدادات.
 *
 * مفاتيح الخصوصية محفوظة في الذاكرة، فالتغيير بيفضل ظاهر طول عمر التطبيق.
 * في الباك إند الحقيقي نفس العقد بينده على `PATCH /me/privacy` و
 * `POST /me/deletion-requests`.
 */
class FakeSettingsRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 350L,
    private val scenario: SettingsScenario = SettingsScenario.DEFAULT
) : SettingsRepository {

    private var privacy = PrivacyPreferencesDto(
        city_hidden = false,
        interests_hidden = true,
        work_prefs_hidden = false,
        photo_hidden = true
    )

    override suspend fun loadPrivacy(): AppResult<PrivacyPreferences> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == SettingsScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        SettingsMapper.toDomain(privacy)
    }

    override suspend fun setPrivacy(
        setting: PrivacySetting,
        hidden: Boolean
    ): AppResult<PrivacyPreferences> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario != SettingsScenario.DEFAULT) {
            throw TransportFailure(TransportError.NoConnection)
        }

        privacy = when (setting) {
            PrivacySetting.LOCATION -> privacy.copy(city_hidden = hidden)
            PrivacySetting.INTERESTS -> privacy.copy(interests_hidden = hidden)
            PrivacySetting.WORK_PREFERENCES -> privacy.copy(work_prefs_hidden = hidden)
            PrivacySetting.PHOTO -> privacy.copy(photo_hidden = hidden)
        }

        SettingsMapper.toDomain(privacy)
    }

    override suspend fun requestAccountDeletion(): AppResult<AccountDeletionRequest> =
        apiCall(dispatchers) {
            delay(latencyMillis)

            if (scenario == SettingsScenario.ERROR) {
                throw TransportFailure(TransportError.NoConnection)
            }

            SettingsMapper.toDomain(
                AccountDeletionRequestDto(requested_at = Iso8601.format(System.currentTimeMillis()))
            )
        }
}
