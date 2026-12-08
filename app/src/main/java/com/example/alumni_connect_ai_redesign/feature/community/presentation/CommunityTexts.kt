package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.compose.runtime.Composable
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.PostAction
import com.example.alumni_connect_ai_redesign.domain.model.PostDraftError

/**
 * نصوص شاشتَي المجتمع (٢٣ و٢٥) — كل النصوص من `strings.xml` عن طريق [appString]،
 * ومفيش نص عربي مكتوب جوه الشاشة.
 */

/** "منذ ٣ ساعات" — بيتحسب في طبقة العرض، والتواريخ نفسها بتوصل ISO من الشبكة. */
@Composable
internal fun postTimeLabel(
    postedAt: AppInstant,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val minutes = ((nowMillis - postedAt.epochMillis) / MINUTE_MILLIS).coerceAtLeast(0L)

    return when {
        minutes < 1L -> appString(R.string.cm_time_now)
        minutes < 60L -> appString(R.string.cm_time_minutes, minutes.toInt())
        minutes < 120L -> appString(R.string.cm_time_hour)
        minutes < DAY_MINUTES -> appString(R.string.cm_time_hours, (minutes / 60L).toInt())
        minutes < 2L * DAY_MINUTES -> appString(R.string.cm_time_day)
        minutes < MONTH_MINUTES -> appString(R.string.cm_time_days, (minutes / DAY_MINUTES).toInt())
        else -> appString(R.string.cm_time_months, (minutes / MONTH_MINUTES).toInt())
    }
}

/** نص سطر المنشور تحت الاسم: "منشور مجتمعي · بيانات تجريبية · منذ ٣ ساعات". */
@Composable
internal fun postSubtitleLabel(channelLabel: String, postedAt: AppInstant): String =
    channelLabel + " · " + postTimeLabel(postedAt)

/** نص عداد الإعجاب: "أعجبني · ٨٧". */
@Composable
internal fun likeLabel(count: Int): String = appString(R.string.cm_like, count)

/** نص عداد التعليقات: "١٤ تعليقًا". */
@Composable
internal fun commentLabel(count: Int): String = appString(R.string.cm_comments, count)

/** زر التهنئة في بطاقة الإنجاز: "قل مبروك · ٣٦". */
@Composable
internal fun congratsLabel(count: Int): String = appString(R.string.cm_congrats, count)

/** عنوان عنصر في قائمة خيارات المنشور (الإطار ٢٤). */
@Composable
internal fun postActionTitle(action: PostAction): String = appString(
    when (action) {
        PostAction.SAVE -> R.string.cm_action_save
        PostAction.SHARE -> R.string.cm_action_share
        PostAction.REPORT -> R.string.cm_action_report
    }
)

/** السطر التوضيحي تحت عنوان الخيار. */
@Composable
internal fun postActionSubtitle(action: PostAction): String = appString(
    when (action) {
        PostAction.SAVE -> R.string.cm_action_save_sub
        PostAction.SHARE -> R.string.cm_action_share_sub
        PostAction.REPORT -> R.string.cm_action_report_sub
    }
)

/** رسالة خطأ المسودة. */
@Composable
internal fun draftErrorText(error: PostDraftError): String = appString(
    when (error) {
        PostDraftError.NO_ACTOR -> R.string.cp_error_no_actor
        PostDraftError.EMPTY_BODY -> R.string.cp_error_empty
        PostDraftError.BODY_TOO_LONG -> R.string.cp_error_long
        PostDraftError.TOO_MANY_ATTACHMENTS -> R.string.cp_error_attachments
    }
)

private const val MINUTE_MILLIS = 60_000L
private const val DAY_MINUTES = 24L * 60L
private const val MONTH_MINUTES = 30L * DAY_MINUTES
