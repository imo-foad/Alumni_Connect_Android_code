package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyProfileViewModel
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الملف للقراءة فقط (٤٢): السجل، والدور، وغياب أي أمر تعديل. */
class CompanyProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyProfileViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(scenario: CompanyScenario = CompanyScenario.DEFAULT) =
        CompanyProfileViewModel(FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario))

    @Test
    fun verifiedProfileKeepsItsHistory() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val profile = vm.state.value.profile
        TerminalReport.expectEquals(feature, "Nile Analytics", profile?.name)
        TerminalReport.expectEquals(feature, 2, profile?.history?.size)
        TerminalReport.expectTrue(feature, profile?.website != null, "website shown")
        TerminalReport.step(feature, "verified")
    }

    @Test
    fun pendingProfileHasOneHistoryEntry() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.PENDING)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 1, vm.state.value.profile?.history?.size)
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
