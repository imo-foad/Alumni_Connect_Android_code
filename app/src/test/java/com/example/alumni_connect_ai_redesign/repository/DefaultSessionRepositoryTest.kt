package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.security.SecureStorageException
import com.example.alumni_connect_ai_redesign.data.session.DefaultSessionRepository
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.InMemoryTokenStore
import com.example.alumni_connect_ai_redesign.testkit.ScriptedRefresher
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Test

class DefaultSessionRepositoryTest {

    private val feature = "RealSession"
    private val now = 1_000L
    private val valid = AccountTokens("access-ok", "refresh-ok", now + 3_600L)
    private val expired = AccountTokens("access-old", "refresh-old", now - 10L)
    private val fresh = AccountTokens("access-new", "refresh-new", now + 20_000L)

    private class Rig(
        val store: InMemoryTokenStore,
        val refresher: ScriptedRefresher,
        val clock: FixedClock
    ) {
        var cleared = 0
        val repo = DefaultSessionRepository(store, clock, refresher, TestDispatchers) { cleared++ }
    }

    private fun rig(
        stored: AccountTokens?,
        outcome: () -> AppResult<AccountTokens> = { AppResult.Failure(AppError.Unknown) }
    ) = Rig(InMemoryTokenStore(stored), ScriptedRefresher(outcome), FixedClock(now))

    @Test
    fun restoreWithoutAndWithAValidSession() = runBlocking<Unit> {
        val empty = rig(null)
        empty.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, empty.repo.state.value)
        val ok = rig(valid)
        ok.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.Authenticated(valid), ok.repo.state.value)
        TerminalReport.expectEquals(feature, "access-ok", ok.repo.currentAccessToken())
        TerminalReport.expectEquals(feature, 0, ok.refresher.calls)
        TerminalReport.step(feature, "restore empty and valid")
    }

    @Test
    fun unreadableStorageMeansSignedOut() = runBlocking<Unit> {
        val rig = rig(valid)
        rig.store.failReads = true
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectEquals(feature, 1, rig.store.clearCount)
        TerminalReport.step(feature, "unreadable storage")
    }

    @Test
    fun expiredSessionIsRefreshedOnRestore() = runBlocking<Unit> {
        val rig = rig(expired) { AppResult.Success(fresh) }
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.Authenticated(fresh), rig.repo.state.value)
        TerminalReport.expectEquals(feature, fresh, rig.store.stored)
        TerminalReport.step(feature, "refresh replaces the whole pair")
    }

    @Test
    fun invalidGrantClearsTheSession() = runBlocking<Unit> {
        val rig = rig(expired) { AppResult.Failure(AppError.Unauthorized) }
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectTrue(feature, rig.store.stored == null, "stored pair removed")
        TerminalReport.expectEquals(feature, 1, rig.cleared)

        val unavailable = rig(expired) { AppResult.Failure(AppError.Forbidden("ACCOUNT_UNAVAILABLE")) }
        unavailable.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, unavailable.repo.state.value)
        TerminalReport.step(feature, "unauthorized and ACCOUNT_UNAVAILABLE clear")
    }

    @Test
    fun networkOrServerErrorKeepsTheStoredPair() = runBlocking<Unit> {
        for (error in listOf(AppError.NoInternet, AppError.ServerError(503), AppError.Forbidden("other"))) {
            val rig = rig(expired) { AppResult.Failure(error) }
            rig.repo.restore()
            TerminalReport.expectEquals(feature, SessionState.RefreshRequired(expired), rig.repo.state.value)
            TerminalReport.expectEquals(feature, expired, rig.store.stored)
            TerminalReport.expectEquals(feature, 0, rig.cleared)
        }
        TerminalReport.step(feature, "transient failures keep the pair")
    }

    @Test
    fun expiredWithoutARefreshTokenIsSignedOut() = runBlocking<Unit> {
        val rig = rig(AccountTokens("a", null, now - 1L))
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectEquals(feature, 0, rig.refresher.calls)
        TerminalReport.step(feature, "no refresh token")
    }

    @Test
    fun anExpiredTokenIsNeverReturned() = runBlocking<Unit> {
        val rig = rig(valid) { AppResult.Success(fresh) }
        rig.repo.restore()
        rig.clock.seconds = now + 7_200L
        TerminalReport.expectEquals(feature, "access-new", rig.repo.currentAccessToken())
        TerminalReport.expectEquals(feature, 1, rig.refresher.calls)

        val failing = rig(valid) { AppResult.Failure(AppError.NoInternet) }
        failing.repo.restore()
        failing.clock.seconds = now + 7_200L
        TerminalReport.expectTrue(feature, failing.repo.currentAccessToken() == null, "no stale token")
        TerminalReport.step(feature, "currentAccessToken refreshes or returns null")
    }

    @Test
    fun concurrentCallersShareOneRefresh() = runBlocking<Unit> {
        val rig = rig(valid) { AppResult.Success(fresh) }
        rig.repo.restore()
        rig.clock.seconds = now + 7_200L
        val gate = CompletableDeferred<Unit>()
        rig.refresher.gate = gate
        val first = async(start = CoroutineStart.UNDISPATCHED) { rig.repo.currentAccessToken() }
        val second = async(start = CoroutineStart.UNDISPATCHED) { rig.repo.currentAccessToken() }
        gate.complete(Unit)
        TerminalReport.expectEquals(feature, "access-new", first.await())
        TerminalReport.expectEquals(feature, "access-new", second.await())
        TerminalReport.expectEquals(feature, 1, rig.refresher.calls)
        TerminalReport.step(feature, "single-flight refresh")
    }

    @Test
    fun saveAndClear() = runBlocking<Unit> {
        val rig = rig(null)
        rig.repo.save(valid)
        TerminalReport.expectEquals(feature, SessionState.Authenticated(valid), rig.repo.state.value)
        TerminalReport.expectEquals(feature, valid, rig.store.stored)

        rig.repo.clear()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectTrue(feature, rig.store.stored == null, "store cleared")
        TerminalReport.expectEquals(feature, 1, rig.cleared)
        TerminalReport.step(feature, "save then local clear")
    }

    @Test
    fun aFailedWriteThrowsAndKeepsTheOldState() = runBlocking<Unit> {
        val rig = rig(null)
        rig.store.failWrites = true
        val failure = runCatching { rig.repo.save(valid) }.exceptionOrNull()
        TerminalReport.expectTrue(feature, failure is SecureStorageException, "save must surface the failure")
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.step(feature, "failed write")
    }
}
