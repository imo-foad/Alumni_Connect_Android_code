package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.homeRoute
import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.EntryRules
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** قرار الدخول من هويات الحساب. */
class EntryRulesTest {

    private val feature = "EntryRules"

    private fun id(kind: IdentityKind) = Identity("i-${kind.name}", kind, "p", 0L, false)

    @Test
    fun singleIdentityGoesStraightToItsHome() {
        for (kind in IdentityKind.values()) {
            val dest = EntryRules.resolve(AccountIdentities(listOf(id(kind)), "i-${kind.name}"))
            TerminalReport.expectEquals(feature, EntryDestination.Home(kind), dest)
        }
        TerminalReport.step(feature, "one identity -> home")
    }

    @Test
    fun severalOrNoIdentitiesGoToTheIdentitiesScreen() {
        val several = AccountIdentities(listOf(id(IdentityKind.GRADUATE), id(IdentityKind.STUDENT)), "i-GRADUATE")
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, EntryRules.resolve(several))
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, EntryRules.resolve(AccountIdentities(emptyList(), null)))
        TerminalReport.step(feature, "several/none -> identities")
    }

    @Test
    fun everyKindHasAHomeRoute() {
        TerminalReport.expectEquals(feature, AppRoutes.MAIN, IdentityKind.GRADUATE.homeRoute())
        TerminalReport.expectEquals(feature, AppRoutes.ADMIN_DASHBOARD, IdentityKind.ADMIN.homeRoute())
        TerminalReport.expectEquals(feature, AppRoutes.COMPANY_DASHBOARD, IdentityKind.COMPANY.homeRoute())
        TerminalReport.step(feature, "home routes")
    }
}
