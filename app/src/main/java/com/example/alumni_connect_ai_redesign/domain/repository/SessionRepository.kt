package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * عقد إدارة الجلسة.
 *
 * كل شاشة وكل ViewModel بيتعامل مع العقد ده بس، مش مع التخزين. التنفيذ الحالي
 * [com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository]
 * في الذاكرة، والتنفيذ الحقيقي (تخزين مشفّر + تجديد توكن) هيكتب فوق نفس العقد
 * من غير ما نغيّر أي شاشة.
 *
 * قواعد ثابتة:
 * - [currentAccessToken] ما بترجّعش توكن منتهي أبداً؛ بترجّع `null` بدل ما
 *   تبعث توكن غير صالح للباك إند.
 * - [restore] بتتنادى مرة واحدة عند بداية التطبيق وبتقرأ من التخزين على IO.
 */
interface SessionRepository {
    val state: StateFlow<SessionState>

    /** يقرأ الجلسة المحفوظة مرة واحدة عند بداية التطبيق. */
    suspend fun restore()

    /** يحفظ جلسة جديدة بعد نجاح المصادقة. */
    suspend fun save(tokens: AccountTokens)

    /** يمسح بيانات الجلسة (تسجيل خروج / جلسة تالفة). */
    suspend fun clear()

    /** التوكن الصالح للطلبات المحمية، أو `null` لو مفيش جلسة أو التجديد مطلوب. */
    suspend fun currentAccessToken(): String?
}
