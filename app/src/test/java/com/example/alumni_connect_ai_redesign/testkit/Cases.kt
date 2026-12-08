package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.core.common.AppResult

/**
 * مختصرات للحالات: كل نداء ناجح بيتسجل `ok` وكل نداء متوقع فشله بيتسجل
 * `failed`، عشان سطر التقرير يقول بالظبط إيه اللي اتجرب.
 */
suspend fun <T> ok(feature: String, label: String, call: suspend () -> AppResult<T>): T {
    val result = call()
    val value = TerminalReport.expectSuccess("$feature/$label", result)
    TerminalReport.step(feature, label)
    return value
}

suspend fun failed(feature: String, label: String, call: suspend () -> AppResult<*>) {
    val result = call()
    TerminalReport.expectFailure("$feature/$label", result)
    TerminalReport.step(feature, label)
}
