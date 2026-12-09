package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.CommunityFeedPage
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor

/** عدد المنشورات في الصفحة الواحدة من التغذية. */
const val COMMUNITY_PAGE_SIZE = 5

/**
 * عقد المجتمع (الإطارات ٢٣ و٢٤ و٢٥).
 *
 * التغذية مرقّمة بالكورسور، والكتابات (إعجاب، تهنئة، مشاركة، إبلاغ، نشر)
 * أوامر بترجّع الكيان بعد التعديل عشان الشاشة تتحدّث من الرد نفسه.
 */
interface CommunityRepository {

    suspend fun loadFeed(
        cursor: String? = null,
        pageSize: Int = COMMUNITY_PAGE_SIZE
    ): AppResult<CommunityFeedPage>

    /** الهويات اللي ليها صلاحية النشر — شاشة ٢٥. */
    suspend fun loadActors(): AppResult<List<SocialActor>>

    /** [actorId] = الهوية اللي بتعمل الإعجاب (null = الحساب الشخصي). */
    suspend fun toggleLike(postId: String, actorId: String? = null): AppResult<CommunityPost>

    /** حفظ المنشور أو إلغاء حفظه — بيرجّع المنشور بعد التغيير. */
    suspend fun toggleSave(postId: String): AppResult<CommunityPost>

    suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight>

    /** بيرجّع رابط المشاركة. */
    suspend fun sharePost(postId: String): AppResult<String>

    /** إبلاغ — بيرجّع المنشور بعد ما اتسجّل الإبلاغ. */
    suspend fun reportPost(postId: String, reason: String): AppResult<CommunityPost>

    /** نشر منشور جديد باسم هوية — بيرجّع المنشور كما رجع من السيرفر. */
    suspend fun createPost(
        actorId: String,
        body: String,
        attachmentCount: Int
    ): AppResult<CommunityPost>

    /**
     * نشر منشور بمرفقات. الافتراضي بيرفض بوضوح بدل ما يبعت منشور من غير صور،
     * والمستودع الحقيقي هو اللي بيرفع ويبعت. الـFake بياخد الافتراضي.
     */
    suspend fun createPostWithMedia(
        actorId: String,
        body: String,
        mediaUris: List<String>
    ): AppResult<CommunityPost> =
        if (mediaUris.isEmpty()) {
            createPost(actorId, body, 0)
        } else {
            AppResult.Failure(AppError.Validation("SOCIAL_MEDIA_UPLOAD_NOT_WIRED"))
        }
}
