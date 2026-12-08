package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel

/**
 * الحوارات اللي التصميم مبيعرضهاش.
 *
 * الإطارات ٢٨–٣٣ فيها الأزرار (إضافة مهارة، إضافة وظيفة حالية، إضافة مشروع،
 * تغيير الحالة والموقع) لكن مفيش فيها شاشة إدخال لأي واحدة منهم. الحوارات دي
 * هي البديل الوظيفي: نفس عناصر التصميم (حقل `.inp` وشرائح `.chip` وأزرار
 * `.btn`)، وكلها بتحقّق قبل ما تبعت الأمر.
 */

/** وصف حقل في [ProfileFormDialog]. */
data class ProfileFormField(
    val label: String,
    val initial: String = "",
    val numeric: Boolean = false,
    val optional: Boolean = false
)

/**
 * حوار حقول بسيط (١–٣ حقول) — مستخدم في الموقع والوظيفة الحالية والإنجاز.
 *
 * التحقق محلي: الحقل الإلزامي الفاضي بيمنع التأكيد ويظهر تحته "الحقل مطلوب"،
 * والحقل الرقمي لازم يبقى سنة بين ١٩٥٠ و٢١٠٠.
 */
@Composable
fun ProfileFormDialog(
    title: String,
    fields: List<ProfileFormField>,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val palette = LocalAppPalette.current
    var values by remember(fields) { mutableStateOf(fields.map { it.initial }) }
    var missingIndex by remember { mutableStateOf(-1) }
    var badYearIndex by remember { mutableStateOf(-1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                fields.forEachIndexed { index, field ->
                    AppTextField(
                        value = values[index],
                        onValueChange = { next ->
                            values = values.toMutableList().also { it[index] = next }
                            if (missingIndex == index) missingIndex = -1
                            if (badYearIndex == index) badYearIndex = -1
                        },
                        label = field.label,
                        optionalLabel = if (field.optional) {
                            appString(R.string.pf_optional)
                        } else {
                            null
                        },
                        errorMessage = when (index) {
                            missingIndex -> appString(R.string.pf_required)
                            badYearIndex -> appString(R.string.pf_year_invalid)
                            else -> null
                        },
                        keyboardOptions = if (field.numeric) {
                            KeyboardOptions(keyboardType = KeyboardType.Number)
                        } else {
                            KeyboardOptions.Default
                        },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    missingIndex = fields.indices.firstOrNull { index ->
                        !fields[index].optional && values[index].isBlank()
                    } ?: -1
                    badYearIndex = fields.indices.firstOrNull { index ->
                        fields[index].numeric &&
                            values[index].isNotBlank() &&
                            values[index].toIntOrNull() !in 1950..2100
                    } ?: -1

                    if (missingIndex < 0 && badYearIndex < 0) {
                        onConfirm(values.map { it.trim() })
                    }
                }
            ) {
                Text(
                    text = confirmLabel,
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

/** حوار اختيار من قائمة (الحالة الوظيفية، مستوى المهارة). */
@Composable
fun ProfileChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column {
                options.forEachIndexed { index, option ->
                    TextButton(
                        onClick = { onSelect(index) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = if (index == selectedIndex) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            ),
                            color = if (index == selectedIndex) {
                                palette.primary
                            } else {
                                palette.ink
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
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

/**
 * حوار المهارة (إضافة/تعديل): الاسم، المستوى كشرائح، وسنوات الخبرة.
 *
 * الحقول متحكَّم فيها من الـ ViewModel ([name], [level], [years]) عشان التحقق
 * يبقى في مكان واحد، والحوار نفسه بيعرض بس.
 */
@Composable
fun SkillEditorDialog(
    title: String,
    name: String,
    level: SkillLevel,
    years: String,
    nameError: Boolean,
    yearsError: Boolean,
    confirmLabel: String,
    onNameChange: (String) -> Unit,
    onLevelChange: (SkillLevel) -> Unit,
    onYearsChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AppTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = appString(R.string.skills_name),
                    errorMessage = if (nameError) appString(R.string.pf_required) else null,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = appString(R.string.skills_level),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkillLevel.entries.forEach { candidate ->
                        // الشريحة نفسها ٣٦dp، ومساحة اللمس ٤٨dp حوالينها.
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = { onLevelChange(candidate) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppChip(
                                text = skillLevelLabel(candidate),
                                active = candidate == level
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                AppTextField(
                    value = years,
                    onValueChange = onYearsChange,
                    label = appString(R.string.skills_years),
                    errorMessage = if (yearsError) {
                        appString(R.string.pf_year_invalid)
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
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

/** تأكيد حذف — الحذف إجراء تدميري، فبيسأل قبل ما ينفّذ. */
@Composable
fun ProfileConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                ),
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.error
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

/** حوار معلومات للقراءة فقط (تفاصيل إنجاز، أو أي كارت مش ليه شاشة). */
@Composable
fun ProfileInfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                ),
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.pf_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.primary
                )
            }
        }
    )
}
