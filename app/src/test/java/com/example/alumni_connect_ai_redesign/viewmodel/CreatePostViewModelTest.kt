package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CreatePostViewModel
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

/** إنشاء منشور: تحميل الهويات، المرفقات، النشر، وخطأ المسودة. */
class CreatePostViewModelTest {

    private val feature = "CreatePostViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = CreatePostViewModel(
        communityRepository = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L),
        savedState = SavedStateHandle()
    )

    @Test
    fun initLoadsTheActors() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoadingActors, "actors must finish loading")
        TerminalReport.expectTrue(feature, vm.state.value.actors.isNotEmpty(), "actors must be in state")
        TerminalReport.step(feature, "init -> loadActors")
    }

    @Test
    fun attachmentsCanBeAddedAndRemoved() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAddAttachment()
        TerminalReport.expectEquals(feature, 1, vm.state.value.attachmentCount)
        TerminalReport.step(feature, "onAddAttachment")

        val attachment = vm.state.value.attachments.first()
        vm.onRemoveAttachment(attachment.id)
        TerminalReport.expectEquals(feature, 0, vm.state.value.attachmentCount)
        TerminalReport.step(feature, "onRemoveAttachment")
    }

    @Test
    fun publishingStoresTheNewPostId() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onActorSelected(vm.state.value.actors.first().id)
        vm.onBodyChange("منشور تجريبي من الاختبار")
        vm.onPublish()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isPublishing, "publishing must settle")
        TerminalReport.expectTrue(feature, vm.state.value.publishedPostId != null, "the new post id must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "onPublish")

        vm.onPublishedHandled()
        TerminalReport.expectTrue(feature, vm.state.value.publishedPostId == null, "the one-shot id must clear")
        TerminalReport.step(feature, "onPublishedHandled")
    }

    @Test
    fun anEmptyBodyIsADraftErrorNotANetworkCall() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onActorSelected(vm.state.value.actors.first().id)
        vm.onPublish()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.draftError != null, "an empty body must be a draft error")
        TerminalReport.expectTrue(feature, vm.state.value.publishedPostId == null, "nothing may be published")
        TerminalReport.step(feature, "onPublish with an empty body")

        vm.onDraftErrorShown()
        TerminalReport.expectTrue(feature, vm.state.value.draftError == null, "the draft error must clear")
        TerminalReport.step(feature, "onDraftErrorShown")
    }
}
