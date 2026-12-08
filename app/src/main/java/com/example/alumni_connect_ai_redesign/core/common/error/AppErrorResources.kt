package com.example.alumni_connect_ai_redesign.core.common.error

import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R

/**
 * ربط كل خطأ برسالة عرض مترجمة.
 *
 * الفصل هنا مقصود: [AppError] بيانات تقنية فقط (وبتتختبر بدون Android)،
 * والرسالة للمستخدم بتتحوّل في طبقة العرض عن طريق الدالة دي.
 * أي رسالة جديدة لازم تتضاف في `values/strings.xml` و`values-ar/strings.xml` معاً.
 */
@StringRes
fun AppError.messageRes(): Int = when (this) {
    is AppError.NoInternet -> R.string.error_no_internet
    is AppError.DnsFailure -> R.string.error_dns
    is AppError.ConnectionTimeout -> R.string.error_timeout
    is AppError.ServerUnavailable -> R.string.error_server_unavailable
    is AppError.Validation ->
        if (code == AppError.Validation.CODE_FEATURE_UNAVAILABLE) {
            R.string.error_feature_unavailable
        } else {
            R.string.error_validation
        }
    is AppError.Unauthorized -> R.string.error_unauthorized
    is AppError.Forbidden ->
        if (code == AppError.Forbidden.CODE_VERIFIED_GRADUATE_REQUIRED) {
            R.string.error_verified_graduate_required
        } else {
            R.string.error_forbidden
        }
    is AppError.NotFound -> R.string.error_not_found
    is AppError.Conflict -> R.string.error_conflict
    is AppError.RateLimited -> R.string.error_rate_limited
    is AppError.ServerError -> R.string.error_server
    is AppError.MalformedResponse -> R.string.error_malformed_response
    is AppError.SecureStorage -> R.string.error_secure_storage
    is AppError.Unknown -> R.string.error_unknown
}
