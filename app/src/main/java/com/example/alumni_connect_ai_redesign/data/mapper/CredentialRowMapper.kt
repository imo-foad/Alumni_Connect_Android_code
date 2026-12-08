package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course

/**
 * صفوف `certifications` و`courses` (الإطار ٣٣).
 *
 * التاريخ في الجدولين `date`، والشاشة بتعرض السنة بس، فبناخد أول أربع حروف.
 * الصف اللي مالوش عنوان بيتخطى لأنه مش صالح للعرض.
 */
object CredentialRowMapper {

    const val CERT_SELECT = "id,title,issuer,issue_date"
    const val COURSE_SELECT = "id,title,provider,completion_date,duration"

    fun certification(row: Map<String, Any?>): Certification? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Certification(
            id = id,
            title = title,
            issuer = AppRows.text(row, "issuer") ?: "",
            year = year(AppRows.text(row, "issue_date"))
        )
    }

    fun course(row: Map<String, Any?>): Course? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Course(
            id = id,
            title = title,
            provider = AppRows.text(row, "provider") ?: "",
            year = year(AppRows.text(row, "completion_date")),
            duration = AppRows.text(row, "duration") ?: ""
        )
    }

    /** "2024-05-01" → 2024، وأي شكل تاني → null. */
    private fun year(date: String?): Int? =
        date?.take(4)?.takeIf { it.length == 4 }?.toIntOrNull()
}
