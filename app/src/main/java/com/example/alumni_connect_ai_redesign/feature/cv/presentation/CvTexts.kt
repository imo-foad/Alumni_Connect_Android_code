package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvParseState
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel

/** نصوص حزمة السيرة — الدومين مفيهوش نصوص. */

/** شارة حالة الملف (نشطة / لم تُحلَّل). */
@StringRes
fun CvFileStatus.labelRes(): Int = when (this) {
    CvFileStatus.ACTIVE -> R.string.cv_status_active
    CvFileStatus.UNPARSED -> R.string.cv_status_unparsed
}

/** نغمة الشارة: أخضر للنشط، محايد لغير المحلَّل زي المستند. */
fun CvFileStatus.tone(): AppPillTone = when (this) {
    CvFileStatus.ACTIVE -> AppPillTone.OK
    CvFileStatus.UNPARSED -> AppPillTone.NEUTRAL
}

/** Pill of one file row: the server parse state wins while processing or failed. */
@StringRes
fun CvFile.pillLabelRes(): Int = when (parseState) {
    CvParseState.PROCESSING -> R.string.cv_status_processing
    CvParseState.FAILED -> R.string.cv_status_failed
    else -> status.labelRes()
}

fun CvFile.pillTone(): AppPillTone = when (parseState) {
    CvParseState.PROCESSING -> AppPillTone.INFO
    CvParseState.FAILED -> AppPillTone.BAD
    else -> status.tone()
}

/** Message for a server or local CV code (parse-cv, review_cv_suggestions, upload checks), or null. */
@StringRes
fun cvCodeRes(code: String?): Int? = when (code) {
    "CV_NO_TEXT_FOUND" -> R.string.cv_err_no_text
    "CV_TOO_MANY_PAGES" -> R.string.cv_err_too_many_pages
    "CV_INVALID_FILE" -> R.string.cv_err_invalid_file
    "CV_FILE_TYPE_MISMATCH" -> R.string.cv_err_type_mismatch
    "CV_SIZE_MISMATCH" -> R.string.cv_err_invalid_file
    "CV_DOCUMENT_TOO_LARGE", "cv_too_large" -> R.string.cv_err_too_large
    "CV_DOWNLOAD_FAILED" -> R.string.cv_err_download
    "CV_ALREADY_PROCESSING" -> R.string.cv_err_processing
    "CV_EXPERIENCE_NEEDS_REVIEW" -> R.string.cv_err_experience_review
    "CURRENT_JOB_CONFLICT" -> R.string.cv_err_current_job
    "INVALID_CV_DATE_RANGE" -> R.string.cv_err_date_range
    "CV_CREDENTIAL_NEEDS_REVIEW" -> R.string.cv_err_credential_review
    "CV_PROCESSING_FAILED", "CV_FINALIZATION_FAILED" -> R.string.cv_err_parse_failed
    "cv_file_unreadable" -> R.string.cv_err_unreadable
    "cv_file_type" -> R.string.cv_err_file_type
    "cv_file_unavailable" -> R.string.cv_err_unavailable
    "cv_fields_invalid" -> R.string.cv_err_fields_invalid
    else -> null
}

/** Like [messageRes] but with the CV-specific wording when the backend sent a CV code. */
@StringRes
fun AppError.cvMessageRes(): Int = when (this) {
    is AppError.Validation -> cvCodeRes(code) ?: messageRes()
    is AppError.Conflict -> cvCodeRes(code) ?: messageRes()
    is AppError.NotFound -> cvCodeRes(code) ?: messageRes()
    else -> messageRes()
}

/** اسم تبويب نوع الاقتراح. */
@StringRes
fun CvSuggestionType.tabLabelRes(): Int = when (this) {
    CvSuggestionType.SKILL -> R.string.cvs_tab_skills
    CvSuggestionType.EXPERIENCE -> R.string.cvs_tab_experience
    CvSuggestionType.CERTIFICATION -> R.string.cvs_tab_certifications
    CvSuggestionType.COURSE -> R.string.cvs_tab_courses
}

/** التصنيف اللي بيتكتب بخط mono تحت عنوان الاقتراح لما مفيش تفصيل. */
@StringRes
fun CvSuggestionType.monoLabelRes(): Int = when (this) {
    CvSuggestionType.SKILL -> R.string.cvs_type_skill
    CvSuggestionType.EXPERIENCE -> R.string.cvs_type_experience
    CvSuggestionType.CERTIFICATION -> R.string.cvs_type_certification
    CvSuggestionType.COURSE -> R.string.cvs_type_course
}

/** اسم مستوى المهارة — بنعيد استخدام نصوص شاشة المهارات من غير ما نستورد من feature تانية. */
@StringRes
fun cvSkillLevelLabelRes(level: SkillLevel): Int = when (level) {
    SkillLevel.BEGINNER -> R.string.skills_level_beginner
    SkillLevel.INTERMEDIATE -> R.string.skills_level_intermediate
    SkillLevel.ADVANCED -> R.string.skills_level_advanced
}
