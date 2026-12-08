package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.compose.runtime.Composable
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * نصوص الحالات في شاشات الملف الشخصي.
 *
 * الحالة نفسها نوع دومين (بدون نص)، والترجمة هنا عشان المستودع والـ ViewModel
 * ما يعرفوش أي لغة.
 */
@Composable
fun employmentStatusLabel(status: EmploymentStatus): String = when (status) {
    EmploymentStatus.SEEKING -> appString(R.string.prof_employment_seeking)
    EmploymentStatus.EMPLOYED -> appString(R.string.prof_employment_employed)
    EmploymentStatus.STUDENT -> appString(R.string.prof_employment_student)
}

@Composable
fun workModeLabel(mode: WorkMode): String = when (mode) {
    WorkMode.ONSITE -> appString(R.string.prof_mode_onsite)
    WorkMode.HYBRID -> appString(R.string.prof_mode_hybrid)
    WorkMode.REMOTE -> appString(R.string.prof_mode_remote)
}

@Composable
fun skillLevelLabel(level: SkillLevel): String = when (level) {
    SkillLevel.BEGINNER -> appString(R.string.skills_level_beginner)
    SkillLevel.INTERMEDIATE -> appString(R.string.skills_level_intermediate)
    SkillLevel.ADVANCED -> appString(R.string.skills_level_advanced)
}
