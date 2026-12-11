package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminModerationRepositoryTest {
    private val feature = "ModerationAction"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminModerationRepository(TestDispatchers, 0L, s)

    @Test
    fun hidingMovesTheReportToTheLog() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 5, ok(feature, "queue") { repo.loadQueue() }.size)
        TerminalReport.expectEquals(feature, 2, ok(feature, "log") { repo.loadLog() }.size)
        failed(feature, "short reason") { repo.act("rp-1", ModerationAction.HIDE, "abc") }
        TerminalReport.expectEquals(feature, 4, ok(feature, "hide") { repo.act("rp-1", ModerationAction.HIDE, "spam content") }.size)
        val log = ok(feature, "log after") { repo.loadLog() }
        TerminalReport.expectEquals(feature, 3, log.size)
        TerminalReport.expectTrue(feature, log.first().canRestore, "hidden is restorable")
    }

    @Test
    fun dismissedIsNotRestorableAndRestoreNeedsReason() = runBlocking<Unit> {
        val repo = repo()
        failed(feature, "restore dismissed") { repo.restore("lg-2", "good reason") }
        failed(feature, "restore no reason") { repo.restore("lg-1", "") }
        val log = ok(feature, "restore") { repo.restore("lg-1", "good reason") }
        TerminalReport.expectTrue(feature, log.first { it.id == "lg-1" }.canRestore.not(), "restored once")
        failed(feature, "restore twice") { repo.restore("lg-1", "good reason") }
    }

    @Test
    fun emptyAndError() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadQueue() }.isEmpty(), "empty")
        failed(feature, "error") { repo(AdminScenario.ERROR).loadLog() }
    }
}
