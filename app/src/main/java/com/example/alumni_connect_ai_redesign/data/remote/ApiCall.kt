package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/**
 * غلاف واحد لكل نداء مستودع.
 *
 * بيضمن إن كل المستودعات بترجّع [AppResult] بنفس شكل الخطأ، وبيحوّل أي استثناء
 * لخطأ تطبيق موحّد. التنفيذ المؤقت بيرمي [TransportFailure] عشان يجرّب نفس
 * المسار اللي الشبكة الحقيقية هتمشي فيه.
 */
suspend fun <T> apiCall(
    dispatchers: AppDispatchers,
    block: suspend () -> T
): AppResult<T> = withContext(dispatchers.io) {
    try {
        AppResult.Success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Throwable) {
        AppResult.Failure(failure.toTransportError().toAppError())
    }
}
