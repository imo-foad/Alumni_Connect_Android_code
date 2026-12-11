package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminPlatformJobRepositoryTest {
    private val feature = "PlatformJobStatus"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminPlatformJobRepository(TestDispatchers, 0L, s)

    @Test
    fun createUpdatePublishAndClose() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 2, ok(feature, "load") { repo.loadJobs() }.size)
        failed(feature, "blank") { repo.create(PlatformJobDraft(), false) }
        val created = ok(feature, "create") { repo.create(PlatformJobDraft("QA", "desc"), false) }
        TerminalReport.expectEquals(feature, PlatformJobStatus.DRAFT, created.status)
        val published = ok(feature, "publish") { repo.update(created.id, PlatformJobDraft("QA 2", "desc"), true) }
        TerminalReport.expectEquals(feature, PlatformJobStatus.PUBLISHED, published.status)
        failed(feature, "edit published") { repo.update(created.id, PlatformJobDraft("x", "y"), false) }
        val jobs = ok(feature, "close") { repo.close(created.id) }
        TerminalReport.expectEquals(feature, PlatformJobStatus.CLOSED, jobs.first { it.id == created.id }.status)
    }

    @Test
    fun emptyAndError() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadJobs() }.isEmpty(), "empty")
        failed(feature, "error") { repo(AdminScenario.ERROR).loadJobs() }
        failed(feature, "unknown") { repo().loadJob("nope") }
    }
}
