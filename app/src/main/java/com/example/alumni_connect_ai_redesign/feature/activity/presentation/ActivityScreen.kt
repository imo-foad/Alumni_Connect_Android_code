package com.example.alumni_connect_ai_redesign.feature.activity.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ActivityList

/**
 * شاشة ١٤ — نشاطي: طلباتي / تسجيلاتي / المحفوظة.
 *
 * التحميل واحد والتلات تبويبات بتقرأ من نفس [ActivityUiState.feed]. سطور
 * "طلباتي" بتفتح تفاصيل الطلب (١٣)، وسطور "تسجيلاتي" بتفتح تسجيلي (١٧ و١٨).
 */
@Composable
fun ActivityScreenRoute(
    viewModel: ActivityViewModel,
    onBack: () -> Unit,
    onOpenApplication: (String) -> Unit,
    onOpenRegistration: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ActivityScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onListSelected = viewModel::onListSelected,
        onOpenApplication = onOpenApplication,
        onOpenRegistration = onOpenRegistration
    )
}

@Composable
fun ActivityScreen(
    state: ActivityUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onListSelected: (ActivityList) -> Unit,
    onOpenApplication: (String) -> Unit,
    onOpenRegistration: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.activity_title),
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

            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .screenBottomInset()
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
            ) {
                Text(
                    text = appString(R.string.activity_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.01).sp
                    ),
                    color = palette.ink,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                ActivityTabs(selected = state.selectedList, onSelect = onListSelected)

                Spacer(modifier = Modifier.height(12.dp))

                if (state.isEmpty) {
                    Text(
                        text = appString(R.string.activity_empty_body),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.card)
                            .padding(horizontal = 13.dp)
                    ) {
                        state.visible.forEachIndexed { index, record ->
                            // النوع مصرّح بيه صريح عشان لامبدا في فرع من when
                            // وnull في فرع تاني ما يبقاش فيها لبس في النوع.
                            val openRecord: (() -> Unit)? = when (state.selectedList) {
                                ActivityList.APPLICATIONS -> {
                                    { onOpenApplication(record.id) }
                                }

                                ActivityList.REGISTRATIONS -> {
                                    { onOpenRegistration(record.id) }
                                }

                                ActivityList.SAVED -> null
                            }

                            ActivityRow(
                                record = record,
                                showDivider = index != state.visible.lastIndex,
                                onClick = openRecord
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SeedNote()
            }
        }
    }
}

/**
 * لافتة `.banner.quiet` تحت الكارت: بتشرح إن السجلات الموسومة SEED_SAMPLE
 * بيانات عرض تاريخية.
 */
@Composable
private fun SeedNote() {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.primaryContainer)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.ic_alert),
            contentDescription = null,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(15.dp)
        )

        Text(
            text = appString(R.string.activity_seed_note_prefix) +
                " " + appString(R.string.activity_seed_tag) + " " +
                appString(R.string.activity_seed_note_suffix),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 18.sp,
                fontFamily = AppFontFamily.sans
            ),
            color = palette.inkSecondary
        )
    }
}
