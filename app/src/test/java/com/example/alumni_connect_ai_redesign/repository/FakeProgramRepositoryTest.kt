package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeProgramRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProgramScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** تفاصيل البرنامج والتسجيل والإلغاء. */
class FakeProgramRepositoryTest {

    private val feature = "Program"

    private val programId = "prog-python-2027"
    private val registrationId = "reg-python-2027"

    @Test
    fun defaultScenarioLoadsProgramAndRegistration() = runBlocking<Unit> {
        val repo = FakeProgramRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadProgram") { repo.loadProgram(programId) }
        ok(feature, "loadRegistration") { repo.loadRegistration(registrationId) }
        ok(feature, "cancelRegistration") { repo.cancelRegistration(registrationId) }
        Unit
    }

    @Test
    fun waitlistedScenarioLoadsProgram() = runBlocking<Unit> {
        val repo = FakeProgramRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ProgramScenario.WAITLISTED
        )
        ok(feature, "loadProgram under WAITLISTED") { repo.loadProgram(programId) }
        Unit
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeProgramRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ProgramScenario.ERROR
        )
        failed(feature, "loadProgram under ERROR") { repo.loadProgram(programId) }
        failed(feature, "loadRegistration under ERROR") { repo.loadRegistration(registrationId) }
        failed(feature, "cancelRegistration under ERROR") { repo.cancelRegistration(registrationId) }
    }
}
