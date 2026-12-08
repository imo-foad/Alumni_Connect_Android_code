package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.OpportunityMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityDtoParser
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityRowDto
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository

/**
 * الفرص من PostgREST على Supabase المحلي.
 *
 * - القايمة: `rest/v1/opportunities` (JOB و INTERNSHIP و TRAINING، الأحدث الأول،
 *   حد أقصى ١٠٠) + `rest/v1/saved_opportunities` لعلامة المحفوظ، والطلب بيحدّد `status=eq.ACTIVE`.
 * - المقفول واللي عدّى موعده مش بيوصلوا للشاشة: السيرفر بيرجّع ACTIVE بس، والباقي
 *   بيتشال بعد الـ mapping بقاعدة `public.is_opportunity_open` (0026). التفاصيل
 *   لسه بتفتح بالمعرّف، فلينك قديم لفرصة مقفولة بيعرض حالته صح.
 * - التفاصيل: الصف + المحفوظ + `rpc/get_opportunity_eligibility` + الـ CV النشط
 *   (`cv_documents`) + مهارات الخريج (`graduate_skills`) لتحديد المهارات المطابقة.
 * - الحفظ: POST على `saved_opportunities` بـ `graduate_id` من توكن الجلسة، والإلغاء
 *   DELETE بفلتر `opportunity_id`. الـ RLS هو اللي بيقصرها على صاحب الحساب.
 * - التقديم لسه على التنفيذ الوهمي في الجولة دي.
 * - لو الباك إند ما فيهوش عمودي `company_verification_status` / `requires_cv`
 *   (400 على الاستعلام الكامل) بنعيد الاستعلام من غيرهم وبنفتكر ده.
 * - المعرّف اللي مش UUID (مثلاً من شاشة لسه وهمية) = "غير موجودة" من غير نداء.
 */
class RealOpportunityRepository(
    private val api: ApiClient,
    private val currentUserId: suspend () -> String?,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers
) : OpportunityRepository {

    @Volatile
    private var extendedColumns = true

    override suspend fun loadOpportunities(): AppResult<List<Opportunity>> {
        val rows = when (
            val result = fetchRows(
                mapOf(
                    "type" to "in.(JOB,INTERNSHIP,TRAINING)",
                    "status" to "eq.ACTIVE",
                    "order" to "created_at.desc",
                    "limit" to LIST_LIMIT.toString()
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (val result = fetchSavedIds(null)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val now = nowMillis()
        return AppResult.Success(
            rows.map { OpportunityMapper.toOpportunity(it, it.id in saved, now) }
                .filter { it.status == OpportunityStatus.OPEN }
        )
    }

    override suspend fun loadOpportunity(id: String): AppResult<OpportunityDetail> {
        if (!isUuid(id)) return notFound()
        val dto = when (val result = fetchOne(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (val result = fetchSavedIds(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> id in result.value
        }
        val failures = when (val result = fetchEligibilityFailures(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val hasCv = when (
            val result = fetchList(
                CV_PATH,
                mapOf("select" to "id", "is_active" to "eq.true", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.isNotEmpty()
        }
        val owned = when (val result = fetchList(MY_SKILLS_PATH, mapOf("select" to "skill_id"))) {
            is AppResult.Failure -> return result
            is AppResult.Success ->
                OpportunityDtoParser.column(result.value, "skill_id")?.toSet().orEmpty()
        }
        return AppResult.Success(
            OpportunityMapper.toDetail(dto, saved, nowMillis(), failures, hasCv, owned)
        )
    }

    override suspend fun toggleSaved(id: String): AppResult<Opportunity> {
        if (!isUuid(id)) return notFound()
        val wasSaved = when (val result = fetchSavedIds(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> id in result.value
        }
        val nowSaved = !wasSaved
        if (nowSaved) {
            val userId = currentUserId()?.takeIf { it.isNotBlank() }
                ?: return AppResult.Failure(AppError.Unauthorized)
            val inserted = apiCall(dispatchers) {
                api.post(
                    SAVED_PATH,
                    mapOf("graduate_id" to userId, "opportunity_id" to id),
                    ApiAuth.Session
                )
            }
            // 409 = اتحفظت قبل كده (unique): النتيجة المطلوبة متحققة.
            if (inserted is AppResult.Failure && inserted.error !is AppError.Conflict) {
                return AppResult.Failure(inserted.error)
            }
        } else {
            val deleted = apiCall(dispatchers) {
                api.delete(SAVED_PATH, mapOf("opportunity_id" to "eq.$id"))
            }
            if (deleted is AppResult.Failure) return AppResult.Failure(deleted.error)
        }
        val dto = when (val result = fetchOne(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(OpportunityMapper.toOpportunity(dto, nowSaved, nowMillis()))
    }

    private suspend fun fetchOne(id: String): AppResult<OpportunityRowDto> {
        val rows = when (val result = fetchRows(mapOf("id" to "eq.$id", "limit" to "1"))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound()
        return AppResult.Success(row)
    }

    private suspend fun fetchRows(filters: Map<String, String>): AppResult<List<OpportunityRowDto>> {
        val first = queryRows(filters, extendedColumns)
        if (extendedColumns && first is AppResult.Failure && first.error is AppError.Validation) {
            val retry = queryRows(filters, false)
            if (retry is AppResult.Success) extendedColumns = false
            return retry
        }
        return first
    }

    private suspend fun queryRows(
        filters: Map<String, String>,
        extended: Boolean
    ): AppResult<List<OpportunityRowDto>> {
        val select = if (extended) SELECT_FULL else SELECT_BASIC
        val json = when (val raw = apiCall(dispatchers) { api.get(OPPORTUNITIES_PATH, filters + ("select" to select)) }) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val rows = OpportunityDtoParser.rows(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(rows)
    }

    /** معرّفات الفرص المحفوظة (كلها، أو فرصة واحدة لو [only] موجود). */
    private suspend fun fetchSavedIds(only: String?): AppResult<Set<String>> {
        val query = linkedMapOf("select" to "opportunity_id")
        if (only != null) query["opportunity_id"] = "eq.$only"
        val list = when (val result = fetchList(SAVED_PATH, query)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val ids = OpportunityDtoParser.column(list, "opportunity_id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(ids.toSet())
    }

    private suspend fun fetchEligibilityFailures(id: String): AppResult<List<String>> {
        val json = when (
            val raw = apiCall(dispatchers) {
                api.post(ELIGIBILITY_RPC, mapOf("p_opportunity_id" to id), ApiAuth.Session)
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val failures = OpportunityDtoParser.strings(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(failures)
    }

    /** قراءة قايمة JSON خام. بترجّع القايمة نفسها عشان الـ parser يشتغل عليها. */
    private suspend fun fetchList(path: String, query: Map<String, String>): AppResult<List<Any?>> {
        val json = when (val raw = apiCall(dispatchers) { api.get(path, query) }) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val list = MiniJson.asList(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(list)
    }

    private fun nowMillis(): Long = clock.nowEpochSeconds() * 1_000L

    private fun isUuid(value: String): Boolean = UUID_PATTERN.matches(value)

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.Validation(code = OPPORTUNITY_NOT_FOUND_CODE))

    companion object {
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
        private const val LIST_LIMIT = 100
        private const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        private const val SAVED_PATH = "rest/v1/saved_opportunities"
        private const val CV_PATH = "rest/v1/cv_documents"
        private const val MY_SKILLS_PATH = "rest/v1/graduate_skills"
        private const val ELIGIBILITY_RPC = "rest/v1/rpc/get_opportunity_eligibility"

        private const val SELECT_BASIC =
            "id,type,title,company_name,organizer_name,description,status,location," +
                "attendance_mode,deadline,start_at,end_at,created_at," +
                "job_details(employment_type)," +
                "opportunity_skills(skill_id,is_required,skills(canonical_name))"
        private const val SELECT_FULL =
            "id,type,title,company_name,organizer_name,company_verification_status," +
                "description,status,location,attendance_mode,deadline,start_at,end_at," +
                "created_at,requires_cv,job_details(employment_type)," +
                "opportunity_skills(skill_id,is_required,skills(canonical_name))"

        private val UUID_PATTERN =
            Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    }
}
