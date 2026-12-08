package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.AcademicScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeAcademicRepository
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** السجل الأكاديمي — التحميل الناجح والفشل. */
class FakeAcademicRepositoryTest {

    private val feature = "Academic"

    @Test
    fun defaultScenarioLoadsRecord() = runBlocking<Unit> {
        val repo = FakeAcademicRepository(TestDispatchers, latencyMillis = 0L)
        val record = ok(feature, "loadAcademicRecord") { repo.loadAcademicRecord() }
        TerminalReport.expectTrue(feature, record.gpa > 0.0, "GPA must be a real number")
        TerminalReport.expectTrue(feature, record.gpaScale > 0.0, "GPA scale must be set")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeAcademicRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = AcademicScenario.ERROR
        )
        failed(feature, "loadAcademicRecord under ERROR") { repo.loadAcademicRecord() }
    }
}
