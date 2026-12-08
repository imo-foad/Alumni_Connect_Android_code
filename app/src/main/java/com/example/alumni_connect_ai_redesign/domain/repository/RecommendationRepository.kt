package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity

/**
 * عقد التوصيات (الإطار ١٩).
 *
 * بيرجّع صفحة ([Page]) مش قائمة كاملة، عشان الشاشة تتكتب من الأول على أساس
 * إن فيه صفحات جاية من السيرفر: [PageRequest] بيروح، و[Page.nextCursor] بيرجع.
 */
interface RecommendationRepository {

    suspend fun loadRecommendations(
        filter: RecommendationFilter,
        page: PageRequest
    ): AppResult<Page<RecommendedOpportunity>>

    /**
     * تسجيل إشارة تفاعل (فتح، إخفاء، مش مهتم) — دي اللي بتخلي الترتيب يتعلّم.
     * الفشل هنا مش بيمنع المستخدم من حاجة، فاللي بيستدعيها بيتجاهل النتيجة.
     */
    suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit>
}
