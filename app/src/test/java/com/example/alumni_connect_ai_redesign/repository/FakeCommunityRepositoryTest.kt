package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CommunityScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المجتمع — التغذية والمنشور والتفاعل والإبلاغ. */
class FakeCommunityRepositoryTest {

    private val feature = "Community"

    @Test
    fun defaultScenarioCoversFeedAndPostActions() = runBlocking<Unit> {
        val repo = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L)

        val feed = ok(feature, "loadFeed") { repo.loadFeed(cursor = null, pageSize = 10) }
        TerminalReport.expectTrue(feature, feed.posts.isNotEmpty(), "default must carry posts")

        val actors = ok(feature, "loadActors") { repo.loadActors() }
        TerminalReport.expectTrue(feature, actors.isNotEmpty(), "default must carry actors")

        val first = feed.posts.first()
        ok(feature, "toggleLike(${first.id})") { repo.toggleLike(first.id) }
        ok(feature, "sharePost(${first.id})") { repo.sharePost(first.id) }
        ok(feature, "reportPost(${first.id})") { repo.reportPost(first.id, "محتوى غير مناسب") }

        feed.highlight?.let { highlight ->
            ok(feature, "congratulate(${highlight.id})") { repo.congratulate(highlight.id) }
            Unit
        }

        ok(feature, "createPost") {
            repo.createPost(
                actorId = actors.first().id,
                body = "منشور تجريبي من الاختبار",
                attachmentCount = 0
            )
        }
        Unit
    }

    @Test
    fun emptyScenarioReturnsNoPosts() = runBlocking<Unit> {
        val repo = FakeCommunityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CommunityScenario.EMPTY
        )
        val feed = ok(feature, "loadFeed under EMPTY") { repo.loadFeed(cursor = null, pageSize = 10) }
        TerminalReport.expectTrue(feature, feed.posts.isEmpty(), "EMPTY must return no posts")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeCommunityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CommunityScenario.ERROR
        )
        failed(feature, "loadFeed under ERROR") { repo.loadFeed(cursor = null, pageSize = 10) }
        failed(feature, "loadActors under ERROR") { repo.loadActors() }
        failed(feature, "toggleLike under ERROR") { repo.toggleLike("post-1") }
        failed(feature, "congratulate under ERROR") { repo.congratulate("hl-1") }
        failed(feature, "sharePost under ERROR") { repo.sharePost("post-1") }
        failed(feature, "reportPost under ERROR") { repo.reportPost("post-1", "سبب") }
        failed(feature, "createPost under ERROR") { repo.createPost("actor-1", "نص", 0) }
    }
}

/** الإعجاب باسم الشركة: المسموح بيعدّي، والـVIEWER بيترفض. */
class FakeCommunityActingAsTest {

    private val feature = "CommunityActingAs"

    @Test
    fun recruiterCanLikeAsTheCompanyButViewerIsForbidden() = runBlocking<Unit> {
        val allowed = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L, companyRole = com.example.alumni_connect_ai_redesign.domain.model.CompanyRole.RECRUITER)
        val first = ok(feature, "loadFeed") { allowed.loadFeed(cursor = null, pageSize = 10) }.posts.first()
        ok(feature, "toggleLike as company") { allowed.toggleLike(first.id, "actor-nile") }

        val viewer = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L, companyRole = com.example.alumni_connect_ai_redesign.domain.model.CompanyRole.VIEWER)
        failed(feature, "toggleLike as company (viewer)") { viewer.toggleLike(first.id, "actor-nile") }
        failed(feature, "createPost as company (viewer)") { viewer.createPost("actor-nile", "نص", 0) }
    }
}
