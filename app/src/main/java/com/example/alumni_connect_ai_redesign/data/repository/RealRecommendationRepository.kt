package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationMapper
import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository

/**
 * قائمة التوصيات (١٩) من `functions/v1/recommend` (بيحسب لو المدخلات اتغيّرت، وإلا بيرجّع
 * الكاش). الدالة بترجّع القائمة كلها، فالفلتر والترقيم بيحصلوا هنا بعد النداء. أول صفحة
 * (من غير cursor) بتنادي الدالة؛ "عرض المزيد" بيكمّل من آخر قائمة اتحمّلت عشان ميستهلكش
 * حصة الدالة. أسماء المهارات من `skills` (الدالة بترجّع المعرّفات بس).
 */
class RealRecommendationRepository(
    private val gateway: BackendGateway
) : RecommendationRepository {

    @Volatile
    private var loaded: List<RecommendedOpportunity>? = null

    override suspend fun loadRecommendations(
        filter: RecommendationFilter,
        page: PageRequest
    ): AppResult<Page<RecommendedOpportunity>> {
        val cached = loaded
        val all = if (page.cursor != null && cached != null) {
            cached
        } else {
            when (val fresh = fetch()) {
                is AppResult.Success -> fresh.value.also { loaded = it }
                is AppResult.Failure -> {
                    // §9: STALE_SNAPSHOT = الملف اتغيّر أثناء الحساب والكاش القديم سليم،
                    // فبنفضل نعرض اللي كان معروض بدل ما نفضّي الشاشة.
                    if (!isStaleSnapshot(fresh.error) || cached == null) {
                        return AppResult.Failure(fresh.error)
                    }
                    cached
                }
            }
        }
        return AppResult.Success(OffsetPaging.slice(all.filter { matches(it, filter) }, page))
    }

    private suspend fun fetch(): AppResult<List<RecommendedOpportunity>> {
        val json = gateway.function("recommend", emptyMap()).getOrReturn { return it }
        val body = MiniJson.asObject(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        val items = AppRows.children(body, "items")
        val ids = RecommendationRowMapper.skillIds(items)
        val names = if (ids.isEmpty()) {
            emptyMap<String, String>()
        } else {
            gateway.rows(
                "rest/v1/skills",
                mapOf("select" to "id,canonical_name", "id" to "in.(" + ids.joinToString(",") + ")")
            ).getOrReturn { return it }.mapNotNull { row ->
                val id = AppRows.text(row, "id")
                val name = AppRows.text(row, "canonical_name")
                if (id == null || name == null) null else id to name
            }.toMap()
        }
        val dtos = items.mapNotNull { RecommendationRowMapper.item(it, names) }
        return AppResult.Success(dtos.map { RecommendationMapper.toDomain(it) })
    }

    private fun matches(item: RecommendedOpportunity, filter: RecommendationFilter): Boolean =
        when (filter) {
            RecommendationFilter.ALL -> true
            RecommendationFilter.JOBS -> item.kind == RecommendationKind.JOB
            RecommendationFilter.TRAINING -> item.kind == RecommendationKind.TRAINING
            RecommendationFilter.PROGRAMS -> item.kind == RecommendationKind.TRAINING_PROGRAM
        }

    /**
     * إشارة تفاعل على توصية — اللي بيخلي أوزان 0014 تتحرك فعلاً.
     * اللي بيستدعيها (الـ ViewModel) بيتجاهل الفشل: فتح الفرصة أهم من التسجيل.
     */
    override suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit> {
        if (!AppRows.isUuid(opportunityId)) {
            return AppResult.Failure(AppError.NotFound(NOT_RECOMMENDED_CODE))
        }
        val body = linkedMapOf<String, Any?>(
            "p_opportunity_id" to opportunityId,
            "p_interaction_type" to interaction.name
        )
        return when (val result = gateway.rpcRow(INTERACTION_RPC, body)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    /** 409 STALE_SNAPSHOT: الملف اتغيّر أثناء الحساب، والسيرفر سايب الكاش زي ما هو. */
    private fun isStaleSnapshot(error: AppError): Boolean = when (error) {
        is AppError.Conflict -> error.code == STALE_SNAPSHOT_CODE
        is AppError.Validation -> error.code == STALE_SNAPSHOT_CODE
        else -> false
    }

    private companion object {
        const val INTERACTION_RPC = "record_recommendation_interaction"
        const val STALE_SNAPSHOT_CODE = "STALE_SNAPSHOT"
        const val NOT_RECOMMENDED_CODE = "RECOMMENDATION_NOT_FOUND"
    }
}
