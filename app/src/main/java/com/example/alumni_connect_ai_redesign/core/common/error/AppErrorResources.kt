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
private fun codeKey(code: String?): String = code?.trim()?.uppercase().orEmpty()

@StringRes
fun AppError.messageRes(): Int = when (this) {
    is AppError.NoInternet -> R.string.error_no_internet
    is AppError.DnsFailure -> R.string.error_dns
    is AppError.ConnectionTimeout -> R.string.error_timeout
    is AppError.ServerUnavailable -> R.string.error_server_unavailable
    is AppError.Validation -> when (codeKey(this.code)) {
        AppError.Validation.CODE_FEATURE_UNAVAILABLE -> R.string.error_feature_unavailable
        "INVALID_INPUT", "UUID", "REASON", "JOB" -> R.string.admin_invalid_input
        "ADMIN_TARGET_NOT_VERIFIED" -> R.string.admin_target_not_verified
        "SYNTHETIC_IDENTITY_NOT_FOUND" -> R.string.register_error_referral_unknown
        "OPPORTUNITY_NOT_DRAFT", "OPPORTUNITY_NOT_EDITABLE", "OPPORTUNITY_NOT_OPEN",
        "COMPANY_NOT_VERIFIED" -> R.string.admin_state_changed
        // أكواد دالة register — كل كود ليه رسالته بدل اللافتة العامة.
        "INVALID_PHONE" -> R.string.register_error_phone_invalid
        "INVALID_EMAIL" -> R.string.register_error_email_invalid
        "INVALID_SYNTHETIC_ID" -> R.string.register_error_referral_invalid
        "WEAK_PASSWORD" -> R.string.register_error_password_short
        "INVALID_FULL_NAME" -> R.string.register_error_name_short
        "SYNTHETIC_IDENTITY_NOT_FOUND" -> R.string.register_error_referral_not_found
        "INVALID_REQUEST", "INVALID_RESEND_CONFIRMATION" -> R.string.register_error_invalid_input
        "EMAIL_NOT_CONFIRMED" -> R.string.error_email_not_confirmed
        else -> R.string.error_validation
    }
    is AppError.Unauthorized -> R.string.error_unauthorized
    is AppError.Forbidden -> when {
        this.code == AppError.Forbidden.CODE_VERIFIED_GRADUATE_REQUIRED ->
            R.string.error_verified_graduate_required
        this.code.equals("ADMIN_REQUIRED", ignoreCase = true) -> R.string.admin_not_authorized_body
        else -> R.string.error_forbidden
    }
    is AppError.NotFound -> when (codeKey(this.code)) {
        "ACCOUNT_DELETION_REQUEST_NOT_FOUND", "SOCIAL_REPORT_NOT_FOUND",
        "SOCIAL_CONTENT_NOT_FOUND", "IDENTITY_NOT_FOUND", "COMPANY_NOT_FOUND",
        "COMPANY_OWNER_NOT_FOUND", "MEMBERSHIP_NOT_FOUND", "USER_NOT_FOUND",
        "ADMIN_MEMBERSHIP_NOT_FOUND",
        "OPPORTUNITY_NOT_FOUND", "SOCIAL_MODERATION_EVENT_NOT_FOUND" -> R.string.admin_item_not_found
        else -> R.string.error_not_found
    }
    is AppError.Conflict -> when (codeKey(this.code)) {
        "LAST_ACTIVE_ADMIN" -> R.string.admin_last_active
        "ADMIN_ACCOUNT_REQUIRES_MANUAL_TRANSFER" -> R.string.admin_manual_transfer
        "ACCOUNT_DELETION_REQUEST_NOT_REVIEWABLE" -> R.string.admin_deletion_not_reviewable
        "SOCIAL_CONTENT_ALREADY_VISIBLE" -> R.string.admin_content_already_visible
        "OPPORTUNITY_NOT_EDITABLE", "OPPORTUNITY_NOT_OPEN",
        "SOCIAL_REPORT_ALREADY_REVIEWED" -> R.string.admin_state_changed
        "EMAIL_ALREADY_REGISTERED" -> R.string.register_error_email_taken
        "PHONE_ALREADY_REGISTERED" -> R.string.register_error_phone_taken
        "IDENTITY_ALREADY_LINKED" -> R.string.register_error_identity_linked
        else -> R.string.error_conflict
    }
    is AppError.RateLimited -> when (codeKey(this.code)) {
        "EMAIL_RESEND_MAX_ATTEMPTS" -> R.string.register_error_resend_exhausted
        "EMAIL_RESEND_COOLDOWN" -> R.string.register_error_resend_cooldown
        else -> R.string.error_rate_limited
    }
    is AppError.ServerError -> when (codeKey(this.code)) {
        "EMAIL_CONFIRMATION_REQUEST_FAILED" -> R.string.register_error_email_send_failed
        "SYNTHETIC_REGISTRY_UNAVAILABLE", "REGISTRATION_RETRY_UNAVAILABLE",
        "REGISTRATION_EMAIL_STATE_UNAVAILABLE" -> R.string.register_error_registry_unavailable
        else -> R.string.error_server
    }
    is AppError.MalformedResponse -> R.string.error_malformed_response
    is AppError.SecureStorage -> R.string.error_secure_storage
    is AppError.Unknown -> R.string.error_unknown
}
