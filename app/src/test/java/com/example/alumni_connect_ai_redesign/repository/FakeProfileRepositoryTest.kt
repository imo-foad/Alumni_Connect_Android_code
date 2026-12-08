package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProfileScenario
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الملف الشخصي — أكبر مستودع، فبيتغطى قسم قسم. */
class FakeProfileRepositoryTest {

    private val feature = "Profile"

    @Test
    fun defaultScenarioCoversHeaderAndProfessional() = runBlocking<Unit> {
        val repo = FakeProfileRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadProfile") { repo.loadProfile() }
        ok(feature, "loadProfessional") { repo.loadProfessional() }
        ok(feature, "saveProfessional") {
            repo.saveProfessional(
                employmentStatus = EmploymentStatus.SEEKING,
                location = "المنصورة",
                workModes = setOf(WorkMode.HYBRID, WorkMode.REMOTE)
            )
        }
        Unit
    }

    @Test
    fun defaultScenarioCoversSkills() = runBlocking<Unit> {
        val repo = FakeProfileRepository(TestDispatchers, latencyMillis = 0L)
        val page = ok(feature, "loadSkills") { repo.loadSkills(PageRequest.First) }
        TerminalReport.expectTrue(feature, page.items.isNotEmpty(), "default must carry skills")

        val added = ok(feature, "addSkill") {
            repo.addSkill(name = "Kotlin", level = SkillLevel.ADVANCED, years = 2)
        }
        TerminalReport.expectTrue(feature, added.any { it.name == "Kotlin" }, "addSkill must return the new skill")

        val target = page.items.first()
        ok(feature, "updateSkill(${target.id})") {
            repo.updateSkill(target.id, name = "Java", level = SkillLevel.INTERMEDIATE, years = 3)
        }
        ok(feature, "deleteSkill(${target.id})") { repo.deleteSkill(target.id) }
        Unit
    }

    @Test
    fun defaultScenarioCoversCareer() = runBlocking<Unit> {
        val repo = FakeProfileRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadCareer") { repo.loadCareer() }
        ok(feature, "setCurrentJob") {
            repo.setCurrentJob(title = "مهندس برمجيات", organization = "شركة تجريبية", startYear = 2026)
        }
        Unit
    }

    @Test
    fun hiddenPhotoScenarioKeepsPhotoHidden() = runBlocking<Unit> {
        val repo = FakeProfileRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ProfileScenario.HIDDEN_PHOTO
        )
        val profile = ok(feature, "loadProfile under HIDDEN_PHOTO") { repo.loadProfile() }
        TerminalReport.expectTrue(feature, !profile.photoVisible, "HIDDEN_PHOTO must hide the photo")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeProfileRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ProfileScenario.ERROR
        )
        failed(feature, "loadProfile under ERROR") { repo.loadProfile() }
        failed(feature, "loadProfessional under ERROR") { repo.loadProfessional() }
        failed(feature, "saveProfessional under ERROR") {
            repo.saveProfessional(EmploymentStatus.STUDENT, "المنصورة", setOf(WorkMode.ONSITE))
        }
        failed(feature, "loadSkills under ERROR") { repo.loadSkills(PageRequest.First) }
        failed(feature, "addSkill under ERROR") { repo.addSkill("Kotlin", SkillLevel.BEGINNER, 1) }
        failed(feature, "updateSkill under ERROR") {
            repo.updateSkill("skill-1", "Kotlin", SkillLevel.BEGINNER, 1)
        }
        failed(feature, "deleteSkill under ERROR") { repo.deleteSkill("skill-1") }
        failed(feature, "loadCareer under ERROR") { repo.loadCareer() }
        failed(feature, "setCurrentJob under ERROR") { repo.setCurrentJob("مهندس", "شركة", 2026) }
    }
}
