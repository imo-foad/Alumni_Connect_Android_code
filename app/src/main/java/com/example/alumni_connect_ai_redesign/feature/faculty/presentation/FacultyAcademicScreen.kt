package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile

/**
 * السجل الأكاديمي لعضو هيئة التدريس — شاشة مش في التصميم.
 *
 * التصميم بيعرض ثلاثة صفوف في لوحة الهيئة (٣٨)؛ الشاشة دي بتعرض السجل كامل
 * بنفس لغة ٣٤ (صفوف قراءة + تلميح بيانات تجريبية) من غير أي عنصر جديد.
 */
@Composable
fun FacultyAcademicScreenRoute(
    viewModel: FacultyAcademicViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FacultyAcademicScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry
    )
}

@Composable
fun FacultyAcademicScreen(
    state: FacultyAcademicUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val profile = state.profile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.fac_section_record),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
        )

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            profile != null -> FacultyAcademicContent(profile = profile)

            else -> Box(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnScope.FacultyAcademicContent(profile: FacultyProfile) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                top = AppSpacing.sm,
                bottom = AppSpacing.lg
            )
    ) {
        FacultyValueCard(
            rows = listOf(
                FacultyValue(
                    label = appString(R.string.fac_label_department),
                    value = profile.department
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_specialization),
                    value = profile.specialization
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_title),
                    value = profile.academicTitle.label()
                ),
                // الكلية والدرجة وسنة التعيين مش متخزنة في سجل الهيئة في الباك إند،
                // فبتظهر شرطة بدل ما تفضل الخانة فاضية.
                FacultyValue(
                    label = appString(R.string.fac_label_college),
                    value = profile.college.ifBlank { "—" }
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_degree),
                    value = profile.degree.ifBlank { "—" }
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_hired),
                    value = if (profile.hiredYear > 0) profile.hiredYear.toString() else "—"
                )
            )
        )

        Text(
            text = appString(R.string.fac_record_hint),
            fontSize = 10.5.sp,
            lineHeight = 16.8.sp,
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
