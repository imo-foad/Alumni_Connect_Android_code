package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft

/**
 * فرص الشركة (٤٥ و٤٦ و٤٧). أوامر الحالة بترجّع الفرصة بعد التغيير.
 * لا حذف نهائي: الإغلاق هو الإجراء المتاح (إطار ٤٥).
 */
interface CompanyOpportunityRepository {
    suspend fun loadOpportunities(): AppResult<List<CompanyOpportunity>>
    suspend fun loadOpportunity(opportunityId: String): AppResult<CompanyOpportunity>

    /** [publish] true = "نشر" (JOB فقط)، false = "حفظ كمسودة". */
    suspend fun createOpportunity(
        draft: CompanyOpportunityDraft,
        publish: Boolean
    ): AppResult<CompanyOpportunity>

    suspend fun updateOpportunity(
        opportunityId: String,
        draft: CompanyOpportunityDraft
    ): AppResult<CompanyOpportunity>

    suspend fun publishOpportunity(opportunityId: String): AppResult<CompanyOpportunity>
    suspend fun closeOpportunity(opportunityId: String): AppResult<CompanyOpportunity>
}
