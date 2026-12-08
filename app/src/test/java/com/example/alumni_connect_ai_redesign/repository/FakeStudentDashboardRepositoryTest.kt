package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeStudentDashboardRepository
import com.example.alumni_connect_ai_redesign.data.repository.StudentDashboardScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** لوحة الطالب — التحميل والفشل. */
class FakeStudentDashboardRepositoryTest {

    private val feature = "StudentDashboard"

    @Test
    fun defaultScenarioLoadsDashboard() = runBlocking<Unit> {
        val repo = FakeStudentDashboardRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadDashboard") { repo.loadDashboard() }
        Unit
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeStudentDashboardRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = StudentDashboardScenario.ERROR
        )
        failed(feature, "loadDashboard under ERROR") { repo.loadDashboard() }
    }
}
