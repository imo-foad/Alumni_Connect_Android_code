package com.example.alumni_connect_ai_redesign.domain.model

/**
 * رد على تعليق — مستوى واحد تحت التعليق (الإطار ٢٦).
 *
 * التصميم بيرسم الرد المتفرّع بمسافة ٢٦dp وخط رأسي على الجنب، ومفيهوش سطر
 * إجراءات تحت الرد، فالنموذج ده مفيهوش عدّاد إعجاب قابل للضغط ولا ردود جواه.
 */
data class ThreadReply(
    val id: String,
    val author: SocialActor,
    val body: String,
    val postedAt: AppInstant,
    val likeCount: Int,
    val likedByMe: Boolean,
    /** الرد من المستخدم الحالي — بيتحكم في إظهار "حذف" تحته. */
    val isMine: Boolean
)

/**
 * تعليق تحت منشور (الإطار ٢٦) ومعه أول صفحة من ردوده.
 *
 * [replyCount] هو إجمالي الردود على السيرفر، و[replies] أول صفحة منها بس؛ لما
 * يبقى فيه أكتر بنعرض لينك "عرض الردود" اللي بينده `loadReplies`.
 */
data class ThreadComment(
    val id: String,
    val author: SocialActor,
    val body: String,
    val postedAt: AppInstant,
    val likeCount: Int,
    val likedByMe: Boolean,
    val isMine: Boolean,
    val replies: List<ThreadReply> = emptyList(),
    val replyCount: Int = 0,
    val nextRepliesCursor: String? = null
) {
    val hasMoreReplies: Boolean get() = replies.size < replyCount
}

/** صفحة ردود تعليق واحد. */
data class ThreadRepliesPage(
    val replies: List<ThreadReply>,
    val nextCursor: String?,
    val hasMore: Boolean
)

/** صفحة تعليقات — الترقيم بالكورسور زي باقي القوائم. */
data class ThreadPage(
    val comments: List<ThreadComment>,
    /** إجمالي التعليقات على المنشور عند السيرفر (بيتحسب معاه الردود). */
    val totalCount: Int,
    val nextCursor: String?,
    val hasMore: Boolean
)

/** أخطاء مسودة التعليق — بتتحوّل لنص عرض في طبقة العرض بس. */
enum class CommentDraftError { EMPTY, TOO_LONG }
