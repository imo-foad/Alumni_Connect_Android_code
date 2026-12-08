package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail

/**
 * عقد الفرص (الإطارين ١٠ و١١).
 *
 * [loadOpportunities] بترجّع القائمة مرة واحدة، والفلترة والترتيب (بحث،
 * نوع، محفوظة، مفتوحة) بيتمّوا في الـ ViewModel على القائمة المحمّلة —
 * المستودع الحقيقي هياخد الفلاتر كوسائط لما الباك إند يتوصل، والعقد هنا
 * هيتوسّع بسطر.
 *
 * [toggleSaved] بتحفظ/تشيل الحفظ وبترجّع الفرصة بعد التغيير، عشان القائمة
 * والتفاصيل يفضلوا متزامنين.
 */
interface OpportunityRepository {
    suspend fun loadOpportunities(): AppResult<List<Opportunity>>

    suspend fun loadOpportunity(id: String): AppResult<OpportunityDetail>

    suspend fun toggleSaved(id: String): AppResult<Opportunity>
}
