package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.ApplicationScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicationRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** التقديم على فرصة — من التحميل للتقديم للسحب. */
class FakeApplicationRepositoryTest {

    private val feature = "Apply"

    @Test
    fun defaultScenarioRunsTheWholeApplicationFlow() = runBlocking<Unit> {
        val repo = FakeApplicationRepository(TestDispatchers, latencyMillis = 0L)

        ok(feature, "loadTarget") { repo.loadTarget(OPPORTUNITY_ID) }
        val cvs = ok(feature, "loadCvLibrary") { repo.loadCvLibrary() }
        TerminalReport.expectTrue(feature, cvs.isNotEmpty(), "default must carry CV documents")

        val draft = ApplicationDraft(
            opportunityId = OPPORTUNITY_ID,
            cvDocumentId = cvs.first().id,
            note = "مهتم بالفرصة",
            consentAccepted = true
        )
        val application = ok(feature, "submit") { repo.submit(draft) }
        TerminalReport.expectTrue(feature, application.id.isNotBlank(), "submit must return a saved application")

        ok(feature, "loadApplication(${application.id})") { repo.loadApplication(application.id) }
        val withdrawn = ok(feature, "withdraw(${application.id})") { repo.withdraw(application.id) }
        TerminalReport.expectTrue(
            feature,
            withdrawn.id == application.id,
            "withdraw must return the same application"
        )
    }

    @Test
    fun noCvScenarioReturnsEmptyLibrary() = runBlocking<Unit> {
        val repo = FakeApplicationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ApplicationScenario.NO_CV
        )
        val cvs = ok(feature, "loadCvLibrary under NO_CV") { repo.loadCvLibrary() }
        TerminalReport.expectTrue(feature, cvs.isEmpty(), "NO_CV must return an empty library")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeApplicationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ApplicationScenario.ERROR
        )
        val draft = ApplicationDraft(
            opportunityId = OPPORTUNITY_ID,
            cvDocumentId = "cv-1",
            note = "ملاحظة",
            consentAccepted = true
        )
        failed(feature, "loadTarget under ERROR") { repo.loadTarget(OPPORTUNITY_ID) }
        failed(feature, "loadCvLibrary under ERROR") { repo.loadCvLibrary() }
        failed(feature, "submit under ERROR") { repo.submit(draft) }
        failed(feature, "loadApplication under ERROR") { repo.loadApplication("app-1") }
        failed(feature, "withdraw under ERROR") { repo.withdraw("app-1") }
    }

    private companion object {
        const val OPPORTUNITY_ID = "op-1"
    }
}
