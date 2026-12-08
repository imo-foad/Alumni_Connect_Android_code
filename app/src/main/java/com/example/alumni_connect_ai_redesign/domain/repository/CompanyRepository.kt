package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile

/**
 * لوحة الشركة (٣٩ و٤٠)، الملف للقراءة (٤٢)، وإنشاء شركة (٤١).
 *
 * مفيش "طلب توثيق": التصميم ما بيعرضش زر، والإطار ٤٢ بيقول إن إنشاء الشركة
 * لا يعني توثيقها تلقائيًا. لو المستخدم معندوش شركة، النداءات بترجّع
 * `NotFound("company")` والواجهة بتعرض إنشاء شركة.
 */
interface CompanyRepository {
    suspend fun loadDashboard(): AppResult<CompanyDashboard>
    suspend fun loadProfile(): AppResult<CompanyProfile>
    suspend fun createCompany(draft: CompanyDraft): AppResult<CompanyProfile>
}

/** عقد صغير للصلاحية: التحقق والدور، للشاشات اللي بتقفل أزرارها بيهم. */
interface CompanyAccessRepository {
    suspend fun loadAccess(): AppResult<CompanyAccess>
}
