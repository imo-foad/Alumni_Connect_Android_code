package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache
import com.example.alumni_connect_ai_redesign.data.repository.RealCommunityRepository
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المجتمع الحقيقي: التغذية، الهويات، الإعجاب، المشاركة، والنشر. */
class RealCommunityRepositoryTest {

    private val feature = "RealCommunity"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val post1 = "11111111-1111-1111-1111-111111111111"
    private val post2 = "22222222-2222-2222-2222-222222222222"
    private val actorHuman = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val actorOrg = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
    private val unknownActor = "cccccccc-cccc-cccc-cccc-cccccccccccc"

    private fun gateway(transport: ScriptedTransport) =
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)

    private fun repo(transport: ScriptedTransport, cache: SocialPostCache = SocialPostCache()) =
        RealCommunityRepository(gateway = gateway(transport), cache = cache)

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val feedRow = """{"id":"$post1","actor_id":"$actorHuman","actor_type":"HUMAN",
        "actor_name":"Sara Ali","actor_avatar_url":null,"actor_verified":false,
        "content":"اول منشور","created_at":"2026-11-18T09:00:00.250000+00:00",
        "likes_count":3,"comments_count":2,"liked_by_me":false,"saved_by_me":false}"""

    private val actorHumanRow = """{"actor_id":"$actorHuman","actor_type":"HUMAN",
        "display_name":"Sara Ali","avatar_url":null,"organization_verified":false,
        "membership_role":null,"can_publish":true}"""

    private val actorOrgRow = """{"actor_id":"$actorOrg","actor_type":"ORGANIZATION",
        "display_name":"Nile Apps","avatar_url":null,"organization_verified":true,
        "membership_role":"RECRUITER","can_publish":true}"""

    @Test
    fun feedMapsRowsAndCachesThem() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[$feedRow]")
        val cache = SocialPostCache()
        val page = TerminalReport.expectSuccess(feature, repo(transport, cache).loadFeed(null, 5))

        val post = page.posts.single()
        TerminalReport.expectEquals(feature, post1, post.id)
        TerminalReport.expectEquals(feature, "اول منشور", post.body)
        TerminalReport.expectEquals(feature, "Sara Ali", post.author.displayName)
        TerminalReport.expectEquals(feature, false, post.author.isOrganization)
        TerminalReport.expectEquals(feature, 3, post.likeCount)
        TerminalReport.expectEquals(feature, 2, post.commentCount)
        TerminalReport.expectEquals(feature, false, page.hasMore)
        TerminalReport.expectEquals(feature, null, page.highlight)
        TerminalReport.expectEquals(feature, post1, cache.get(post1)?.id)

        val call = transport.requests[0]
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/get_social_feed_v3", call.url)
        TerminalReport.expectEquals(feature, "{\"p_limit\":5}", call.body.orEmpty())
        TerminalReport.step(feature, "feed page")
    }

    @Test
    fun aCursorSendsBothKeysetFields() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[]")
        TerminalReport.expectSuccess(
            feature,
            repo(transport).loadFeed("2026-11-18T09:00:00+00:00|$post1", 5)
        )
        TerminalReport.expectEquals(
            feature,
            "{\"p_limit\":5,\"p_before_created_at\":\"2026-11-18T09:00:00+00:00\"," +
                "\"p_before_id\":\"$post1\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "keyset cursor")
    }

    @Test
    fun likeTogglesAndAConflictCountsAsDone() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[$actorHumanRow,$actorOrgRow]")
            .respond(200, "[$feedRow]")
            .respond(200, "true")
            .respond(409, "{\"message\":\"ALREADY_LIKED\"}")
        val repo = repo(transport)
        TerminalReport.expectSuccess(feature, repo.loadActors())
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        // الشاشة بتبعت null للحساب الشخصي، والمستودع بيبعته كمعرّف هوية لأن
        // السيرفر بيرفض null.
        val liked = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, liked.likedByMe)
        TerminalReport.expectEquals(feature, 4, liked.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/like_social_post_v2", transport.requests[2].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_post_id\":\"$post1\",\"p_actor_id\":\"$actorHuman\"}",
            transport.requests[2].body.orEmpty()
        )

        val unchanged = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, unchanged.likedByMe)
        TerminalReport.expectEquals(feature, 4, unchanged.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/unlike_social_post_v2", transport.requests[3].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_post_id\":\"$post1\",\"p_actor_id\":\"$actorHuman\"}",
            transport.requests[3].body.orEmpty()
        )
        TerminalReport.step(feature, "like, then unlike conflicts")
    }

    @Test
    fun aLikeWithoutALoadedActorFailsBeforeTheNetwork() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[$feedRow]")
        val repo = repo(transport)
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        val failure = failureOf(repo.toggleLike(post.id, null))
        TerminalReport.expectTrue(feature, failure is AppError.NotFound, "a missing actor is a not-found")
        TerminalReport.expectEquals(feature, 1, transport.requests.size)
        TerminalReport.step(feature, "no actor -> no call")
    }

    @Test
    fun actorsDriveTheComposerAndCreationNeedsOne() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[$actorHumanRow,$actorOrgRow]")
            .respond(
                200,
                "{\"post_id\":\"$post2\",\"actor_id\":\"$actorHuman\"," +
                    "\"content\":\"منشور جديد\",\"created_at\":\"2026-11-18T10:00:00+00:00\"}"
            )
        val repo = repo(transport)

        val actors = TerminalReport.expectSuccess(feature, repo.loadActors())
        TerminalReport.expectEquals(feature, 2, actors.size)
        TerminalReport.expectEquals(feature, true, actors[1].isOrganization)
        TerminalReport.expectEquals(feature, true, actors[1].isVerified)

        val created = TerminalReport.expectSuccess(feature, repo.createPost(actorHuman, "منشور جديد", 0))
        TerminalReport.expectEquals(feature, "منشور جديد", created.body)
        TerminalReport.expectEquals(feature, "Sara Ali", created.author.displayName)
        TerminalReport.expectEquals(
            feature,
            "{\"p_actor_id\":\"$actorHuman\",\"p_content\":\"منشور جديد\"}",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("SOCIAL_MEDIA_UPLOAD_NOT_WIRED"),
            failureOf(repo.createPost(actorHuman, "منشور", 2))
        )
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("SOCIAL_ACTOR_NOT_FOUND"),
            failureOf(repo.createPost(unknownActor, "منشور", 0))
        )
        TerminalReport.step(feature, "actors and creation")
    }

    @Test
    fun shareReturnsThePostTextBecauseTheContractHasNoPublicLink() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[$feedRow]")
        val repo = repo(transport)
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        val text = TerminalReport.expectSuccess(feature, repo.sharePost(post.id))
        TerminalReport.expectEquals(feature, "اول منشور", text)
        TerminalReport.expectEquals(feature, 1, transport.requests.size)
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("SOCIAL_POST_NOT_FOUND"),
            failureOf(repo.sharePost(post2))
        )
        TerminalReport.step(feature, "share copies the text")
    }
}
