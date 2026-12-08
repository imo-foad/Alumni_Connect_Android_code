package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyFieldError
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyCreateEvent
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyCreateViewModel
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

/** إنشاء شركة (٤١): تحقق، مسودة في SavedStateHandle، وإرسال مرة واحدة. */
class CompanyCreateViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyCreateViewModel"
    private val saved = SavedStateHandle()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(scenario: CompanyScenario = CompanyScenario.NO_COMPANY) = CompanyCreateViewModel(
        FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        saved
    )

    @Test
    fun blankNameBlocksSubmit() = runTest(dispatcher) {
        val vm = vm()
        vm.onWebsiteChange("https://nile.example")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, setOf(CompanyFieldError.NAME_REQUIRED), vm.state.value.fieldErrors)
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "not submitting")
        TerminalReport.step(feature, "validation")
    }

    @Test
    fun badWebsiteIsRejected() = runTest(dispatcher) {
        val vm = vm()
        vm.onNameChange("Nile")
        vm.onWebsiteChange("nile")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, setOf(CompanyFieldError.WEBSITE_INVALID), vm.state.value.fieldErrors)
    }

    @Test
    fun draftSurvivesANewViewModel() = runTest(dispatcher) {
        val vm = vm()
        vm.onNameChange("Nile")
        vm.onDescriptionChange("analytics")
        val restored = vm()
        TerminalReport.expectEquals(feature, "Nile", restored.state.value.draft.name)
        TerminalReport.expectEquals(feature, "analytics", restored.state.value.draft.description)
        TerminalReport.step(feature, "saved state")
    }

    @Test
    fun submitCreatesOnceAndClearsTheDraft() = runTest(dispatcher) {
        val vm = vm()
        vm.onNameChange("Nile")
        vm.submit()
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyCreateEvent.Created, "created event")
        TerminalReport.expectEquals(feature, "", saved.get<String>("company_name").orEmpty())
        TerminalReport.step(feature, "submit")
    }
}
