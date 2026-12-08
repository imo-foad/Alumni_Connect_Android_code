package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.core.common.AppResult

/** عقد قرار الدخول: هويات الحساب والافتراضية منها (واجهة صغيرة لشاشة الدخول بس). */
interface AccountEntryRepository {
    suspend fun loadAccountIdentities(): AppResult<AccountIdentities>
}
