package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.AcademicRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository

/**
 * السجل الأكاديمي من `student_academic_records` — قراءة فقط، زي العقد.
 *
 * RLS بيرجّع صف المستخدم بس، فمفيش فلتر بـ id هنا. الحساب اللي مالوش صف
 * (زي حساب خريج) بيرجع `NotFound(ACADEMIC_RECORD_NOT_FOUND)`، والشاشة بتعرض
 * رسالة "مش موجود" مع إعادة المحاولة.
 */
class RealAcademicRepository(
    private val gateway: BackendGateway
) : AcademicRepository {

    override suspend fun loadAcademicRecord(): AppResult<AcademicRecord> {
        val rows = gateway.rows(
            "rest/v1/student_academic_records",
            mapOf("select" to AcademicRowMapper.SELECT, "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(RECORD_NOT_FOUND_CODE))
        val record = AcademicRowMapper.record(row)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(record)
    }

    private companion object {
        const val RECORD_NOT_FOUND_CODE = "ACADEMIC_RECORD_NOT_FOUND"
    }
}
