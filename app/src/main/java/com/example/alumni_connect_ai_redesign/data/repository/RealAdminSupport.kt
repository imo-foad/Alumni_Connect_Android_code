package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.ReportReason
import com.example.alumni_connect_ai_redesign.domain.model.ReportTarget

/**
 * أدوات مشتركة بين مستودعات الإدارة (٥١-٥٧).
 *
 * [ensure] بتنادي `assert_platform_admin()` قبل أي قراءة أو إجراء: الحساب اللي
 * مش أدمن بياخد Forbidden("ADMIN_REQUIRED") من السيرفر، والواجهة بتترجمها لرسالة
 * "ليس لديك صلاحية" بدل شاشة فاضية أو انهيار.
 */
internal object AdminGate {

    const val ADMIN_REQUIRED_CODE = "ADMIN_REQUIRED"

    suspend fun ensure(gateway: BackendGateway): AppResult<Unit> =
        when (val call = gateway.rpcJson(ASSERT_RPC, linkedMapOf<String, Any?>())) {
            is AppResult.Failure -> call
            is AppResult.Success -> AppResult.Success(Unit)
        }

    /** RPC بيرجّع جدول صفوف (set-returning) بدل صف واحد. */
    suspend fun rows(
        gateway: BackendGateway,
        name: String,
        body: Map<String, Any?>
    ): AppResult<List<Map<String, Any?>>> =
        when (val call = gateway.rpcJson(name, body)) {
            is AppResult.Failure -> call
            is AppResult.Success -> AppRows.rows(call.value)
                ?.let { AppResult.Success(it) }
                ?: AppResult.Failure(AppError.MalformedResponse)
        }

    /**
     * الجزء اللي لسه ملهوش RPC أو قراءة مسموحة على الباك إند (main):
     * بنرجّع "غير متاح" بدل ما نخترع بيانات.
     */
    fun unavailable(): AppResult.Failure =
        AppResult.Failure(AppError.Validation(AppError.Validation.CODE_FEATURE_UNAVAILABLE))

    fun invalid(code: String): AppResult.Failure = AppResult.Failure(AppError.Validation(code))

    fun notFound(code: String): AppResult.Failure = AppResult.Failure(AppError.NotFound(code))

    /** نص السبب بعد التشذيب، أو null لو بره حدود الإطار. */
    fun reason(reason: String, min: Int): String? =
        reason.trim().takeIf { it.length in min..AdminReasonLimits.MAX }

    fun reportReason(code: String?): ReportReason = when (code) {
        SPAM -> ReportReason.SPAM
        HARASSMENT -> ReportReason.HARASSMENT
        MISINFORMATION -> ReportReason.MISINFORMATION
        else -> ReportReason.OTHER
    }

    fun reportTarget(code: String?): ReportTarget = when (code) {
        COMMENT -> ReportTarget.COMMENT
        else -> ReportTarget.POST
    }

    /** عمر البلاغ بالساعات من وقت الإنشاء (السيرفر بيبعت created_at). */
    fun ageHours(atMillis: Long?): Int {
        if (atMillis == null) return 0
        val diff = System.currentTimeMillis() - atMillis
        if (diff <= 0L) return 0
        return (diff / HOUR_MILLIS).toInt()
    }

    fun excerpt(text: String?): String {
        val trimmed = text?.trim().orEmpty()
        return if (trimmed.length <= EXCERPT_LIMIT) trimmed else trimmed.take(EXCERPT_LIMIT)
    }

    private const val ASSERT_RPC = "assert_platform_admin"
    private const val SPAM = "spam"
    private const val HARASSMENT = "harassment"
    private const val MISINFORMATION = "misinformation"
    private const val COMMENT = "comment"
    private const val HOUR_MILLIS = 3600000L
    private const val EXCERPT_LIMIT = 160
}
