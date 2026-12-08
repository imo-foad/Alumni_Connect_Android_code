package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.compose.runtime.Composable
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.CommentDraftError
import com.example.alumni_connect_ai_redesign.domain.repository.COMMENT_MAX_LENGTH

/**
 * نصوص الخيط (٢٦) — كل النصوص من `strings.xml` عن طريق [appString]، ومفيش نص
 * عربي مكتوب جوه الشاشة.
 *
 * وقت التعليق مختصر زي التصميم ("٢س"، "٤٥د"، "١٢د")، مش صيغة "منذ…" الطويلة
 * اللي في التغذية.
 */

/** "٢س" / "٤٥د" / "٣ي" — بيتحسب في طبقة العرض من وقت ISO اللي جاي من الشبكة. */
@Composable
internal fun commentTimeLabel(
    postedAt: AppInstant,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val minutes = ((nowMillis - postedAt.epochMillis) / MINUTE_MILLIS).coerceAtLeast(0L)

    return when {
        minutes < 60L -> appString(R.string.th_time_minutes, minutes.toInt())
        minutes < DAY_MINUTES -> appString(R.string.th_time_hours, (minutes / 60L).toInt())
        else -> appString(R.string.th_time_days, (minutes / DAY_MINUTES).toInt())
    }
}

/** "إعجاب · ٤" — سطر الإجراءات تحت التعليق. */
@Composable
internal fun commentLikeLabel(count: Int): String = appString(R.string.th_like, count)

/** "عرض تعليقين آخرين" — بنفس عدّاد التصميم لكن بصيغة تشتغل مع أي عدد. */
@Composable
internal fun moreCommentsLabel(count: Int): String = appString(R.string.th_more_comments, count)

/** "عرض الردود" تحت تعليق عنده ردود مخفية. */
@Composable
internal fun moreRepliesLabel(count: Int): String = appString(R.string.th_more_replies, count)

/** "بترد على أحمد سامي" — لافتة فوق مربع الكتابة. */
@Composable
internal fun replyingToLabel(name: String): String = appString(R.string.th_replying_to, name)

/** رسالة خطأ مسودة التعليق. */
@Composable
internal fun commentDraftErrorText(error: CommentDraftError): String = appString(
    when (error) {
        CommentDraftError.EMPTY -> R.string.th_error_empty
        CommentDraftError.TOO_LONG -> R.string.th_error_long
    },
    COMMENT_MAX_LENGTH
)

private const val MINUTE_MILLIS = 60_000L
private const val DAY_MINUTES = 24L * 60L
