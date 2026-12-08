package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.CommentMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CommunityMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadCommentDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadRepliesPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadReplyDto
import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.model.ThreadPage
import com.example.alumni_connect_ai_redesign.domain.model.ThreadRepliesPage
import com.example.alumni_connect_ai_redesign.domain.repository.COMMENT_MAX_LENGTH
import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: خيط زي الإطار ٢٦ (٥ تعليقات ورد واحد على منشور Nile Analytics).
 * - [EMPTY]: مفيش تعليقات خالص.
 * - [ERROR]: فشل شبكة.
 */
enum class CommentScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للخيط.
 *
 * بيحمل التعليقات في الذاكرة كـ DTOs وبيعدّي كل رد على [CommentMapper]، فأي
 * تغيير في شكل الشبكة بيقف عند الـ mapper. التعليقات والردود بترجع من نفس
 * المسار اللي الشبكة الحقيقية هتمشي فيه، وعدّاد المنشور بيتحسب من اللي موجود
 * فعلًا عشان الكارت والقائمة ما يتناقضوش.
 */
class FakeCommentRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 360L,
    private val scenario: CommentScenario = CommentScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val companyRole: CompanyRole = CompanyRole.RECRUITER
) : CommentRepository {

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

    private val posts: List<CommunityPostDto> = CommunitySeed.posts(now)

    /** تعليقات كل منشور — المفاتيح معرّفات منشورات البذور. */
    private val commentsByPost: MutableMap<String, List<ThreadCommentDto>> = mutableMapOf(
        CommunitySeed.POST_NILE_ANALYST to seedNileThread()
    )

    override suspend fun loadPost(postId: String): AppResult<CommunityPost> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val post = posts.firstOrNull { it.id == postId }
                ?: throw TransportFailure(TransportError.NotFound())
            CommunityMapper.toDomain(post.copy(comment_count = totalItems(postId)))
        }

    override suspend fun loadComments(
        postId: String,
        cursor: String?,
        pageSize: Int
    ): AppResult<ThreadPage> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        if (posts.none { it.id == postId }) throw TransportFailure(TransportError.NotFound())
        if (scenario == CommentScenario.EMPTY) {
            return@apiCall ThreadPage(
                comments = emptyList(),
                totalCount = 0,
                nextCursor = null,
                hasMore = false
            )
        }

        val all = commentsFor(postId)
        val start = cursor?.toIntOrNull() ?: 0
        val end = minOf(start + pageSize, all.size)
        val slice = if (start >= all.size) emptyList() else all.subList(start, end)
        val next = if (end < all.size) end.toString() else null

        ThreadPage(
            comments = slice.map { CommentMapper.toDomain(it) },
            totalCount = totalItems(postId),
            nextCursor = next,
            hasMore = next != null
        )
    }

    override suspend fun loadReplies(
        commentId: String,
        cursor: String?,
        pageSize: Int
    ): AppResult<ThreadRepliesPage> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val comment = findComment(commentId)
        val all = comment.replies
        val start = cursor?.toIntOrNull() ?: 0
        val end = minOf(start + pageSize, all.size)
        val slice = if (start >= all.size) emptyList() else all.subList(start, end)
        val next = if (end < all.size) end.toString() else null

        ThreadRepliesPage(
            replies = slice.map { CommentMapper.toDomain(it) },
            nextCursor = next,
            hasMore = next != null
        )
    }

    override suspend fun addComment(
        postId: String,
        body: String,
        actorId: String?
    ): AppResult<ThreadComment> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            if (posts.none { it.id == postId }) throw TransportFailure(TransportError.NotFound())
            validateBody(body)

            val created = ThreadCommentDto(
                id = "cmt-" + now(),
                author = actorOrMe(actorId),
                body = body.trim(),
                posted_at = Iso8601.format(now()),
                like_count = 0,
                liked_by_me = false,
                mine = true,
                replies = emptyList(),
                reply_count = 0,
                next_replies_cursor = null
            )
            commentsByPost[postId] = commentsFor(postId) + created
            CommentMapper.toDomain(created)
        }

    override suspend fun addReply(
        commentId: String,
        body: String,
        actorId: String?
    ): AppResult<ThreadComment> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val parent = findComment(commentId)
            validateBody(body)

            val reply = ThreadReplyDto(
                id = "rep-" + now(),
                author = actorOrMe(actorId),
                body = body.trim(),
                posted_at = Iso8601.format(now()),
                like_count = 0,
                liked_by_me = false,
                mine = true
            )
            val updated = parent.copy(
                replies = parent.replies + reply,
                reply_count = parent.reply_count + 1
            )
            replaceComment(updated)
            CommentMapper.toDomain(updated)
        }

    override suspend fun toggleCommentLike(
        commentId: String,
        actorId: String?
    ): AppResult<ThreadComment> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()
            actorOrMe(actorId)

            val current = findComment(commentId)
            val liked = !current.liked_by_me
            val updated = current.copy(
                liked_by_me = liked,
                like_count = (current.like_count + if (liked) 1 else -1).coerceAtLeast(0)
            )
            replaceComment(updated)
            CommentMapper.toDomain(updated)
        }

    override suspend fun reportComment(
        commentId: String,
        reason: String
    ): AppResult<ThreadComment> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val current = findComment(commentId)
        // الإبلاغ مش بيغيّر التعليق؛ بيرجع زي ما هو بعد ما اتسجّل عند الإشراف.
        if (reason.isBlank()) throw TransportFailure(TransportError.Validation())
        CommentMapper.toDomain(current)
    }

    override suspend fun deleteComment(commentId: String): AppResult<String> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val current = findComment(commentId)
            if (!current.mine) throw TransportFailure(TransportError.Forbidden("not_owner"))

            commentsByPost.keys.toList().forEach { postId ->
                val list = commentsByPost[postId].orEmpty()
                if (list.any { it.id == commentId }) {
                    commentsByPost[postId] = list.filterNot { it.id == commentId }
                }
            }
            commentId
        }

    /** كل تعليقات منشور — المنشورات اللي مالهاش بذرة بتتولّد بعدد عدّادها. */
    private fun commentsFor(postId: String): List<ThreadCommentDto> =
        commentsByPost.getOrPut(postId) { generatedComments(postId) }

    private fun totalItems(postId: String): Int {
        val comments = commentsFor(postId)
        return comments.size + comments.sumOf { it.reply_count }
    }

    private fun findComment(commentId: String): ThreadCommentDto =
        commentsByPost.values.flatten().firstOrNull { it.id == commentId }
            ?: throw TransportFailure(TransportError.NotFound())

    private fun replaceComment(updated: ThreadCommentDto) {
        commentsByPost.keys.toList().forEach { postId ->
            val list = commentsByPost[postId].orEmpty()
            if (list.any { it.id == updated.id }) {
                commentsByPost[postId] = list.map { if (it.id == updated.id) updated else it }
            }
        }
    }

    private fun validateBody(body: String) {
        if (body.isBlank()) throw TransportFailure(TransportError.Validation("empty_body"))
        if (body.trim().length > COMMENT_MAX_LENGTH) {
            throw TransportFailure(TransportError.Validation("body_too_long"))
        }
    }

    private fun failIfNeeded() {
        if (scenario == CommentScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }

    /** المستخدم الحالي في البيانات التجريبية (نفس حساب سارة في التغذية). */
    private fun me(): SocialActorDto = actors[0]

    /** الهوية المطلوبة لو موجودة، وإلا الهوية الافتراضية للحساب. */
    private fun actorOrMe(actorId: String?): SocialActorDto {
        if (actorId == null) return me()
        val actor = actors.firstOrNull { it.id == actorId }
            ?: throw TransportFailure(TransportError.NotFound())
        if (!ActingAsRules.canActAs(CommunityMapper.toDomain(actor))) {
            throw TransportFailure(TransportError.Forbidden("actor_not_allowed"))
        }
        return actor
    }

    /** خيط الإطار ٢٦ و٢٧ على منشور Nile Analytics. */
    private fun seedNileThread(): List<ThreadCommentDto> = listOf(
        ThreadCommentDto(
            id = "cmt-ahmed",
            author = person("actor-ahmed", "أحمد سامي", "أ", "خريج · نظم المعلومات ٢٠٢٤"),
            body = "مبروك! مهتم جدًا بالفرصة، أرسل السيرة على الرسائل؟",
            posted_at = Iso8601.format(now() - HOURS_2),
            like_count = 4,
            liked_by_me = false,
            mine = false,
            replies = listOf(
                ThreadReplyDto(
                    id = "rep-nile",
                    author = actors[1],
                    body = "أرسل، وفريق التوظيف يرد عليك خلال يوم عمل.",
                    posted_at = Iso8601.format(now() - HOUR_1),
                    like_count = 0,
                    liked_by_me = false,
                    mine = false
                )
            ),
            reply_count = 1,
            next_replies_cursor = null
        ),
        ThreadCommentDto(
            id = "cmt-menna",
            author = person("actor-menna", "منة الله حسن", "م", "خريج · تجارة ٢٠٢٣"),
            body = "التقديم متاح لخريجي دفعة ٢٠٢٤ كمان؟",
            posted_at = Iso8601.format(now() - MIN_45),
            like_count = 2,
            liked_by_me = false,
            mine = false,
            replies = emptyList(),
            reply_count = 0,
            next_replies_cursor = null
        ),
        ThreadCommentDto(
            id = "cmt-sara",
            author = actors[0],
            body = "بالتوفيق للجميع، أنا قدّمت أمس ووصلتني رسالة تأكيد.",
            posted_at = Iso8601.format(now() - MIN_12),
            like_count = 0,
            liked_by_me = false,
            mine = true,
            replies = emptyList(),
            reply_count = 0,
            next_replies_cursor = null
        ),
        ThreadCommentDto(
            id = "cmt-omar",
            author = person("actor-omar", "عمر فؤاد", "ع", "طالب · نظم المعلومات"),
            body = "هل فيه مرونة في مواعيد العمل مع الدراسة؟",
            posted_at = Iso8601.format(now() - MIN_20),
            like_count = 1,
            liked_by_me = false,
            mine = false,
            replies = emptyList(),
            reply_count = 0,
            next_replies_cursor = null
        ),
        ThreadCommentDto(
            id = "cmt-nour",
            author = person("actor-nour", "نور الدين فتحي", "ن", "خريج · علوم الحاسب ٢٠٢٢"),
            body = "أنصح أي حد لسه بيبدأ يقرأ عن SQL الأول، يفرق جدًا.",
            posted_at = Iso8601.format(now() - MIN_12),
            like_count = 3,
            liked_by_me = false,
            mine = false,
            replies = emptyList(),
            reply_count = 0,
            next_replies_cursor = null
        )
    )

    /**
     * تعليقات المنشورات اللي مالهاش بذرة — عددها بعدد عدّاد المنشور نفسه
     * (بحد أقصى [GENERATED_LIMIT]) عشان كارت المنشور والقائمة ما يتناقضوش.
     */
    private fun generatedComments(postId: String): List<ThreadCommentDto> {
        val post = posts.firstOrNull { it.id == postId } ?: return emptyList()
        val count = post.comment_count.coerceAtMost(GENERATED_LIMIT)
        return (0 until count).map { index ->
            val (name, initial, subtitle) = GENERATED_AUTHORS[index % GENERATED_AUTHORS.size]
            ThreadCommentDto(
                id = "cmt-$postId-$index",
                author = person("actor-$postId-$index", name, initial, subtitle),
                body = GENERATED_BODIES[index % GENERATED_BODIES.size],
                posted_at = Iso8601.format(now() - (index + 1) * HOUR_1),
                like_count = (count - index) * 2,
                liked_by_me = false,
                mine = false,
                replies = emptyList(),
                reply_count = 0,
                next_replies_cursor = null
            )
        }
    }

    private fun person(
        id: String,
        name: String,
        initial: String,
        subtitle: String
    ): SocialActorDto = SocialActorDto(
        id = id,
        display_name = name,
        subtitle = subtitle,
        initial = initial,
        actor_type = TYPE_PERSON,
        verified = false,
        can_publish = true
    )

    private companion object {
        const val TYPE_PERSON = "person"
        const val GENERATED_LIMIT = 30

        const val HOUR_1 = 60L * 60L * 1000L
        const val HOURS_2 = 2L * HOUR_1
        const val MIN_12 = 12L * 60L * 1000L
        const val MIN_20 = 20L * 60L * 1000L
        const val MIN_45 = 45L * 60L * 1000L

        /** أسماء ونصوص للتعليقات المولّدة — بيانات عرض بس. */
        val GENERATED_AUTHORS = listOf(
            Triple("خالد عبد الله", "خ", "خريج · نظم المعلومات ٢٠٢١"),
            Triple("مي إبراهيم", "م", "خريج · محاسبة ٢٠٢٤"),
            Triple("يوسف الشريف", "ي", "طالب · هندسة الحاسبات"),
            Triple("هبة الله أحمد", "ه", "خريج · تجارة ٢٠٢٢"),
            Triple("مصطفى كامل", "م", "خريج · نظم المعلومات ٢٠٢٠"),
            Triple("ندى سمير", "ن", "طالبة · نظم المعلومات")
        )

        val GENERATED_BODIES = listOf(
            "سؤال سريع: التقديم بيتم من صفحة الفرص ولا من هنا؟",
            "شكرًا على المشاركة، معلومات مفيدة جدًا.",
            "هل فيه متطلبات خبرة سابقة للوظيفة دي؟",
            "أنا مهتم، هبعت السيرة النهاردة إن شاء الله.",
            "التفاصيل واضحة، جزاكم الله خيرًا.",
            "هل المقابلات أونلاين ولا في المعهد؟"
        )
    }
}
