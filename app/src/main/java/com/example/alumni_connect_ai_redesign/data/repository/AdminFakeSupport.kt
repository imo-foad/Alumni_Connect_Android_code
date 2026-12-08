package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure

/** حالات كل Fake في حزمة الأدمن: [DEFAULT] بيانات الإطار، [EMPTY] طابور فاضي، [ERROR] فشل شبكة. */
enum class AdminScenario { DEFAULT, EMPTY, ERROR }

/** معرّف اختبار لمستخدم أو شركة مش موجودة على المنصة. */
const val ADMIN_UNKNOWN_ID = "00000000-0000-4000-8000-000000000000"

private val adminUuid = Regex(
    "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
)

/** السيرفر بيرفض سبب فاضي أو أقصر من [min] أو أطول من ١٠٠٠ حرف. */
internal fun requireAdminReason(reason: String, min: Int) {
    val length = reason.trim().length
    if (length < min || length > 1000) throw TransportFailure(TransportError.Validation("reason"))
}

internal fun requireAdminUuid(value: String) {
    if (!adminUuid.matches(value.trim())) throw TransportFailure(TransportError.Validation("uuid"))
}

internal fun failIfAdminError(scenario: AdminScenario) {
    if (scenario == AdminScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
}
