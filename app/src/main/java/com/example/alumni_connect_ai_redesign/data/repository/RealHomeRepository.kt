package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ActivityEntry
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.ProfileCompletion
import com.example.alumni_connect_ai_redesign.domain.model.Recommendation
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository

/**
 * لوحة الخريج من Supabase المحلي. مفيش endpoint واحد للوحة، فبتتركّب من:
 * - `profiles` (الاسم) و`graduate_profiles` (التخصص) للحساب الحالي.
 * - `rpc/get_my_insights` لنسبة اكتمال الملف، و`projects` و`certifications` لعناصر
 *   "ينقصك" (المهارات من `skills_count`). الصورة غير متاحة في الباك إند فمش بتتحسب.
 * - `recommendations` (الأعلى درجة، ٥). لو فاضية بننادي `functions/v1/recommend` مرة
 *   واحدة (لو فشلت بنكمّل) ونقرا تاني.
 * - آخر طلب غير مسحوب من `applications`.
 */
class RealHomeRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : HomeRepository {

    override suspend fun loadHome(): AppResult<HomeSnapshot> {
        val userId = currentUserId()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Unauthorized)

        val profile = when (
            val result = gateway.rows(
                "rest/v1/profiles",
                mapOf("select" to "full_name", "id" to "eq.$userId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }
        val name = AppRows.text(profile, "full_name") ?: return AppResult.Failure(AppError.MalformedResponse)

        val graduate = when (
            val result = gateway.rows(
                "rest/v1/graduate_profiles",
                mapOf("select" to "major,department", "profile_id" to "eq.$userId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }
        val program = AppRows.text(graduate, "major") ?: AppRows.text(graduate, "department") ?: ""

        val insights = when (val result = gateway.rpcJson("get_my_insights", emptyMap())) {
            is AppResult.Failure -> return result
            is AppResult.Success -> MiniJson.asObject(result.value)
                ?: return AppResult.Failure(AppError.MalformedResponse)
        }
        val percent = AppRows.number(MiniJson.asObject(insights["profile_completion"]), "percent")
            ?.toInt()?.coerceIn(0, 100) ?: return AppResult.Failure(AppError.MalformedResponse)
        val skillsCount = MiniJson.asLong(insights["skills_count"]) ?: 0L
        val hasProject = when (val result = anyRow("rest/v1/projects")) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val hasCertificate = when (val result = anyRow("rest/v1/certifications")) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val missing = buildList {
            if (!hasProject) add(CompletionItem.PROJECT)
            if (!hasCertificate) add(CompletionItem.CERTIFICATE)
            if (skillsCount == 0L) add(CompletionItem.SKILL)
        }

        var recommendationRows = when (val result = fetchRecommendations()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (recommendationRows.isEmpty() && gateway.function("recommend", emptyMap()) is AppResult.Success) {
            recommendationRows = when (val result = fetchRecommendations()) {
                is AppResult.Failure -> return result
                is AppResult.Success -> result.value
            }
        }

        val latest = when (
            val result = gateway.rows(
                "rest/v1/applications",
                mapOf(
                    "select" to "id,status,applied_at,opportunities(title)",
                    "status" to "neq.WITHDRAWN",
                    "order" to "applied_at.desc",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }

        return AppResult.Success(
            HomeSnapshot(
                displayName = name,
                avatarInitial = AppRows.initial(name),
                identityKind = IdentityKind.GRADUATE,
                program = program,
                completion = ProfileCompletion(percent = percent, missingItems = missing),
                recommendations = recommendationRows.mapNotNull { recommendation(it) },
                latestActivity = latest?.let { activity(it) }
            )
        )
    }

    private suspend fun anyRow(path: String): AppResult<Boolean> {
        val rows = when (val result = gateway.rows(path, mapOf("select" to "id", "limit" to "1"))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(rows.isNotEmpty())
    }

    private suspend fun fetchRecommendations(): AppResult<List<Map<String, Any?>>> = gateway.rows(
        "rest/v1/recommendations",
        mapOf(
            "select" to "opportunity_id,score,opportunities(id,type,title,company_name,organizer_name)",
            "order" to "score.desc",
            "limit" to "5"
        )
    )

    private fun recommendation(row: Map<String, Any?>): Recommendation? {
        val opportunity = AppRows.child(row, "opportunities")
        val id = AppRows.text(row, "opportunity_id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val kind = when (AppRows.text(opportunity, "type")) {
            "JOB", "INTERNSHIP" -> RecommendationKind.JOB
            "TRAINING" -> RecommendationKind.TRAINING_PROGRAM
            else -> return null
        }
        val score = (row["score"] as? Number)?.toDouble() ?: return null
        val organization = AppRows.organization(opportunity)
        return Recommendation(
            id = id,
            title = title,
            source = organization,
            kind = kind,
            score = Math.round(score).toInt().coerceIn(0, 100),
            avatarInitial = AppRows.initial(organization)
        )
    }

    private fun activity(row: Map<String, Any?>): ActivityEntry? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(AppRows.child(row, "opportunities"), "title") ?: return null
        return ActivityEntry(
            id = id,
            title = title,
            submittedAtEpochMillis = AppRows.millis(row, "applied_at") ?: return null,
            status = when (AppRows.text(row, "status")) {
                "ACCEPTED", "SAMPLE_ACCEPTED" -> ActivityStatus.ACCEPTED
                "REJECTED", "SAMPLE_REJECTED" -> ActivityStatus.REJECTED
                else -> ActivityStatus.UNDER_REVIEW
            }
        )
    }
}
