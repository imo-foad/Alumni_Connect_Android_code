package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationBadge
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter

/** نصوص شاشة التوصيات — الدومين مفيهوش نصوص. */

/** اسم تبويب الفلتر. */
@StringRes
fun RecommendationFilter.labelRes(): Int = when (this) {
    RecommendationFilter.ALL -> R.string.recommendations_tab_all
    RecommendationFilter.JOBS -> R.string.recommendations_tab_jobs
    RecommendationFilter.TRAINING -> R.string.recommendations_tab_training
    RecommendationFilter.PROGRAMS -> R.string.recommendations_tab_programs
}

/** نص الشارة على الكارت. */
@StringRes
fun RecommendationBadge.labelRes(): Int = when (this) {
    RecommendationBadge.WAITLIST_ONLY -> R.string.recommendations_badge_waitlist
    RecommendationBadge.STARTING_SOON -> R.string.recommendations_badge_soon
}

/** نغمة الشارة: نحاسي لقائمة الانتظار، أزرق لـ"يبدأ قريبًا" زي المستند. */
fun RecommendationBadge.tone(): AppPillTone = when (this) {
    RecommendationBadge.WAITLIST_ONLY -> AppPillTone.WARN
    RecommendationBadge.STARTING_SOON -> AppPillTone.INFO
}
