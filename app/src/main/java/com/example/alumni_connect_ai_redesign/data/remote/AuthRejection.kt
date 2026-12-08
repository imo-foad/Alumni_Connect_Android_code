package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.error.AppError

/**
 * GoTrue بيرد بـ 400 + كود لما بيرفض البيانات. الكودات دي معناها "الجلسة أو
 * البيانات مرفوضة" فبنحوّلها لـ [AppError.Unauthorized] (اللي شاشة الدخول
 * بتعرضه كـ "بيانات غلط" والجلسة بتتمسح بسببه).
 */
private val REJECTION_CODES = setOf(
    "invalid_credentials",
    "invalid_grant",
    "refresh_token_not_found",
    "refresh_token_already_used"
)

fun AppError.asAuthRejection(): AppError {
    if (this is AppError.Validation) {
        val rejected = code
        if (rejected != null && rejected in REJECTION_CODES) return AppError.Unauthorized
    }
    return this
}
