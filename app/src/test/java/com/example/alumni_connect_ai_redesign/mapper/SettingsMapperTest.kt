package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.SettingsMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountDeletionRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PrivacyPreferencesDto
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحويل الخصوصية، وقاعدة `with` اللي بتغيّر تفضيل واحد وتسيب الباقي. */
class SettingsMapperTest {

    private val feature = "SettingsMapper"

    @Test
    fun everyPrivacyFieldMaps() {
        val preferences = SettingsMapper.toDomain(
            PrivacyPreferencesDto(
                city_hidden = true,
                interests_hidden = false,
                work_prefs_hidden = true,
                photo_hidden = false
            )
        )
        TerminalReport.expectTrue(feature, preferences.isHidden(PrivacySetting.LOCATION), "city_hidden must map")
        TerminalReport.expectTrue(feature, !preferences.isHidden(PrivacySetting.INTERESTS), "interests_hidden must map")
        TerminalReport.expectTrue(
            feature,
            preferences.isHidden(PrivacySetting.WORK_PREFERENCES),
            "work_prefs_hidden must map"
        )
        TerminalReport.expectTrue(feature, !preferences.isHidden(PrivacySetting.PHOTO), "photo_hidden must map")
        TerminalReport.step(feature, "PrivacyPreferencesDto -> PrivacyPreferences")
    }

    @Test
    fun withChangesOneSettingAndLeavesTheRest() {
        PrivacySetting.entries.forEach { setting ->
            val before = SettingsMapper.toDomain(
                PrivacyPreferencesDto(
                    city_hidden = false,
                    interests_hidden = false,
                    work_prefs_hidden = false,
                    photo_hidden = false
                )
            )
            val after = before.with(setting, hidden = true)
            TerminalReport.expectTrue(feature, after.isHidden(setting), "$setting must become hidden")
            TerminalReport.expectEquals(
                "$feature/$setting",
                1,
                PrivacySetting.entries.count { after.isHidden(it) }
            )
            TerminalReport.step(feature, "with($setting)")
        }
    }

    @Test
    fun deletionRequestMaps() {
        val request = SettingsMapper.toDomain(
            AccountDeletionRequestDto(requested_at = Iso8601.format(1_767_600_000_000L))
        )
        TerminalReport.expectEquals(feature, 1_767_600_000_000L, request.requestedAt.epochMillis)
        TerminalReport.step(feature, "AccountDeletionRequestDto -> AccountDeletionRequest")
    }
}
