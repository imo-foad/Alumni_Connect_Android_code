package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantCvDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantEventDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantSummaryDto
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantCv
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantEvent
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantSummary

/**
 * تحويل المتقدمين. عمر الطلب بالأيام بيتحسب من [nowMillis] اللي بيتبعت صراحة
 * (المستودع الحقيقي بيبعت ساعة الجهاز، والـfake بيبعت ثابت) عشان التحويل حتمي.
 */
object ApplicantMapper {

    private const val DAY_MILLIS = 86_400_000L

    fun toDomain(dto: ApplicantSummaryDto, nowMillis: Long): ApplicantSummary = ApplicantSummary(
        id = dto.id,
        number = dto.number,
        opportunityTitle = dto.opportunity_title,
        ageDays = ageDays(Iso8601.parseMillis(dto.applied_at), nowMillis),
        status = status(dto.status)
    )

    fun toDomain(dto: ApplicantDetailDto, nowMillis: Long): ApplicantDetail = ApplicantDetail(
        id = dto.id,
        number = dto.number,
        opportunityTitle = dto.opportunity_title,
        ageDays = ageDays(Iso8601.parseMillis(dto.applied_at), nowMillis),
        status = status(dto.status),
        cv = dto.cv?.let { toDomain(it) },
        history = dto.history.map { toDomain(it) },
        allowedNext = dto.allowed_next.map { status(it) }.toSet(),
        canDecide = dto.can_decide
    )

    fun toDomain(dto: ApplicantCvDto): ApplicantCv = ApplicantCv(
        fileName = dto.file_name,
        sizeKb = dto.size_kb,
        active = dto.active
    )

    fun toDomain(dto: ApplicantEventDto): ApplicantEvent = ApplicantEvent(
        status = dto.status?.let { status(it) },
        atEpochMillis = Iso8601.parseMillis(dto.at)
    )

    fun ageDays(appliedAtMillis: Long, nowMillis: Long): Int =
        ((nowMillis - appliedAtMillis) / DAY_MILLIS).toInt().coerceAtLeast(0)

    fun status(value: String): ApplicantStatus = when (value) {
        "new" -> ApplicantStatus.NEW
        "review" -> ApplicantStatus.REVIEW
        "shortlisted" -> ApplicantStatus.SHORTLISTED
        "interview" -> ApplicantStatus.INTERVIEW
        "accepted" -> ApplicantStatus.ACCEPTED
        "rejected" -> ApplicantStatus.REJECTED
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromStatus(value: ApplicantStatus): String = when (value) {
        ApplicantStatus.NEW -> "new"
        ApplicantStatus.REVIEW -> "review"
        ApplicantStatus.SHORTLISTED -> "shortlisted"
        ApplicantStatus.INTERVIEW -> "interview"
        ApplicantStatus.ACCEPTED -> "accepted"
        ApplicantStatus.REJECTED -> "rejected"
    }
}
