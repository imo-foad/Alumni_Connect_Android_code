package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الجلسة — الحفظ والاسترجاع والمسح. */
class FakeSessionRepositoryTest {

    private val feature = "Session"

    @Test
    fun restoreOnAFreshInstallStaysSignedOut() = runBlocking<Unit> {
        val repo = FakeSessionRepository(TestDispatchers)
        repo.restore()
        TerminalReport.expectTrue(
            feature,
            repo.state.value is SessionState.SignedOut,
            "a fresh install must be signed out"
        )
        TerminalReport.step(feature, "restore()")
        TerminalReport.expectTrue(
            feature,
            repo.currentAccessToken() == null,
            "no token before signing in"
        )
        TerminalReport.step(feature, "currentAccessToken()")
    }

    @Test
    fun saveThenClearMovesTheStateBothWays() = runBlocking<Unit> {
        val repo = FakeSessionRepository(TestDispatchers)
        val tokens = AccountTokens(
            accessToken = "access-1",
            refreshToken = "refresh-1",
            expiresAtEpochSeconds = null
        )
        repo.save(tokens)
        TerminalReport.step(feature, "save(tokens)")
        TerminalReport.expectTrue(
            feature,
            repo.state.value is SessionState.Authenticated,
            "save must switch the state to authenticated"
        )
        TerminalReport.expectEquals(feature, "access-1", repo.currentAccessToken())

        repo.clear()
        TerminalReport.step(feature, "clear()")
        TerminalReport.expectTrue(
            feature,
            repo.state.value is SessionState.SignedOut,
            "clear must switch the state back to signed out"
        )
        TerminalReport.expectTrue(feature, repo.currentAccessToken() == null, "clear must drop the token")
    }

    @Test
    fun restoreWithAPersistedSessionComesBackAuthenticated() = runBlocking<Unit> {
        val repo = FakeSessionRepository(TestDispatchers, startSignedIn = true)
        repo.restore()
        TerminalReport.step(feature, "restore() with startSignedIn")
        TerminalReport.expectTrue(
            feature,
            repo.state.value is SessionState.Authenticated,
            "a persisted session must restore as authenticated"
        )
    }
}
