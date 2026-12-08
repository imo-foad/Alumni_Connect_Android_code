package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.CvScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCvRepository
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvFilesEvent
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvFilesViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.flow.first

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** ملفات السيرة: التحميل، القائمة، الرفع، التحليل، والحذف. */
class CvFilesViewModelTest {

    private val feature = "CvFilesViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: CvScenario = CvScenario.DEFAULT) = CvFilesViewModel(
        cvRepository = FakeCvRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        savedState = SavedStateHandle()
    )

    @Test
    fun initLoadsTheFiles() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.files.isNotEmpty(), "files must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun theMenuOpensAndCloses() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onOpenMenu()
        TerminalReport.expectTrue(feature, vm.state.value.menuOpen, "the menu must open")
        vm.onDismissMenu()
        TerminalReport.expectTrue(feature, !vm.state.value.menuOpen, "the menu must close")
        TerminalReport.step(feature, "onOpenMenu / onDismissMenu")
    }

    @Test
    fun uploadRequestAsksTheScreenForAFile() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onUploadRequested()
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is CvFilesEvent.PickRequested,
            "onUploadRequested must emit PickRequested"
        )
        TerminalReport.step(feature, "onUploadRequested -> PickRequested")
    }

    @Test
    fun pickingAFileUploadsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.files.size

        vm.onFilePicked("cv-new.pdf", 180)
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before + 1, vm.state.value.files.size)
        TerminalReport.expectTrue(feature, !vm.state.value.isUploading, "uploading must settle")
        TerminalReport.step(feature, "onFilePicked")
    }

    @Test
    fun analyzingEmitsAnalyzed() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAnalyze()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isAnalyzing, "analyzing must settle")
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is CvFilesEvent.Analyzed,
            "onAnalyze must emit Analyzed"
        )
        TerminalReport.step(feature, "onAnalyze -> Analyzed")
    }

    @Test
    fun theDeleteAndReplacePathsSettle() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onReanalyzeRequested()
        vm.onReplaceRequested()
        vm.onDeleteFile()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isDeleting, "deleting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "these paths must not push a load error")
        TerminalReport.step(feature, "reanalyze / replace / delete")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = viewModel(CvScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
