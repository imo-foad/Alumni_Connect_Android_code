package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminOwnershipRepositoryTest {
    private val feature = "AdminOwnership"
    private val id = "123e4567-e89b-42d3-a456-426614174000"
    private val other = "223e4567-e89b-42d3-a456-426614174000"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminOwnershipRepository(TestDispatchers, 0L, s)

    @Test
    fun ownerAndCreatorTransfers() = runBlocking<Unit> {
        val repo = repo()
        val draft = OwnershipTransferDraft(id, other, "good reason")
        TerminalReport.expectEquals(feature, OwnershipKind.OWNER, ok(feature, "owner") { repo.transfer(OwnershipKind.OWNER, draft) }.kind)
        TerminalReport.expectEquals(feature, OwnershipKind.CREATOR, ok(feature, "creator") { repo.transfer(OwnershipKind.CREATOR, draft) }.kind)
        failed(feature, "bad company") { repo.transfer(OwnershipKind.OWNER, draft.copy(companyId = "x")) }
        failed(feature, "short reason") { repo.transfer(OwnershipKind.OWNER, draft.copy(reason = "no")) }
        failed(feature, "unknown") { repo.transfer(OwnershipKind.OWNER, draft.copy(newUserId = ADMIN_UNKNOWN_ID)) }
        failed(feature, "error") { repo(AdminScenario.ERROR).transfer(OwnershipKind.OWNER, draft) }
    }
}
