package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration

/**
 * عقد البرامج والتسجيلات (الإطارات ١٥–١٨).
 *
 * شاشة تفاصيل البرنامج وشاشة تسجيلي بيتكلموا مع نفس العقد، عشان حالة
 * التسجيل تفضل من مصدر واحد.
 */
interface ProgramRepository {

    suspend fun loadProgram(programId: String): AppResult<ProgramDetail>

    suspend fun loadRegistration(registrationId: String): AppResult<ProgramRegistration>

    /** إلغاء التسجيل — بيرجّع التسجيل بحالته الجديدة وسجل حالاته. */
    suspend fun cancelRegistration(registrationId: String): AppResult<ProgramRegistration>
}
