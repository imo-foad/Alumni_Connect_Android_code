package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.MatchExplanationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendationPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendedOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillRefDto
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: التوصيات التلاتة بتاعة الإطار ١٩.
 * - [EMPTY]: مفيش توصيات (للفلتر الفاضي).
 * - [ERROR]: فشل شبكة.
 */
enum class RecommendationScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للتوصيات — بيبني DTOs ويعدّيها على الـ mapper، زي أي مستودع حقيقي.
 *
 * الفلترة والترقيم بيحصلوا هنا في التنفيذ المؤقت بنفس عقد السيرفر: الفلتر
 * بيوصل كوسيط، والصفحة بترجع فيها `has_more` و`next_cursor`.
 */
class FakeRecommendationRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 500L,
    private val scenario: RecommendationScenario = RecommendationScenario.DEFAULT
) : RecommendationRepository {

    override suspend fun loadRecommendations(
        filter: RecommendationFilter,
        page: PageRequest
    ): AppResult<Page<RecommendedOpportunity>> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == RecommendationScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        if (scenario == RecommendationScenario.EMPTY) {
            return@apiCall Page(items = emptyList())
        }

        val all = items().filter { matches(it, filter) }
        // التنفيذ المؤقت بيرجّع صفحة واحدة كاملة؛ نفس الشكل اللي السيرفر
        // هيرجّعه لما يبقى فيه آلاف التوصيات.
        RecommendationMapper.toDomain(
            RecommendationPageDto(
                items = all,
                has_more = false,
                next_cursor = null
            )
        )
    }

    /** الإشارات اللي المستودع سجّلها — الاختبارات بتقراها. */
    val interactions: MutableList<Pair<String, RecommendationInteraction>> = mutableListOf()

    override suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == RecommendationScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        // نفس قاعدة السيرفر: توصية مش موجودة = 404.
        if (items().none { it.id == opportunityId }) {
            throw TransportFailure(TransportError.NotFound())
        }
        interactions += opportunityId to interaction
    }

    private fun matches(dto: RecommendedOpportunityDto, filter: RecommendationFilter): Boolean =
        when (filter) {
            RecommendationFilter.ALL -> true
            RecommendationFilter.JOBS -> dto.kind == KIND_JOB
            RecommendationFilter.TRAINING -> dto.kind == KIND_TRAINING
            RecommendationFilter.PROGRAMS -> dto.kind == KIND_TRAINING_PROGRAM
        }

    private fun items(): List<RecommendedOpportunityDto> = listOf(
        RecommendedOpportunityDto(
            id = FakeOpportunityRepository.ID_DATA_ANALYST,
            title = "Data Analyst",
            organization_name = "Nile Analytics",
            organization_initial = "N",
            kind = KIND_JOB,
            match_score = 88,
            skills = listOf("SQL", "Power BI"),
            badge = null,
            avatar_tint = null,
            target = TARGET_OPPORTUNITY,
            match = MatchExplanationDto(
                band = "strong",
                matched_skills = listOf(SkillRefDto("skill-sql", "SQL"), SkillRefDto("skill-powerbi", "Power BI")),
                missing_skills = listOf(SkillRefDto("skill-python", "Python")),
                reasons = listOf("المهارتان الأساسيتان للوظيفة موجودتان في ملفك", "تخصصك نظم المعلومات مطابق لمجال الوظيفة"),
                explanation_ar = "ملفك يغطي أغلب متطلبات الوظيفة. إضافة Python هترفع توافقك أكتر."
            )
        ),
        RecommendedOpportunityDto(
            id = FakeProgramRepository.PROGRAM_ID,
            title = "Python لتحليل البيانات",
            organization_name = "أكاديمية",
            organization_initial = "P",
            kind = KIND_TRAINING_PROGRAM,
            match_score = 81,
            skills = emptyList(),
            badge = BADGE_WAITLIST,
            avatar_tint = "#EDE6D6",
            target = TARGET_PROGRAM,
            match = MatchExplanationDto(
                band = "good",
                matched_skills = listOf(SkillRefDto("skill-sql", "SQL")),
                missing_skills = emptyList(),
                reasons = listOf("البرنامج بيبني على مهارة SQL اللي عندك"),
                explanation_ar = "البرنامج مناسب كخطوة تالية في تحليل البيانات."
            )
        ),
        RecommendedOpportunityDto(
            id = FakeOpportunityRepository.ID_BI_INTERN,
            title = "BI Intern",
            organization_name = "Cairo Data",
            organization_initial = "C",
            kind = KIND_TRAINING,
            match_score = 74,
            skills = emptyList(),
            badge = BADGE_STARTING_SOON,
            avatar_tint = "#E3E6DD",
            target = TARGET_OPPORTUNITY,
            match = MatchExplanationDto(
                band = "fair",
                matched_skills = emptyList(),
                missing_skills = listOf(SkillRefDto("skill-powerbi", "Power BI"), SkillRefDto("skill-excel", "Excel")),
                reasons = listOf("تخصصك قريب من مجال التدريب"),
                explanation_ar = "التوافق متوسط لأن مهارات التدريب لسه مش في ملفك."
            )
        )
    )

    private companion object {
        const val KIND_JOB = "job"
        const val KIND_TRAINING = "training"
        const val KIND_TRAINING_PROGRAM = "training_program"
        const val BADGE_WAITLIST = "waitlist_only"
        const val BADGE_STARTING_SOON = "starting_soon"
        const val TARGET_OPPORTUNITY = "opportunity"
        const val TARGET_PROGRAM = "program"
    }
}
