package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * التحويل الوحيد من خطأ النقل لخطأ التطبيق.
 *
 * كل المستودعات بتستخدم [toAppError]، فمفيش خرائط أخطاء متفرقة في الحزم،
 * والشاشات بتشوف `AppError` بس.
 */
fun TransportError.toAppError(): AppError = when (this) {
    is TransportError.NoConnection -> AppError.NoInternet
    is TransportError.Dns -> AppError.DnsFailure
    is TransportError.Timeout -> AppError.ConnectionTimeout
    is TransportError.Unauthorized -> AppError.Unauthorized
    is TransportError.Forbidden -> AppError.Forbidden(code = code)
    is TransportError.NotFound -> AppError.NotFound(code = code)
    is TransportError.Validation -> AppError.Validation(code = code)
    is TransportError.Conflict -> AppError.Conflict(code = code)
    is TransportError.RateLimited ->
        AppError.RateLimited(retryAfterSeconds = retryAfterSeconds, code = code)
    is TransportError.Server -> AppError.ServerError(statusCode = statusCode, code = code)
    is TransportError.Parse -> AppError.MalformedResponse
    is TransportError.Unknown -> AppError.Unknown
}

/**
 * نفس التحويل لكن من استثناء حقيقي — بيتستخدم لما عميل الشبكة الحقيقي
 * (Supabase مثلاً) يرمي استثناء بدل ما يرجّع كود حالة.
 */
fun Throwable.toTransportError(): TransportError = when (this) {
    is TransportFailure -> error
    is UnknownHostException -> TransportError.Dns
    is SocketTimeoutException -> TransportError.Timeout
    is IOException -> TransportError.NoConnection
    else -> TransportError.Unknown
}
