package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Project

/**
 * صفوف `projects`: العنوان إلزامي في الجدول، والوصف والرابط ممكن يكونوا
 * فاضيين. الصف اللي مالوش عنوان بيتخطى لأنه مش صالح للعرض.
 */
object ProjectRowMapper {

    const val PROJECT_SELECT = "id,title,description,reference_url"

    fun project(row: Map<String, Any?>): Project? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Project(
            id = id,
            title = title,
            description = AppRows.text(row, "description") ?: "",
            referenceUrl = AppRows.text(row, "reference_url") ?: ""
        )
    }
}
