package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.*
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

class AdminJobFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminJobFormViewModel"
    private fun vm(jobId: String? = null, saved: SavedStateHandle = SavedStateHandle()) =
        AdminJobFormViewModel(FakeAdminPlatformJobRepository(TestDispatchers, 0L), saved, jobId)

    @Test
    fun blankFieldsShowErrorsAndSaveNothing() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.save(publish = false)
        advanceUntilIdle()
        TerminalReport.expectEquals(
            feature,
            setOf(PlatformJobFieldError.TITLE_REQUIRED, PlatformJobFieldError.DESCRIPTION_REQUIRED),
            vm.state.value.fieldErrors
        )
    }

    @Test
    fun draftIsKeptInSavedStateAndPublishEmitsEvent() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val vm = vm(saved = saved)
        vm.onTitle("QA Engineer")
        vm.onDescription("Test the platform")
        TerminalReport.expectEquals(feature, "QA Engineer", saved.get<String>("job_title"))
        vm.save(publish = true)
        advanceUntilIdle()
        val event = vm.events.first()
        TerminalReport.expectTrue(feature, event is AdminJobFormEvent.Saved && event.published, "published")
        TerminalReport.expectEquals(feature, null, saved.get<String>("job_title"))
    }

    @Test
    fun editLoadsTheDraftAndRejectsAPublishedJob() = runTest(dispatcher) {
        val edit = vm("pj-1")
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, "Platform Data Analyst", edit.state.value.draft.title)
        val published = vm("pj-2")
        advanceUntilIdle()
        published.save(publish = false)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, published.events.first() is AdminJobFormEvent.Failed, "conflict")
    }
}
