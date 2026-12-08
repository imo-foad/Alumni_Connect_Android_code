package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.HomeScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الرئيسية — أربع حالات: عادي، حساب جديد، فاضي، فشل. */
class FakeHomeRepositoryTest {

    private val feature = "Home"

    @Test
    fun defaultScenarioLoadsSnapshot() = runBlocking<Unit> {
        val repo = FakeHomeRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadHome") { repo.loadHome() }
        Unit
    }

    @Test
    fun newProfileScenarioLoadsSnapshot() = runBlocking<Unit> {
        val repo = FakeHomeRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = HomeScenario.NEW_PROFILE
        )
        ok(feature, "loadHome under NEW_PROFILE") { repo.loadHome() }
        Unit
    }

    @Test
    fun emptyScenarioLoadsSnapshot() = runBlocking<Unit> {
        val repo = FakeHomeRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = HomeScenario.EMPTY
        )
        ok(feature, "loadHome under EMPTY") { repo.loadHome() }
        Unit
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeHomeRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = HomeScenario.ERROR
        )
        failed(feature, "loadHome under ERROR") { repo.loadHome() }
    }
}
