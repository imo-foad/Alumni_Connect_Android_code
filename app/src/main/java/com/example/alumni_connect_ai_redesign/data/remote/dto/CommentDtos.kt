package com.example.alumni_connect_ai_redesign.data.remote.dto

/** رد في الشبكة — نفس شكل الكاتب، والتاريخ ISO-8601. */
data class ThreadReplyDto(
    val id: String,
    val author: SocialActorDto,
    val body: String,
    val posted_at: String,
    val like_count: Int,
    val liked_by_me: Boolean,
    val mine: Boolean
)

/** تعليق في الشبكة، ومعه أول صفحة من ردوده. */
data class ThreadCommentDto(
    val id: String,
    val author: SocialActorDto,
    val body: String,
    val posted_at: String,
    val like_count: Int,
    val liked_by_me: Boolean,
    val mine: Boolean,
    val replies: List<ThreadReplyDto>,
    val reply_count: Int,
    val next_replies_cursor: String?
)

/** صفحة تعليقات في الشبكة. */
data class ThreadPageDto(
    val comments: List<ThreadCommentDto>,
    val total_count: Int,
    val next_cursor: String?,
    val has_more: Boolean
)

/** صفحة ردود في الشبكة. */
data class ThreadRepliesPageDto(
    val replies: List<ThreadReplyDto>,
    val next_cursor: String?,
    val has_more: Boolean
)
