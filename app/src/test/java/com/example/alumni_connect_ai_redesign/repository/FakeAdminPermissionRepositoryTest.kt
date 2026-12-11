package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminPermissionRepositoryTest {
    private val feature = "AdminGrantAction"
    private val id = "123e4567-e89b-42d3-a456-426614174000"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminPermissionRepository(TestDispatchers, 0L, s)

    @Test
    fun grantAndRevokeNeedUuidAndReason() = runBlocking<Unit> {
        val repo = repo()
        failed(feature, "bad uuid") { repo.setAdmin(AdminGrantAction.GRANT, "abc", "good reason") }
        failed(feature, "short reason") { repo.setAdmin(AdminGrantAction.GRANT, id, "short") }
        failed(feature, "unknown user") { repo.setAdmin(AdminGrantAction.GRANT, ADMIN_UNKNOWN_ID, "good reason") }
        TerminalReport.expectEquals(feature, AdminGrantAction.GRANT, ok(feature, "grant") { repo.setAdmin(AdminGrantAction.GRANT, id, "good reason") }.action)
        TerminalReport.expectEquals(feature, AdminGrantAction.REVOKE, ok(feature, "revoke") { repo.setAdmin(AdminGrantAction.REVOKE, id, "good reason") }.action)
        failed(feature, "error") { repo(AdminScenario.ERROR).setAdmin(AdminGrantAction.GRANT, id, "good reason") }
    }
}
