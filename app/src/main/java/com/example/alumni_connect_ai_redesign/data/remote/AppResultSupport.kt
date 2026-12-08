package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.AppResult

/**
 * بيرجّع القيمة لو النتيجة نجحت، ولو فشلت بينفّذ [exit] (عادةً `{ return it }`
 * من الدالة اللي بتنادي) فمفيش `when` متكرر في كل مستودع حقيقي.
 */
inline fun <T> AppResult<T>.getOrReturn(exit: (AppResult<Nothing>) -> Nothing): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> exit(this)
}
