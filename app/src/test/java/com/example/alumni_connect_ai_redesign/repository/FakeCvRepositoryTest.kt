package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CvScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCvRepository
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** السيرة الذاتية — الرفع والتحليل والاقتراحات والقرار. */
class FakeCvRepositoryTest {

    private val feature = "CvFiles"

    @Test
    fun defaultScenarioRunsTheWholeCvFlow() = runBlocking<Unit> {
        val repo = FakeCvRepository(TestDispatchers, latencyMillis = 0L)

        val files = ok(feature, "loadFiles") { repo.loadFiles() }
        TerminalReport.expectTrue(feature, files.isNotEmpty(), "default must carry CV files")
        val first = files.first()

        ok(feature, "uploadCv") { repo.uploadCv("cv-new.pdf", 180) }
        ok(feature, "replaceCv(${first.id})") { repo.replaceCv(first.id, "cv-new.pdf", 180) }
        ok(feature, "analyzeCv(${first.id})") { repo.analyzeCv(first.id) }

        val suggestions = ok(feature, "loadSuggestions(${first.id})") { repo.loadSuggestions(first.id) }
        val pending = suggestions.suggestions.firstOrNull()
        TerminalReport.expectTrue(feature, pending != null, "default must carry at least one suggestion")
        if (pending != null) {
            val afterAccept = ok(feature, "decideSuggestion(ACCEPTED)") {
                repo.decideSuggestion(first.id, pending.id, CvSuggestionDecision.ACCEPTED)
            }
            TerminalReport.expectTrue(
                feature,
                afterAccept.suggestions.any { it.id == pending.id && it.decision == CvSuggestionDecision.ACCEPTED },
                "the decision must come back applied on the returned set"
            )
            ok(feature, "decideSuggestion(REJECTED)") {
                repo.decideSuggestion(first.id, pending.id, CvSuggestionDecision.REJECTED)
            }
            Unit
        }

        ok(feature, "confirmReview(${first.id})") { repo.confirmReview(first.id) }
        ok(feature, "deleteCv(${first.id})") { repo.deleteCv(first.id) }
        Unit
    }

    @Test
    fun editSuggestionStoresTheLevel() = runBlocking<Unit> {
        val repo = FakeCvRepository(TestDispatchers, latencyMillis = 0L)
        val set = ok(feature, "editSuggestion(skill level)") {
            repo.editSuggestion(
                FakeCvRepository.CV_ACTIVE_ID,
                "sug-sql",
                CvSuggestionFields(level = SkillLevel.ADVANCED)
            )
        }
        val skill = set.suggestions.first { it.id == "sug-sql" }
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, skill.fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, skill.decision)
        TerminalReport.step(feature, "the edit keeps the decision pending")
    }

    @Test
    fun editSuggestionStoresExperienceFields() = runBlocking<Unit> {
        val repo = FakeCvRepository(TestDispatchers, latencyMillis = 0L)
        val set = ok(feature, "editSuggestion(experience)") {
            repo.editSuggestion(
                FakeCvRepository.CV_ACTIVE_ID,
                "sug-intern",
                CvSuggestionFields(
                    title = "Data Intern",
                    company = "New Co",
                    startDate = "2025-01-01",
                    isCurrent = true
                )
            )
        }
        val item = set.suggestions.first { it.id == "sug-intern" }
        TerminalReport.expectEquals(feature, "New Co", item.fields.company)
        TerminalReport.expectEquals(feature, "Data Intern · New Co", item.title)
        TerminalReport.expectTrue(feature, item.fields.isCurrent, "the current flag is stored")
        TerminalReport.expectEquals(feature, null, item.fields.endDate)
        TerminalReport.expectTrue(feature, !item.needsReview, "a complete current job is confirmable")
        TerminalReport.step(feature, "experience edit")
    }

    @Test
    fun emptyScenarioReturnsNoFiles() = runBlocking<Unit> {
        val repo = FakeCvRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CvScenario.EMPTY
        )
        val files = ok(feature, "loadFiles under EMPTY") { repo.loadFiles() }
        TerminalReport.expectTrue(feature, files.isEmpty(), "EMPTY must return an empty list")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeCvRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CvScenario.ERROR
        )
        failed(feature, "loadFiles under ERROR") { repo.loadFiles() }
        failed(feature, "uploadCv under ERROR") { repo.uploadCv("cv.pdf", 100) }
        failed(feature, "replaceCv under ERROR") { repo.replaceCv("cv-1", "cv.pdf", 100) }
        failed(feature, "deleteCv under ERROR") { repo.deleteCv("cv-1") }
        failed(feature, "analyzeCv under ERROR") { repo.analyzeCv("cv-1") }
        failed(feature, "loadSuggestions under ERROR") { repo.loadSuggestions("cv-1") }
        failed(feature, "confirmReview under ERROR") { repo.confirmReview("cv-1") }
        failed(feature, "decideSuggestion under ERROR") {
            repo.decideSuggestion("cv-1", "sug-1", CvSuggestionDecision.ACCEPTED)
        }
        failed(feature, "editSuggestion under ERROR") {
            repo.editSuggestion("cv-1", "sug-1", CvSuggestionFields(level = SkillLevel.ADVANCED))
        }
    }
}
