package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.CommunityMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AchievementHighlightDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.MemberSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.CommunityFeedPage
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: تغذية زي الإطار ٢٣ (بطاقة إنجاز + منشورات + اقتراح تواصل).
 * - [EMPTY]: تغذية فاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class CommunityScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للمجتمع.
 *
 * بيحمل الحالة في الذاكرة كـ DTOs وبيعدّي كل رد على [CommunityMapper]، فأي
 * تغيير في شكل الشبكة بيقف عند الـ mapper. الإعجاب والتهنئة والنشر أوامر
 * بترجّع الكيان بعد التعديل.
 */
class FakeCommunityRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 420L,
    private val scenario: CommunityScenario = CommunityScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val companyRole: CompanyRole = CompanyRole.RECRUITER
) : CommunityRepository {

    private val actors: List<SocialActorDto> = CommunitySeed.actors().map { actor ->
        if (actor.actor_type == "organization") {
            actor.copy(
                company_role = companyRole.name,
                can_publish = companyRole != CompanyRole.VIEWER
            )
        } else {
            actor
        }
    }

    private var posts: List<CommunityPostDto> = CommunitySeed.posts(now)

    private var highlight: AchievementHighlightDto = CommunitySeed.highlight(now)

    private val suggestion: MemberSuggestionDto = CommunitySeed.suggestion()

    override suspend fun loadFeed(
        cursor: String?,
        pageSize: Int
    ): AppResult<CommunityFeedPage> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        if (scenario == CommunityScenario.EMPTY) {
            return@apiCall CommunityFeedPage(
                posts = emptyList(),
                highlight = null,
                suggestion = null,
                nextCursor = null,
                hasMore = false
            )
        }

        val start = cursor?.toIntOrNull() ?: 0
        val end = minOf(start + pageSize, posts.size)
        val slice = if (start >= posts.size) emptyList() else posts.subList(start, end)
        val next = if (end < posts.size) end.toString() else null

        CommunityFeedPage(
            posts = slice.map { CommunityMapper.toDomain(it) },
            // البطاقة والاقتراح في أول صفحة بس، زي ترتيب الإطار ٢٣.
            highlight = if (start == 0) CommunityMapper.toDomain(highlight) else null,
            suggestion = if (start == 0) CommunityMapper.toDomain(suggestion) else null,
            nextCursor = next,
            hasMore = next != null,
            opportunity = if (start == 0) CommunityMapper.toDomain(CommunitySeed.opportunityCard()) else null
        )
    }

    /** نفس قاعدة السيرفر: الجهة غير المسموحة ترجّع Forbidden. */
    private fun requireEligible(actorId: String?) {
        if (actorId == null) return
        val actor = actors.firstOrNull { it.id == actorId }
            ?: throw TransportFailure(TransportError.NotFound())
        if (!ActingAsRules.canActAs(CommunityMapper.toDomain(actor))) {
            throw TransportFailure(TransportError.Forbidden("actor_not_allowed"))
        }
    }

    override suspend fun loadActors(): AppResult<List<SocialActor>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        actors.filter { it.can_publish }.map { CommunityMapper.toDomain(it) }
    }

    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()
            requireEligible(actorId)

            val current = posts.firstOrNull { it.id == postId }
                ?: throw TransportFailure(TransportError.NotFound())
            val liked = !current.liked_by_me
            val updated = current.copy(
                liked_by_me = liked,
                like_count = (current.like_count + if (liked) 1 else -1).coerceAtLeast(0)
            )
            posts = posts.map { if (it.id == postId) updated else it }
            CommunityMapper.toDomain(updated)
        }

    override suspend fun toggleSave(postId: String): AppResult<CommunityPost> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val current = posts.firstOrNull { it.id == postId }
                ?: throw TransportFailure(TransportError.NotFound())
            val updated = current.copy(saved_by_me = !current.saved_by_me)
            posts = posts.map { if (it.id == postId) updated else it }
            CommunityMapper.toDomain(updated)
        }

    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            if (highlight.id != highlightId) throw TransportFailure(TransportError.NotFound())
            val done = !highlight.congratulated_by_me
            highlight = highlight.copy(
                congratulated_by_me = done,
                congrats_count = (highlight.congrats_count + if (done) 1 else -1).coerceAtLeast(0)
            )
            CommunityMapper.toDomain(highlight)
        }

    override suspend fun sharePost(postId: String): AppResult<String> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (posts.none { it.id == postId }) throw TransportFailure(TransportError.NotFound())
        "$SHARE_BASE$postId"
    }

    override suspend fun reportPost(postId: String, reason: String): AppResult<CommunityPost> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val current = posts.firstOrNull { it.id == postId }
                ?: throw TransportFailure(TransportError.NotFound())
            // الإبلاغ مش بيغيّر المنشور؛ بيرجع زي ما هو بعد ما اتسجّل عند الإشراف.
            if (reason.isBlank()) throw TransportFailure(TransportError.Validation())
            CommunityMapper.toDomain(current)
        }

    override suspend fun createPost(
        actorId: String,
        body: String,
        attachmentCount: Int
    ): AppResult<CommunityPost> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val author = actors.firstOrNull { it.id == actorId }
            ?: throw TransportFailure(TransportError.Validation("actor_not_allowed"))
        if (!ActingAsRules.canActAs(CommunityMapper.toDomain(author))) {
            throw TransportFailure(TransportError.Validation("actor_not_allowed"))
        }
        if (body.isBlank()) throw TransportFailure(TransportError.Validation("empty_body"))

        val created = CommunityPostDto(
            id = "post-" + now(),
            author = author,
            body = body,
            posted_at = Iso8601.format(now()),
            channel_label = CHANNEL_NEW,
            media_url = null,
            like_count = 0,
            comment_count = 0,
            liked_by_me = false,
            saved_by_me = false
        )
        posts = listOf(created) + posts
        CommunityMapper.toDomain(created)
    }

    private fun failIfNeeded() {
        if (scenario == CommunityScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }

    companion object {
        /** معرّفات ثابتة للاختبارات وللعرض. */
        const val ACTOR_PERSON_ID = CommunitySeed.ACTOR_PERSON_ID
        const val ACTOR_ORG_ID = CommunitySeed.ACTOR_ORG_ID
        const val ACTOR_ADMIN_ID = CommunitySeed.ACTOR_ADMIN_ID
        const val HIGHLIGHT_ID = CommunitySeed.HIGHLIGHT_ID

        private const val SUGGESTION_ID = "suggestion-is-members"
        private const val SHARE_BASE = "https://alumni.example/p/"
        private const val CHANNEL_NEW = "منشور مجتمعي · تغذية المجتمع"
        private const val TYPE_PERSON = "person"
        private const val TYPE_ORGANIZATION = "organization"

        private const val HOUR_1 = 60L * 60L * 1000L
        private const val HOURS_3 = 3L * HOUR_1
        private const val DAY_1 = 24L * HOUR_1
        private const val DAY_2 = 2L * DAY_1
        private const val DAY_4 = 4L * DAY_1
        private const val DAY_6 = 6L * DAY_1
    }
}
