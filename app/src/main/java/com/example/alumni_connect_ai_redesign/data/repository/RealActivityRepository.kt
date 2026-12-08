package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ActivityFeed
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecord
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository

/**
 * نشاطي من Supabase المحلي: `applications` و`event_registrations` و`saved_opportunities`
 * (الأحدث الأول، حد أقصى ١٠٠ في كل واحدة). الـ RLS بيقصرها على صاحب الحساب.
 *
 * - الطلبات: معرّف الصف = معرّف الطلب. SHORTLISTED وINTERVIEW ليهم قيمهم هنا.
 * - التسجيلات: REGISTERED = مقبول، WAITLISTED = قيد المراجعة، CANCELLED = تم السحب.
 * - المحفوظات: معرّف الصف = معرّف الفرصة، والحالة "قيد المراجعة" زي النسخة الوهمية.
 */
class RealActivityRepository(
    private val gateway: BackendGateway
) : ActivityRepository {

    override suspend fun loadFeed(): AppResult<ActivityFeed> {
        val applications = when (
            val result = gateway.rows(
                "rest/v1/applications",
                mapOf(
                    "select" to "id,status,applied_at,opportunities(title,company_name,organizer_name)",
                    "order" to "applied_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registrations = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf(
                    "select" to "id,status,registered_at,opportunities(title,company_name,organizer_name)",
                    "order" to "registered_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (
            val result = gateway.rows(
                "rest/v1/saved_opportunities",
                mapOf(
                    "select" to "opportunity_id,saved_at,opportunities(title,company_name,organizer_name)",
                    "order" to "saved_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val feed = ActivityFeed(
            applications = applications.mapNotNull {
                record(it, idKey = "id", timeKey = "applied_at", status = applicationStatus(AppRows.text(it, "status")))
            },
            registrations = registrations.mapNotNull {
                record(it, idKey = "id", timeKey = "registered_at", status = registrationStatus(AppRows.text(it, "status")))
            },
            saved = saved.mapNotNull {
                record(it, idKey = "opportunity_id", timeKey = "saved_at", status = ActivityRecordStatus.UNDER_REVIEW)
            }
        )
        return AppResult.Success(feed)
    }

    private fun record(
        row: Map<String, Any?>,
        idKey: String,
        timeKey: String,
        status: ActivityRecordStatus
    ): ActivityRecord? {
        val id = AppRows.text(row, idKey) ?: return null
        val opportunity = AppRows.child(row, "opportunities")
        val title = AppRows.text(opportunity, "title") ?: return null
        val organization = AppRows.organization(opportunity)
        return ActivityRecord(
            id = id,
            title = title,
            organizationName = organization,
            organizationInitial = AppRows.initial(organization),
            avatarTone = AppRows.tone(organization),
            sinceEpochMillis = AppRows.millis(row, timeKey) ?: return null,
            status = status
        )
    }

    private fun applicationStatus(raw: String?): ActivityRecordStatus = when (raw) {
        "SHORTLISTED" -> ActivityRecordStatus.SHORTLISTED
        "INTERVIEW", "SAMPLE_INTERVIEW" -> ActivityRecordStatus.INTERVIEW
        "ACCEPTED", "SAMPLE_ACCEPTED" -> ActivityRecordStatus.ACCEPTED
        "REJECTED", "SAMPLE_REJECTED" -> ActivityRecordStatus.REJECTED
        "WITHDRAWN" -> ActivityRecordStatus.WITHDRAWN
        else -> ActivityRecordStatus.UNDER_REVIEW
    }

    private fun registrationStatus(raw: String?): ActivityRecordStatus = when (raw) {
        "REGISTERED" -> ActivityRecordStatus.ACCEPTED
        "CANCELLED" -> ActivityRecordStatus.WITHDRAWN
        else -> ActivityRecordStatus.UNDER_REVIEW
    }

    private companion object {
        const val LIMIT = "100"
    }
}
