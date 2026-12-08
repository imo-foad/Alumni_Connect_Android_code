package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommentRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedViewModel
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadViewModel
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** النشر باسم الشركة في التغذية والخيط + بطاقة الفرصة. */
class CompanyActingAsViewModelTest {

    private val feature = "CompanyActingAs"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun feed(role: CompanyRole) = CommunityFeedViewModel(
        FakeCommunityRepository(TestDispatchers, latencyMillis = 0L, companyRole = role)
    )

    private fun thread(role: CompanyRole) = ThreadViewModel(
        postId = "post-nile-analyst",
        commentRepository = FakeCommentRepository(TestDispatchers, latencyMillis = 0L, companyRole = role),
        communityRepository = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L, companyRole = role),
        savedState = SavedStateHandle()
    )

    @Test
    fun recruiterSeesTheSwitchAndCanSelectTheCompany() = runTest(dispatcher) {
        val vm = feed(CompanyRole.RECRUITER)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.showActingAs, "switch visible")
        val orgId = vm.state.value.actors.first { it.isOrganization }.id
        vm.onActAs(orgId)
        TerminalReport.expectEquals(feature, orgId, vm.state.value.actingAsId)
        val post = vm.state.value.posts.first()
        vm.onToggleLike(post.id)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.busyPostId == null, "like as company finishes")
        TerminalReport.step(feature, "feed acting as company")
    }

    @Test
    fun viewerNeverSeesTheSwitchAndCannotSelectTheCompany() = runTest(dispatcher) {
        val vm = feed(CompanyRole.VIEWER)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.showActingAs, "switch hidden")
        vm.onActAs("actor-nile")
        TerminalReport.expectEquals(feature, null, vm.state.value.actingAsId)
        TerminalReport.step(feature, "viewer blocked")
    }

    @Test
    fun feedCarriesTheOpportunityCardWithItsId() = runTest(dispatcher) {
        val vm = feed(CompanyRole.OWNER)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, "opp-data-analyst", vm.state.value.opportunity?.opportunityId)
        TerminalReport.step(feature, "opportunity card")
    }

    @Test
    fun threadCommentsAsTheCompanyWhenSelected() = runTest(dispatcher) {
        val vm = thread(CompanyRole.OWNER)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.showActingAs, "switch visible in thread")
        val orgId = vm.state.value.actors.first { it.isOrganization }.id
        vm.onActAs(orgId)
        vm.onDraftChange("رد باسم الشركة")
        vm.onSend()
        advanceUntilIdle()
        val last = vm.state.value.comments.last()
        TerminalReport.expectTrue(feature, last.author.isOrganization, "comment author must be the company")
        TerminalReport.step(feature, "thread comment as company")
    }

    @Test
    fun threadViewerCannotActAsTheCompany() = runTest(dispatcher) {
        val vm = thread(CompanyRole.VIEWER)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.showActingAs, "hidden")
        vm.onActAs("actor-nile")
        TerminalReport.expectEquals(feature, null, vm.state.value.actingAsId)
        TerminalReport.step(feature, "viewer blocked in thread")
    }
}
