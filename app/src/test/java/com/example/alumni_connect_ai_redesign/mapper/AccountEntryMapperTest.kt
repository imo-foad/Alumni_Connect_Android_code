package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.AccountEntryMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountIdentitiesDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityDto
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** DTO هويات الحساب -> النموذج. */
class AccountEntryMapperTest {

    private val feature = "AccountEntryMapper"

    private fun dto(kind: String) = IdentityDto("i1", kind, "نظم", "2026-11-12T09:00:00Z", true, "خ")

    @Test
    fun mapsKindDefaultAndVerification() {
        val result = AccountEntryMapper.toDomain(AccountIdentitiesDto(listOf(dto("COMPANY")), "i1"))
        TerminalReport.expectEquals(feature, IdentityKind.COMPANY, result.identities.single().kind)
        TerminalReport.expectEquals(feature, "i1", result.defaultIdentity?.id)
        TerminalReport.step(feature, "maps")
    }

    @Test
    fun unknownRoleIsAParseFailure() {
        val failure = runCatching { AccountEntryMapper.toDomain(dto("SUPERUSER")) }.exceptionOrNull()
        TerminalReport.expectTrue(
            feature,
            failure is TransportFailure && failure.error == TransportError.Parse,
            "unknown role must fail parse"
        )
        TerminalReport.step(feature, "unknown role")
    }
}
