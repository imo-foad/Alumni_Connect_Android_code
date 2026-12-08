package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeSettingsRepository
import com.example.alumni_connect_ai_redesign.data.repository.SettingsScenario
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الخصوصية وطلب حذف الحساب. */
class FakeSettingsRepositoryTest {

    private val feature = "Settings"

    @Test
    fun defaultScenarioTogglesEveryPrivacySetting() = runBlocking<Unit> {
        val repo = FakeSettingsRepository(TestDispatchers, latencyMillis = 0L)
        val loaded = ok(feature, "loadPrivacy") { repo.loadPrivacy() }
        TerminalReport.expectTrue(
            feature,
            PrivacySetting.entries.filter { loaded.isHidden(it) }.toSet() == setOf(PrivacySetting.INTERESTS, PrivacySetting.PHOTO),
            "frame 36 defaults: interests and photo hidden, the rest visible"
        )

        PrivacySetting.entries.forEach { setting ->
            val hidden = ok(feature, "setPrivacy($setting, hidden = true)") {
                repo.setPrivacy(setting, true)
            }
            TerminalReport.expectTrue(feature, hidden.isHidden(setting), "$setting must read back as hidden")

            val shown = ok(feature, "setPrivacy($setting, hidden = false)") {
                repo.setPrivacy(setting, false)
            }
            TerminalReport.expectTrue(feature, !shown.isHidden(setting), "$setting must read back as visible")
        }
    }

    @Test
    fun defaultScenarioRequestsDeletion() = runBlocking<Unit> {
        val repo = FakeSettingsRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "requestAccountDeletion") { repo.requestAccountDeletion() }
        Unit
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeSettingsRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = SettingsScenario.ERROR
        )
        failed(feature, "loadPrivacy under ERROR") { repo.loadPrivacy() }
        failed(feature, "setPrivacy under ERROR") { repo.setPrivacy(PrivacySetting.LOCATION, true) }
        failed(feature, "requestAccountDeletion under ERROR") { repo.requestAccountDeletion() }
    }
}
