package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeIdentityRepository
import com.example.alumni_connect_ai_redesign.data.repository.IdentityScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الهويات — تحميل وتفعيل، والحالة اللي مفيش فيها هويات. */
class FakeIdentityRepositoryTest {

    private val feature = "Identities"

    @Test
    fun defaultScenarioActivatesEveryIdentity() = runBlocking<Unit> {
        val repo = FakeIdentityRepository(TestDispatchers, latencyMillis = 0L)
        val identities = ok(feature, "loadIdentities") { repo.loadIdentities() }
        TerminalReport.expectTrue(feature, identities.isNotEmpty(), "default must carry identities")

        identities.forEach { identity ->
            val after = ok(feature, "activateIdentity(${identity.id})") {
                repo.activateIdentity(identity.id)
            }
            TerminalReport.expectTrue(
                feature,
                after.any { it.isActive },
                "exactly one identity must stay active after activating ${identity.id}"
            )
            TerminalReport.expectEquals(
                "$feature/one active identity",
                1,
                after.count { it.isActive }
            )
        }
    }

    @Test
    fun noneScenarioLoadsNoIdentities() = runBlocking<Unit> {
        val repo = FakeIdentityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = IdentityScenario.NONE
        )
        val identities = ok(feature, "loadIdentities under NONE") { repo.loadIdentities() }
        TerminalReport.expectTrue(feature, identities.isEmpty(), "NONE must return an empty list")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeIdentityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = IdentityScenario.ERROR
        )
        failed(feature, "loadIdentities under ERROR") { repo.loadIdentities() }
        failed(feature, "activateIdentity under ERROR") { repo.activateIdentity("id-1") }
    }
}
