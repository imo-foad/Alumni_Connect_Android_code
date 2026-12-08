package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord

/** عقد المعلومات الأكاديمية (الإطار ٣٤) — قراءة فقط، مفيش أي أمر كتابة. */
interface AcademicRepository {

    suspend fun loadAcademicRecord(): AppResult<AcademicRecord>
}
