package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.model.ThreadPage
import com.example.alumni_connect_ai_redesign.domain.model.ThreadRepliesPage

/** عدد التعليقات في الصفحة الواحدة من الخيط. */
const val THREAD_PAGE_SIZE = 3

/** عدد الردود في الصفحة الواحدة تحت التعليق. */
const val REPLY_PAGE_SIZE = 2

/** أقصى طول للتعليق — التصميم مبيحددش حد، والقيمة دي بتتحقق في المستودع كمان. */
const val COMMENT_MAX_LENGTH = 1000

/**
 * عقد خيط المنشور (الإطارات ٢٦ و٢٧): التعليقات والردود.
 *
 * القوائم مرقّمة بالكورسور، والكتابات (تعليق، رد، إعجاب، إبلاغ، حذف) أوامر
 * بترجّع الكيان بعد التعديل عشان الشاشة تتحدّث من الرد نفسه مش بتعديل محلي.
 *
 * [loadPost] بيرجّع المنشور نفسه عشان الخيط يفتح على نفس كارت المنشور اللي في
 * التغذية (٢٣)، وعدّاد تعليقاته هو [ThreadPage.totalCount].
 */
interface CommentRepository {

    /**
     * إعجاب التعليقات مش موجود في عقد الباك إند (التعليقات بترجع من غير عدّاد
     * إعجاب)، فالوضع الحقيقي بيرجّع false والشاشة بتخفي اللي مش مدعوم.
     */
    val supportsCommentLikes: Boolean get() = true

    suspend fun loadPost(postId: String): AppResult<CommunityPost>

    suspend fun loadComments(
        postId: String,
        cursor: String? = null,
        pageSize: Int = THREAD_PAGE_SIZE
    ): AppResult<ThreadPage>

    /** الصفحة اللي بعدها من ردود تعليق واحد. */
    suspend fun loadReplies(
        commentId: String,
        cursor: String? = null,
        pageSize: Int = REPLY_PAGE_SIZE
    ): AppResult<ThreadRepliesPage>

    /** تعليق جديد على المنشور — بيرجّع التعليق كما رجع من السيرفر. */
    /**
     * إضافة تعليق. [actorId] اختياري: بيحدّد الهوية اللي التعليق بيطلع باسمها
     * (خريج/طالب/هيئة تدريس)، و`null` معناها الهوية الافتراضية للحساب.
     */
    suspend fun addComment(
        postId: String,
        body: String,
        actorId: String? = null
    ): AppResult<ThreadComment>

    /**
     * رد على تعليق — بيرجّع التعليق الأب بعد ما الرد اتضاف، عشان الشاشة تعرض
     * الرد تحت التعليق الصح من غير ما تعيد تحميل الصفحة.
     */
    suspend fun addReply(
        commentId: String,
        body: String,
        actorId: String? = null
    ): AppResult<ThreadComment>

    suspend fun toggleCommentLike(commentId: String, actorId: String? = null): AppResult<ThreadComment>

    /** إبلاغ — بيرجّع التعليق زي ما هو بعد ما اتسجّل عند الإشراف. */
    suspend fun reportComment(commentId: String, reason: String): AppResult<ThreadComment>

    /** حذف تعليق المستخدم نفسه — بيرجّع معرّف التعليق اللي اتشال. */
    suspend fun deleteComment(commentId: String): AppResult<String>
}
