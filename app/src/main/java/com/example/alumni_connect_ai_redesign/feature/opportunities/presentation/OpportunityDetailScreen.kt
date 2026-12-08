package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.DocumentRequirement
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus

/** الهامش الجانبي في `.bd` — ٢٠dp. */
private val DetailGutter = 20.dp

/** مسار شاشة تفاصيل الفرصة. */
@Composable
fun OpportunityDetailScreenRoute(
    viewModel: OpportunityDetailViewModel,
    onBack: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    OpportunityDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onToggleSaved = viewModel::toggleSaved,
        onApply = onApply,
        modifier = modifier
    )
}

/**
 * تفاصيل الفرصة (الإطار ١١): جهة النشر وتوثيقها، العنوان، شرائح النوع
 * والمكان والدوام، لافتة الأهلية، بطاقة الموعد والمستندات، المهارات،
 * والوصف — وشريط سفلي ثابت فيه الحفظ و"تقدّم الآن".
 */
@Composable
fun OpportunityDetailScreen(
    state: OpportunityDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleSaved: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val detail = state.detail
    val error = state.error
    val isOpen = detail?.opportunity?.status == OpportunityStatus.OPEN

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
            .statusBarsPadding()
    ) {
        AppTopBar(
            title = appString(R.string.opp_detail_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back),
            trailing = {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleSaved),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_book),
                        contentDescription = appString(
                            if (detail?.opportunity?.isSaved == true) {
                                R.string.opp_unsave_description
                            } else {
                                R.string.opp_save_description
                            }
                        ),
                        tint = if (detail?.opportunity?.isSaved == true) {
                            AppTokens.Brass
                        } else {
                            palette.ink
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DetailGutter)
        ) {
            when {
                state.isLoading -> DetailLoading()

                error != null -> DetailError(
                    text = appString(error.messageRes()),
                    onRetry = onRetry
                )

                detail != null -> DetailContent(detail = detail)
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        if (detail != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = palette.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpportunityIconButton(
                        icon = R.drawable.ic_book,
                        description = appString(R.string.opp_save_description),
                        tint = if (detail.opportunity.isSaved) AppTokens.Brass else palette.ink,
                        onClick = onToggleSaved
                    )
                    OpportunityPrimaryButton(
                        text = appString(
                            if (isOpen) R.string.opp_apply else R.string.opp_apply_closed
                        ),
                        enabled = isOpen,
                        onClick = onApply,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** جسم التفاصيل بعد التحميل. */
@Composable
private fun DetailContent(detail: OpportunityDetail) {
    val palette = LocalAppPalette.current
    val opportunity = detail.opportunity
    val isOpen = opportunity.status == OpportunityStatus.OPEN

    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppAvatar(
            initial = opportunity.organizationInitial,
            size = 44.dp,
            shape = AppAvatarShape.SQUARE,
            background = opportunity.organizationTint?.let { Color(it) }
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = opportunity.organizationName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
            if (opportunity.organizationVerified) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_shield),
                        contentDescription = null,
                        tint = palette.inkTertiary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = appString(R.string.opp_org_verified),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = palette.inkTertiary
                    )
                }
            }
        }
    }

    Text(
        text = opportunity.title,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.23).sp
        ),
        color = palette.ink,
        modifier = Modifier.padding(top = 14.dp)
    )

    Row(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppChip(text = kindLabel(opportunity.kind))
        AppChip(text = opportunity.location)
        AppChip(text = employmentLabel(opportunity.employmentType))
    }

    if (isOpen) {
        Spacer(modifier = Modifier.height(14.dp))
        EligibilityBanner(
            headline = appString(
                if (detail.eligibility.isEligible) {
                    R.string.opp_eligible_headline
                } else {
                    R.string.opp_ineligible_headline
                }
            ),
            body = appString(
                if (detail.eligibility.hasActiveCv) {
                    R.string.opp_eligible_detail
                } else {
                    R.string.opp_ineligible_detail
                }
            )
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    DetailInfoCard(detail = detail)

    if (detail.skills.isNotEmpty()) {
        AppSectionLabel(text = appString(R.string.opp_skills_label))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            detail.skills.forEach { skill ->
                AppChip(text = skill.name, active = skill.matched)
            }
        }
    }

    if (detail.description.isNotBlank()) {
        AppSectionLabel(text = appString(R.string.opp_description_label))
        Text(
            text = detail.description,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 22.5.sp
            ),
            color = palette.inkSecondary
        )
    }
}

/**
 * بطاقة الموعد والمستندات: صف الموعد النهائي (بخط ثابت) وصفوف المستندات،
 * والشارة على الشمال في كل صف.
 */
@Composable
private fun DetailInfoCard(detail: OpportunityDetail) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    val opportunity = detail.opportunity
    val isOpen = opportunity.status == OpportunityStatus.OPEN
    val daysLeft = ArabicDates.daysUntil(opportunity.deadlineEpochMillis)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 14.dp)
    ) {
        DetailInfoRow(
            label = appString(R.string.opp_deadline_label),
            value = ArabicDates.deadlineFull(opportunity.deadlineEpochMillis),
            valueMonospace = true,
            pillText = if (isOpen) {
                daysLeftText(daysLeft)
            } else {
                appString(R.string.opp_days_left_expired)
            },
            pillTone = if (isOpen) AppPillTone.OK else AppPillTone.BAD,
            showDivider = detail.documents.isNotEmpty()
        )

        detail.documents.forEachIndexed { index, document ->
            DetailInfoRow(
                label = appString(R.string.opp_documents_label),
                value = documentLabel(document),
                valueMonospace = false,
                pillText = if (document.isMandatory) {
                    appString(R.string.opp_doc_mandatory)
                } else {
                    null
                },
                pillTone = AppPillTone.NEUTRAL,
                showDivider = index != detail.documents.lastIndex
            )
        }
    }
}

/** صف واحد في بطاقة التفاصيل: تسمية صغيرة فوق، قيمة تحتها، وشارة على الطرف. */
@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueMonospace: Boolean,
    pillText: String?,
    pillTone: AppPillTone,
    showDivider: Boolean
) {
    val palette = LocalAppPalette.current

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.inkTertiary
                )
                Text(
                    text = value,
                    style = if (valueMonospace) {
                        MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            letterSpacing = 0.4.sp
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    color = palette.ink
                )
            }

            if (pillText != null) {
                Spacer(modifier = Modifier.width(10.dp))
                AppStatusPill(text = pillText, tone = pillTone)
            }
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
        }
    }
}

/** لافتة الأهلية الزرقاء (`.banner`) — عنوان غامق وسطر توضيحي. */
@Composable
private fun EligibilityBanner(headline: String, body: String) {
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppTokens.BlueBg)
            .border(1.dp, AppTokens.BannerBorder, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Box(modifier = Modifier.padding(top = 1.dp)) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = null,
                tint = AppTokens.BannerInk,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Column {
            Text(
                text = headline,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.4.sp
                ),
                color = AppTokens.BannerInk
            )
            Text(
                text = body,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 18.4.sp
                ),
                color = AppTokens.BannerInk
            )
        }
    }
}

/** نص نوع الفرصة. */
@Composable
private fun kindLabel(kind: OpportunityKind): String = appString(
    when (kind) {
        OpportunityKind.JOB -> R.string.opp_kind_job
        OpportunityKind.INTERNSHIP -> R.string.opp_kind_internship
        OpportunityKind.PROGRAM -> R.string.opp_kind_program
    }
)

/** نص نظام العمل. */
@Composable
private fun employmentLabel(type: EmploymentType): String = appString(
    when (type) {
        EmploymentType.FULL_TIME -> R.string.opp_employment_full_time
        EmploymentType.PART_TIME -> R.string.opp_employment_part_time
        EmploymentType.FLEXIBLE -> R.string.opp_employment_flexible
    }
)

/** نص المستند المطلوب. */
@Composable
private fun documentLabel(document: DocumentRequirement): String =
    appString(R.string.opp_doc_active_cv)

/** حالة التحميل. */
@Composable
private fun DetailLoading() {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = palette.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** حالة الخطأ مع إعادة المحاولة. */
@Composable
private fun DetailError(text: String, onRetry: () -> Unit) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = palette.inkSecondary
        )
        TextButton(onClick = onRetry) {
            Text(
                text = appString(R.string.home_retry),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primary
            )
        }
    }
}
