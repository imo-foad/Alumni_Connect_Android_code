package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.CommunityMapper
import com.example.alumni_connect_ai_redesign.data.mapper.SocialFeedRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.CommunityFeedPage
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.MediaByteSource
import java.util.UUID

/**
 * المجتمع (٢٣ و٢٤ و٢٥) من RPCs الباك إند.
 *
 * - التغذية: `get_social_feed_v3` بترقيم keyset (created_at + id مع بعض).
 * - الهويات: `get_my_social_actors` — السيرفر هو اللي بيحدّد الصلاحية.
 * - الإعجاب: `like_social_post_v2` / `unlike_social_post_v2`. 409 ALREADY_LIKED
 *   معناه إن الإعجاب موجود أصلاً، و404 NOT_LIKED معناه إن مفيش إعجاب
 *   يتلغي — الاتنين الحالة المطلوبة فيهم متحققة. أي 409 تاني بيسيب
 *   الحالة المحلية زي ما هي بدل ما نقلبها بالتخمين.
 * - النشر: `create_social_post_v2`؛ رفع الصور لسه مش موصول، فأي منشور بمرفقات
 *   بيرجع خطأ واضح بدل ما يتبعت من غير الصور.
 * - الإبلاغ: `create_social_content_report`.
 * - المشاركة: مفيش رابط عام للمنشور في العقد، فالنسخة المؤقتة بترجّع نص المنشور
 *   عشان المستخدم ينسخه (قرار مؤقت لحد ما الباك إند يطلّع رابط).
 *
 * كل منشور بيعدّي على [cache] عشان خيط المنشور يلاقيه من غير نداء إضافي.
 */
class RealCommunityRepository(
    private val gateway: BackendGateway,
    private val cache: SocialPostCache,
    private val mediaSource: MediaByteSource? = null
) : CommunityRepository {

    @Volatile
    private var actors: List<SocialActor> = emptyList()

    /** الهوية من آخر `loadActors` — الشاشات بتستخدمها بعد التحميل. */
    fun actorById(id: String?): SocialActor? = actors.firstOrNull { it.id == id }

    /** الهويات اللي اتحمّلت آخر مرة — خيط المنشور بيسمّي بيها تعليقات المستخدم. */
    fun loadedActors(): List<SocialActor> = actors

    override suspend fun loadFeed(cursor: String?, pageSize: Int): AppResult<CommunityFeedPage> {
        val limit = pageSize.coerceIn(1, MAX_LIMIT)
        val body = linkedMapOf<String, Any?>("p_limit" to limit)
        if (cursor != null) {
            val keys = SocialFeedRowMapper.splitCursor(cursor)
                ?: return AppResult.Failure(AppError.MalformedResponse)
            body["p_before_created_at"] = keys.first
            body["p_before_id"] = keys.second
        }
        val rows = when (val result = fetchRows(FEED_RPC, body)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val posts = rows.mapNotNull { 
            SocialFeedRowMapper.post(it) { path ->
                when (val result = gateway.signedUrl("social-media", path, 3600)) {
                    is AppResult.Success -> result.value
                    is AppResult.Failure -> null
                }
            }
        }.map { CommunityMapper.toDomain(it) }
        cache.put(posts)
        val nextCursor = if (rows.size >= limit) {
            rows.lastOrNull()?.let { SocialFeedRowMapper.cursorOf(it) }
        } else {
            null
        }
        return AppResult.Success(
            CommunityFeedPage(
                posts = posts,
                highlight = null,
                suggestion = null,
                nextCursor = nextCursor,
                hasMore = nextCursor != null,
                opportunity = null
            )
        )
    }

    override suspend fun loadActors(): AppResult<List<SocialActor>> {
        val rows = when (val result = fetchRows(ACTORS_RPC, emptyMap())) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val loaded = rows.mapNotNull { SocialFeedRowMapper.actor(it) }
            .map { CommunityMapper.toDomain(it) }
        actors = loaded
        return AppResult.Success(loaded)
    }

    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> {
        val current = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        // السيرفر بيطلب معرّف الهوية صريح: `p_actor_id` مالوش default في ٠٠٤٥،
        // و`require_social_actor` بيرفض null بـ SOCIAL_ACTOR_NOT_FOUND. الشاشة
        // بتبعت null للحساب الشخصي، فبنحوّلها لهوية الشخص المحمّلة.
        val resolvedActor = actorId ?: actors.firstOrNull { !it.isOrganization }?.id
            ?: return AppResult.Failure(AppError.NotFound(ACTOR_NOT_FOUND_CODE))
        val wanted = !current.likedByMe
        val body = linkedMapOf<String, Any?>(
            "p_post_id" to postId,
            "p_actor_id" to resolvedActor
        )
        val rpc = if (wanted) LIKE_RPC else UNLIKE_RPC
        val result = gateway.rpcJson(rpc, body)
        if (result is AppResult.Failure) {
            val error = result.error
            val settled = when {
                // إعجاب مكرر: السيرفر بيقول الإعجاب موجود، فالحالة المطلوبة متحققة.
                wanted && error.hasCode(ALREADY_LIKED_CODE) -> current.copy(likedByMe = true)
                // إلغاء إعجاب مش موجود أصلاً: الحالة المطلوبة متحققة.
                !wanted && error.hasCode(NOT_LIKED_CODE) -> current.copy(likedByMe = false)
                // 409 مش بيأكد الاتجاه (إلغاء إعجاب والسيرفر لسه شايفه): منقلبش
                // الحالة بالتخمين — المستخدم بيشوف المنشور زي ما هو.
                error is AppError.Conflict -> current
                else -> return AppResult.Failure(error)
            }
            cache.update(settled)
            return AppResult.Success(settled)
        }
        val updated = current.copy(
            likedByMe = wanted,
            likeCount = if (wanted) {
                current.likeCount + 1
            } else {
                (current.likeCount - 1).coerceAtLeast(0)
            }
        )
        cache.update(updated)
        return AppResult.Success(updated)
    }

    /** هل الخطأ ده كوده المتفق عليه في العقد؟ */
    private fun AppError.hasCode(code: String): Boolean = when (this) {
        is AppError.Conflict -> this.code == code
        is AppError.NotFound -> this.code == code
        else -> false
    }

    /**
     * بطاقة الإنجاز مش موجودة على السيرفر (التغذية الحقيقية مبترجّعهاش)، فمفيش
     * أمر تهنئة يتنفّذ. الشاشة مش بتعرضها أصلاً لأن highlight بييجي null.
     */
    override suspend fun toggleSave(postId: String): AppResult<CommunityPost> {
        val current = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        val wanted = !current.savedByMe
        val rpc = if (wanted) BOOKMARK_RPC else UNBOOKMARK_RPC
        val result = gateway.rpcJson(rpc, linkedMapOf<String, Any?>("p_post_id" to postId))
        if (result is AppResult.Failure) return AppResult.Failure(result.error)
        val updated = current.copy(savedByMe = wanted)
        cache.update(updated)
        return AppResult.Success(updated)
    }

    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =
        AppResult.Failure(AppError.NotFound(HIGHLIGHT_NOT_FOUND_CODE))

    /**
     * نسخة مؤقتة: العقد مفيهوش رابط عام للمنشور، فبنرجّع نص المنشور عشان
     * المستخدم ينسخه. مفيش نداء للسيرفر هنا، يعني مفيش إعادة نشر مخفية.
     */
    override suspend fun sharePost(postId: String): AppResult<String> {
        val post = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        val text = post.body.takeIf { it.isNotBlank() } ?: post.author.displayName
        return AppResult.Success(text)
    }

    override suspend fun reportPost(postId: String, reason: String): AppResult<CommunityPost> {
        val post = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        val body = linkedMapOf<String, Any?>(
            "p_target_type" to "POST",
            "p_target_id" to postId,
            "p_category" to categoryOf(reason)
        )
        return when (val result = gateway.rpcJson(REPORT_RPC, body)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(post)
        }
    }

    override suspend fun createPost(
        actorId: String,
        body: String,
        attachmentCount: Int
    ): AppResult<CommunityPost> {
        if (attachmentCount > 0) {
            // رفع الصور محتاج multipart على functions/v1/social-media-upload، لسه مش موصول.
            return AppResult.Failure(AppError.Validation(MEDIA_NOT_WIRED_CODE))
        }
        val actor = actorById(actorId)
            ?: return AppResult.Failure(AppError.NotFound(ACTOR_NOT_FOUND_CODE))
        val payload = linkedMapOf<String, Any?>(
            "p_actor_id" to actorId,
            "p_content" to body
        )
        val row = when (val result = gateway.rpcRow(CREATE_POST_RPC, payload)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return createdFrom(row = row, actor = actor, fallbackBody = body)
    }

    /**
     * تحويل صف `create_social_post_v2` لمنشور مجتمع — نفس تحويل createPost بالحرف،
     * عشان createPost و publishPost يرجّعوا نفس الشكل ونفس الحالة في الكاش.
     *
     * الصف راجع من العقد `SocialPostV2` (docs/openapi.yaml في الباك إند):
     * id, actor_id, actor_type, content, created_at, media, shared_post.
     * مفيش `post_id` في الرد (بقينا بنقرا `id`)، ومفيش اسم أو بيانات هوية —
     * عشان كده الهوية اللي نشرت بتتبعت من بره في [actor].
     * و`content` ممكن يكون null لمنشور صور بس، وساعتها [fallbackBody] هو النص.
     */
    private fun createdFrom(
        row: Map<String, Any?>,
        actor: SocialActor,
        fallbackBody: String
    ): AppResult<CommunityPost> {
        val id = AppRows.text(row, "post_id") ?: AppRows.text(row, "id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val createdAt = AppRows.text(row, "created_at")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val created = CommunityMapper.toDomain(
            CommunityPostDto(
                id = id,
                author = SocialActorDto(
                    id = actor.id,
                    display_name = actor.displayName,
                    subtitle = actor.subtitle,
                    initial = actor.initial,
                    actor_type = if (actor.isOrganization) "organization" else "person",
                    verified = actor.isVerified,
                    can_publish = actor.canPublish,
                    company_role = actor.companyRole?.name
                ),
                body = AppRows.text(row, "content") ?: fallbackBody,
                posted_at = createdAt,
                channel_label = if (actor.isOrganization) "منشور جهة" else "منشور مجتمعي",
                media_url = null,
                like_count = 0,
                comment_count = 0,
                liked_by_me = false,
                saved_by_me = false
            )
        )
        cache.update(created)
        return AppResult.Success(created)
    }

    private suspend fun fetchRows(
        name: String,
        body: Map<String, Any?>
    ): AppResult<List<Map<String, Any?>>> {
        val json = when (val result = gateway.rpcJson(name, body)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val rows = AppRows.rows(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(rows)
    }

    /** السبب اللي الشاشة بتبعته بيتحوّل لتصنيف من تصنيفات العقد. */
    private fun categoryOf(reason: String): String {
        val code = reason.trim().uppercase()
        return if (code in REPORT_CATEGORIES) code else "OTHER"
    }

    override suspend fun createPostWithMedia(
        actorId: String,
        body: String,
        mediaUris: List<String>
    ): AppResult<CommunityPost> {
        if (mediaUris.isEmpty()) return createPost(actorId, body, 0)

        val source = mediaSource
            ?: return AppResult.Failure(AppError.Validation(MEDIA_NOT_WIRED_CODE))

        val mediaIds = mutableListOf<String>()
        for (uri in mediaUris.take(MAX_POST_MEDIA)) {
            val bytes = source.read(uri, MAX_MEDIA_BYTES)
                ?: return AppResult.Failure(AppError.Validation(MEDIA_UNREADABLE_CODE))
            val mime = mimeTypeOf(uri)
            val uploaded = when (val result = uploadMedia(actorId, bytes, mime)) {
                is AppResult.Failure -> return result
                is AppResult.Success -> result.value
            }
            mediaIds += uploaded
        }

        return publishPost(actorId = actorId, body = body, mediaIds = mediaIds)
    }

    /** multipart يدوي: الحقول اللي الـEdge Function بيقراها هي file وactor_id وalt_text. */
    private suspend fun uploadMedia(
        actorId: String,
        bytes: ByteArray,
        mimeType: String
    ): AppResult<String> {
        val boundary = "----alumniconnect" + UUID.randomUUID().toString().replace("-", "")
        val head = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Disposition: form-data; name=\"actor_id\"\r\n\r\n")
            append(actorId).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Disposition: form-data; name=\"file\"; filename=\"upload\"\r\n")
            append("Content-Type: ").append(mimeType).append("\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        val tail = ("\r\n--" + boundary + "--\r\n").toByteArray(Charsets.UTF_8)
        val payload = head + bytes + tail

        val raw = when (
            val result = gateway.postMultipart(
                path = MEDIA_UPLOAD_PATH,
                bytes = payload,
                contentType = "multipart/form-data; boundary=" + boundary
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }

        val row = MiniJson.asObject(raw) ?: return AppResult.Failure(AppError.MalformedResponse)
        val mediaId = (row["media_id"] as? String)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(mediaId)
    }

    /** النشر نفسه: نفس create_social_post_v2 بس بمعرّفات الميديا. */
    private suspend fun publishPost(
        actorId: String,
        body: String,
        mediaIds: List<String>
    ): AppResult<CommunityPost> {
        val actor = actorById(actorId)
            ?: return AppResult.Failure(AppError.NotFound(ACTOR_NOT_FOUND_CODE))
        val payload = linkedMapOf<String, Any?>(
            "p_actor_id" to actorId,
            "p_content" to body,
            "p_media_ids" to mediaIds
        )
        val row = when (val result = gateway.rpcRow(CREATE_POST_RPC, payload)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return createdFrom(row = row, actor = actor, fallbackBody = body)
    }

    private fun mimeTypeOf(uri: String): String = when {
        uri.endsWith(".png", true) -> "image/png"
        uri.endsWith(".webp", true) -> "image/webp"
        // منتقي النظام بيرجّع URIs مش دايماً بامتداد — في الحالة دي بنجرّب JPEG،
        // والـEdge Function بتتحقق من البايتات نفسها وترفض لو مش صورة مسموحة.
        else -> "image/jpeg"
    }

    private companion object {
        const val FEED_RPC = "get_social_feed_v3"
        const val ACTORS_RPC = "get_my_social_actors"
        const val LIKE_RPC = "like_social_post_v2"
        const val UNLIKE_RPC = "unlike_social_post_v2"
        const val BOOKMARK_RPC = "bookmark_social_post_v2"
        const val UNBOOKMARK_RPC = "unbookmark_social_post_v2"
        const val ALREADY_LIKED_CODE = "ALREADY_LIKED"
        const val NOT_LIKED_CODE = "NOT_LIKED"
        const val REPORT_RPC = "create_social_content_report"
        const val CREATE_POST_RPC = "create_social_post_v2"
        const val MAX_LIMIT = 50
        const val POST_NOT_FOUND_CODE = "SOCIAL_POST_NOT_FOUND"
        const val ACTOR_NOT_FOUND_CODE = "SOCIAL_ACTOR_NOT_FOUND"
        const val HIGHLIGHT_NOT_FOUND_CODE = "SOCIAL_HIGHLIGHT_NOT_FOUND"
        const val MEDIA_NOT_WIRED_CODE = "SOCIAL_MEDIA_UPLOAD_NOT_WIRED"

        val REPORT_CATEGORIES = setOf(
            "SPAM",
            "HARASSMENT",
            "HATE_OR_VIOLENCE",
            "THREATS",
            "SCAM",
            "PRIVACY",
            "INAPPROPRIATE",
            "OTHER"
        )
        const val MEDIA_UPLOAD_PATH = "functions/v1/social-media-upload"
        const val MEDIA_UNREADABLE_CODE = "SOCIAL_MEDIA_UNREADABLE"
        const val MAX_POST_MEDIA = 10
        const val MAX_MEDIA_BYTES = 5 * 1024 * 1024
    }
}
