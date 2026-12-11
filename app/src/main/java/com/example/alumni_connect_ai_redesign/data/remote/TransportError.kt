package com.example.alumni_connect_ai_redesign.data.remote

/**
 * أخطاء طبقة النقل — الشكل اللي بيطلع من الشبكة قبل الترجمة.
 *
 * ممنوع أي طبقة أعلى تشوف النوع ده: [toAppError] بتحوّله لخطأ التطبيق الموحّد
 * (`AppError`) اللي كل الشاشات بتستهلكه.
 */
sealed class TransportError {
    data object NoConnection : TransportError()
    data object Dns : TransportError()
    data object Timeout : TransportError()
    data object Unauthorized : TransportError()
    data class Forbidden(val code: String? = null) : TransportError()
    data class NotFound(val code: String? = null) : TransportError()
    data class Validation(val code: String? = null) : TransportError()
    data class Conflict(val code: String? = null) : TransportError()
    data class RateLimited(val retryAfterSeconds: Long? = null, val code: String? = null) : TransportError()
    data class Server(val statusCode: Int, val code: String? = null) : TransportError()
    data object Parse : TransportError()
    data object Unknown : TransportError()
}

/** استثناء داخلي بيحمل [TransportError] من التنفيذ المؤقت أو من عميل الشبكة. */
class TransportFailure(val error: TransportError) : Exception(error.toString())
