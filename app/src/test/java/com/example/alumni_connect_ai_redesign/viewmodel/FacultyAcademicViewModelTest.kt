package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FacultyScenario
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeFacultyRepository
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyAcademicViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الملف الأكاديمي لعضو هيئة التدريس. */
class FacultyAcademicViewModelTest {

    private val feature = "FacultyAcademicViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheProfile() = runTest(dispatcher) {
        val vm = FacultyAcademicViewModel(FakeFacultyRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.profile != null, "the profile must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun missingAcademicRecordSetsEmptyStateInsteadOfError() = runTest(dispatcher) {
        val repository = object : FacultyRepository {
            override suspend fun loadProfile(): AppResult<FacultyProfile> =
                AppResult.Failure(AppError.NotFound("FACULTY_RECORD_NOT_FOUND"))

            override suspend fun loadProjects(page: PageRequest): AppResult<Page<FacultyProject>> =
                AppResult.Success(Page.single(emptyList()))

            override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> =
                AppResult.Failure(AppError.NotFound("FACULTY_PROJECT_NOT_FOUND"))
        }
        val vm = FacultyAcademicViewModel(repository)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.isEmpty, "missing academic record must be an empty state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "missing academic record must not be shown as an error")
        TerminalReport.expectTrue(feature, vm.state.value.profile == null, "missing academic record has no profile")
        TerminalReport.step(feature, "missing faculty record -> empty state")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = FacultyAcademicViewModel(
            FakeFacultyRepository(TestDispatchers, latencyMillis = 0L, scenario = FacultyScenario.ERROR)
        )
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
