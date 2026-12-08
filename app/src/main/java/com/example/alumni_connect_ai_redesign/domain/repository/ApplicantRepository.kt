package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantSummary

/**
 * متقدمو الشركة كلها (٤٨ و٤٩ و٥٠) — قائمة واحدة مش لكل فرصة، بصفحات.
 * القرار بيرجّع المتقدم بحالته الجديدة وسجله.
 */
interface ApplicantRepository {
    suspend fun loadApplicants(
        filter: ApplicantFilter,
        page: PageRequest = PageRequest.First
    ): AppResult<Page<ApplicantSummary>>

    suspend fun loadApplicant(applicantId: String): AppResult<ApplicantDetail>
    suspend fun decide(applicantId: String, status: ApplicantStatus): AppResult<ApplicantDetail>
}
