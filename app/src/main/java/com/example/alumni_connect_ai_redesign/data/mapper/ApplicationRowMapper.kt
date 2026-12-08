package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationEvent
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import java.util.Locale

/**
 * صفوف `applications` و`event_registrations` (PostgREST) لنماذج الدومين.
 *
 * الحالة بتتقرا كنص حر من الباك إند: `SHORTLISTED` و`INTERVIEW` مالهمش قيمة في
 * [ApplicationStatus] فبيتعرضوا "قيد المراجعة"، وأي نص غير معروف كمان. الحالات
 * `SAMPLE_*` (بيانات تجريبية) بتتعامل زي أخواتها.
 */
object ApplicationRowMapper {

    const val TARGET_SELECT = "id,type,title,company_name,organizer_name,requires_cv"
    const val CV_SELECT = "id,storage_path,size_bytes,is_active,parse_status,uploaded_at"
    const val APPLICATION_SELECT =
        "id,status,applied_at,opportunity_id,cv_document_id," +
            "opportunities(id,type,title,company_name,organizer_name,requires_cv)," +
            "cv_documents(id,storage_path,size_bytes,is_active,parse_status,uploaded_at)," +
            "application_status_history(new_status,changed_at)"
    const val REGISTRATION_SELECT =
        "id,status,registered_at,opportunity_id," +
            "opportunities(id,type,title,company_name,organizer_name,requires_cv)," +
            "event_registration_status_history(new_status,changed_at)"

    fun kind(type: String?): OpportunityKind? = when (type) {
        "JOB" -> OpportunityKind.JOB
        "INTERNSHIP" -> OpportunityKind.INTERNSHIP
        "TRAINING" -> OpportunityKind.PROGRAM
        else -> null
    }

    fun status(raw: String?): ApplicationStatus = when (raw) {
        "SUBMITTED" -> ApplicationStatus.SUBMITTED
        "WITHDRAWN" -> ApplicationStatus.WITHDRAWN
        "SHORTLISTED" -> ApplicationStatus.SHORTLISTED
        "INTERVIEW" -> ApplicationStatus.INTERVIEW
        "ACCEPTED", "SAMPLE_ACCEPTED" -> ApplicationStatus.ACCEPTED
        "REJECTED", "SAMPLE_REJECTED" -> ApplicationStatus.REJECTED
        else -> ApplicationStatus.UNDER_REVIEW
    }

    /** تسجيل التدريب بيتعرض في شاشة الطلب كـ "تم التقديم"، والإلغاء كـ "تم السحب". */
    fun registrationStatus(raw: String?): ApplicationStatus = when (raw) {
        "CANCELLED" -> ApplicationStatus.WITHDRAWN
        else -> ApplicationStatus.SUBMITTED
    }

    fun target(opportunity: Map<String, Any?>?): ApplicationTarget? {
        val id = AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val kind = kind(AppRows.text(opportunity, "type")) ?: return null
        return ApplicationTarget(
            opportunityId = id,
            title = title,
            organizationName = AppRows.organization(opportunity),
            kind = kind,
            referenceCode = "#" + id.take(8).uppercase(Locale.US),
            requiresCv = AppRows.flag(opportunity, "requires_cv") == true
        )
    }

    fun cv(row: Map<String, Any?>?): CvDocument? {
        val id = AppRows.text(row, "id") ?: return null
        val path = AppRows.text(row, "storage_path") ?: return null
        return CvDocument(
            id = id,
            fileName = path.substringAfterLast('/'),
            uploadedAtEpochMillis = AppRows.millis(row, "uploaded_at") ?: 0L,
            sizeKb = kilobytes(AppRows.number(row, "size_bytes")),
            isActive = AppRows.flag(row, "is_active") == true,
            isParsed = AppRows.text(row, "parse_status") == "DONE"
        )
    }

    fun application(row: Map<String, Any?>): Application? {
        val id = AppRows.text(row, "id") ?: return null
        val target = target(AppRows.child(row, "opportunities")) ?: return null
        val submittedAt = AppRows.millis(row, "applied_at") ?: return null
        val history = events(AppRows.children(row, "application_status_history")) { status(it) }
        return Application(
            id = id,
            target = target,
            status = status(AppRows.text(row, "status")),
            submittedAtEpochMillis = submittedAt,
            attachedCv = cv(AppRows.child(row, "cv_documents")),
            events = history.ifEmpty {
                listOf(ApplicationEvent(ApplicationStatus.SUBMITTED, submittedAt))
            }
        )
    }

    /** تسجيل في تدريب كطلب: الجسر لحد ما شاشة التسجيل الناجح تتوصل بمسارها. */
    fun registration(row: Map<String, Any?>): Application? {
        val id = AppRows.text(row, "id") ?: return null
        val target = target(AppRows.child(row, "opportunities")) ?: return null
        val registeredAt = AppRows.millis(row, "registered_at") ?: return null
        val history = events(AppRows.children(row, "event_registration_status_history")) {
            registrationStatus(it)
        }
        return Application(
            id = id,
            target = target,
            status = registrationStatus(AppRows.text(row, "status")),
            submittedAtEpochMillis = registeredAt,
            attachedCv = null,
            events = history.ifEmpty {
                listOf(ApplicationEvent(ApplicationStatus.SUBMITTED, registeredAt))
            }
        )
    }

    private fun events(
        rows: List<Map<String, Any?>>,
        map: (String?) -> ApplicationStatus
    ): List<ApplicationEvent> {
        val ordered = rows.mapNotNull { row ->
            val at = AppRows.millis(row, "changed_at") ?: return@mapNotNull null
            ApplicationEvent(map(AppRows.text(row, "new_status")), at)
        }.sortedBy { it.atEpochMillis }
        val out = ArrayList<ApplicationEvent>()
        for (event in ordered) {
            if (out.lastOrNull()?.status != event.status) out.add(event)
        }
        return out
    }

    private fun kilobytes(bytes: Long?): Int = (((bytes ?: 0L) + 1023L) / 1024L).toInt()
}
