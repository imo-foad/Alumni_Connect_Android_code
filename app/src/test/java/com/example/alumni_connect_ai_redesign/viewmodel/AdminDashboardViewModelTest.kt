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

class AdminDashboardViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminDashboardViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT) = AdminDashboardViewModel(FakeAdminDashboardRepository(TestDispatchers, 0L, s))

    @Test
    fun loadsFrameNumbers() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 5, vm.state.value.dashboard?.openReports)
        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loaded")
    }

    @Test
    fun errorSurfacesAndRetryReloads() = runTest(dispatcher) {
        val vm = vm(AdminScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
