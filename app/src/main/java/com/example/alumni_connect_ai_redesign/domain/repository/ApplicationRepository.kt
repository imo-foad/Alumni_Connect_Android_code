package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument

/**
 * عقد التقديم على الفرص.
 *
 * الشاشات بتتكلم مع العقد ده بس؛ لما الباك إند يتوصل بنكتب تنفيذاً حقيقياً
 * بنفس التوقيعات ونبدّله في `AppContainer` من غير ما شاشة تتغيّر.
 */
interface ApplicationRepository {

    /** ملخص الفرصة لرأس شاشة التقديم (١٢). */
    suspend fun loadTarget(opportunityId: String): AppResult<ApplicationTarget>

    /** مكتبة السير الذاتية اللي المستخدم يختار منها. */
    suspend fun loadCvLibrary(): AppResult<List<CvDocument>>

    /** إرسال الطلب — بيرجّع الطلب المنشأ بحالته الأولى وسجل حالاته. */
    suspend fun submit(draft: ApplicationDraft): AppResult<Application>

    /** طلب واحد بسجل حالاته (١٣). */
    suspend fun loadApplication(applicationId: String): AppResult<Application>

    /** سحب الطلب — بيرجّع الطلب بحالته الجديدة. */
    suspend fun withdraw(applicationId: String): AppResult<Application>
}
