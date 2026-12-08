package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError

/**
 * حوار تعديل اقتراح (جولة ٣٤).
 *
 * المهارة: شرائح المستوى. الخبرة: الشركة والمسمى وتاريخي البداية والنهاية وشريحة
 * "وظيفتي الحالية" (بتلغي حقل النهاية). الشهادة/الكورس: الاسم والجهة وتاريخ الإصدار
 * (الأخيران اختياريان). التصميم مفيهوش شاشة تعديل، فالحوار بيتبع نمط حوارات الملف
 * الشخصي، والتحقق بيظهر تحت كل حقل قبل الإرسال.
 */
@Composable
fun CvSuggestionEditorDialog(
    editor: CvEditorState,
    onEditorChange: (CvEditorState) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    val titleRes = when (editor.type) {
        CvSuggestionType.SKILL -> R.string.cvs_editor_title_skill
        CvSuggestionType.EXPERIENCE -> R.string.cvs_editor_title_experience
        CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> R.string.cvs_editor_title_credential
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(titleRes),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when (editor.type) {
                    CvSuggestionType.SKILL -> CvSkillLevelEditor(editor, onEditorChange)
                    CvSuggestionType.EXPERIENCE -> CvExperienceEditor(editor, onEditorChange)
                    CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE ->
                        CvCredentialEditor(editor, onEditorChange)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !editor.isSaving) {
                Text(
                    text = appString(R.string.pf_dialog_save),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.pf_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.inkSecondary
                )
            }
        }
    )
}

/** نص خطأ حقل من مجموعة الأخطاء الظاهرة: ناقص / تاريخ غلط / نهاية قبل بداية. */
@Composable
private fun cvFieldErrorText(errors: Set<CvFieldError>, vararg codes: CvFieldError): String? {
    val hit = codes.firstOrNull { it in errors } ?: return null
    return when (hit) {
        CvFieldError.END_BEFORE_START -> appString(R.string.cv_err_date_range)
        CvFieldError.START_INVALID, CvFieldError.END_INVALID, CvFieldError.ISSUE_DATE_INVALID ->
            appString(R.string.cvs_err_date)
        else -> appString(R.string.pf_required)
    }
}

@Composable
private fun CvSkillLevelEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    Text(
        text = appString(R.string.skills_level),
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = LocalAppPalette.current.inkSecondary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SkillLevel.entries.forEach { candidate ->
            // الشريحة ٣٦dp، ومساحة اللمس ٤٨dp حوالينها.
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { onEditorChange(editor.copy(level = candidate)) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppChip(
                    text = appString(cvSkillLevelLabelRes(candidate)),
                    active = candidate == editor.level,
                    showCheck = candidate == editor.level
                )
            }
        }
    }
}

@Composable
private fun CvExperienceEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    AppTextField(
        value = editor.company,
        onValueChange = { onEditorChange(editor.copy(company = it)) },
        label = appString(R.string.cvs_field_company),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.COMPANY_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.title,
        onValueChange = { onEditorChange(editor.copy(title = it)) },
        label = appString(R.string.cvs_field_job_title),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.TITLE_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.startDate,
        onValueChange = { onEditorChange(editor.copy(startDate = it)) },
        label = appString(R.string.cvs_field_start),
        placeholder = appString(R.string.cvs_date_hint),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.START_REQUIRED, CvFieldError.START_INVALID),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    // شريحة "وظيفتي الحالية" بمساحة لمس ٤٨dp — بتخفي حقل تاريخ النهاية.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clickable(
                role = Role.Checkbox,
                onClick = { onEditorChange(editor.copy(isCurrent = !editor.isCurrent)) }
            )
            .padding(bottom = 12.dp)
    ) {
        AppChip(
            text = appString(R.string.cvs_field_current),
            active = editor.isCurrent,
            showCheck = editor.isCurrent
        )
    }
    if (!editor.isCurrent) {
        AppTextField(
            value = editor.endDate,
            onValueChange = { onEditorChange(editor.copy(endDate = it)) },
            label = appString(R.string.cvs_field_end),
            placeholder = appString(R.string.cvs_date_hint),
            errorMessage = cvFieldErrorText(
                editor.errors,
                CvFieldError.END_REQUIRED,
                CvFieldError.END_INVALID,
                CvFieldError.END_BEFORE_START
            )
        )
    }
}

@Composable
private fun CvCredentialEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    AppTextField(
        value = editor.title,
        onValueChange = { onEditorChange(editor.copy(title = it)) },
        label = appString(R.string.cvs_field_cert_title),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.TITLE_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.issuer,
        onValueChange = { onEditorChange(editor.copy(issuer = it)) },
        label = appString(R.string.cvs_field_issuer),
        optionalLabel = appString(R.string.pf_optional),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.issueDate,
        onValueChange = { onEditorChange(editor.copy(issueDate = it)) },
        label = appString(R.string.cvs_field_issue_date),
        optionalLabel = appString(R.string.pf_optional),
        placeholder = appString(R.string.cvs_date_hint),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.ISSUE_DATE_INVALID)
    )
}
