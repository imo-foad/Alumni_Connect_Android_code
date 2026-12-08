package com.example.alumni_connect_ai_redesign.feature.apply.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppRadioIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind

/**
 * كارت ملخص الفرصة في أعلى شاشة التقديم: خلفية `--paper` وحشو ١١/١٢،
 * المسمى ١٢.٥dp/٦٠٠، تحته الجهة والنوع ١٠.٥dp بلون `--ink-3`، وكود المرجع
 * على الطرف التاني بخط mono ١٠dp.
 */
@Composable
internal fun ApplySummaryCard(
    target: ApplicationTarget,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
            Text(
                text = target.organizationName + " · " + kindLabel(target.kind),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = target.referenceCode,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontFamily = AppFontFamily.mono
            ),
            color = palette.inkTertiary
        )
    }
}

/** عنوان قسم بلافتة صغيرة وخط فاصل (`OPTIONAL` في الإطار ١٢). */
@Composable
internal fun ApplySectionHeader(
    title: String,
    badge: String?,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.inkSecondary
        )
        if (badge != null) {
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFamily = AppFontFamily.mono
                ),
                color = palette.inkQuaternary
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(palette.line)
        )
    }
}

/**
 * سطر سيرة ذاتية قابل للاختيار: دايرة اختيار، أيقونة مستند، الاسم والحجم،
 * وشارة "نشطة" للسيرة النشطة. المختارة بحد `--ink` زي المستند.
 */
@Composable
internal fun ApplyCvOption(
    document: CvDocument,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
            .border(
                width = 1.dp,
                color = if (selected) palette.ink else palette.line,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppRadioIndicator(selected = selected)

        Image(
            painter = painterResource(id = R.drawable.ic_doc),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = document.fileName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (selected) palette.ink else palette.inkSecondary
            )
            Text(
                text = cvMeta(document),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }

        AppStatusPill(
            text = if (document.isActive) appString(R.string.cv_active) else appString(R.string.cv_inactive),
            tone = if (document.isActive) AppPillTone.OK else AppPillTone.NEUTRAL
        )
    }
}

/** "رُفعت 20 نوفمبر · 214 كيلوبايت" أو "رُفعت 12 نوفمبر · لم تُحلَّل". */
@Composable
internal fun cvMeta(document: CvDocument): String {
    val date = ArabicDates.latinDate(document.uploadedAtEpochMillis)
    return if (document.isParsed) {
        appString(R.string.apply_cv_meta_parsed, date, document.sizeKb)
    } else {
        appString(R.string.apply_cv_meta_unparsed, date)
    }
}

@Composable
private fun kindLabel(kind: OpportunityKind): String = appString(kind.labelRes())

/**
 * اسم نوع الفرصة كمفتاح نص — مصدر واحد للاسم في الكارت وفي أي مكان تاني.
 */
internal fun OpportunityKind.labelRes(): Int = when (this) {
    OpportunityKind.JOB -> R.string.opp_kind_job
    OpportunityKind.INTERNSHIP -> R.string.opp_kind_internship
    OpportunityKind.PROGRAM -> R.string.opp_kind_program
}

/**
 * عنوان شاشة التقديم حسب نوع الفرصة.
 *
 * التصميم (إطار ١٢) بيعرض "التقديم على الوظيفة" لأن مثاله وظيفة، فالعنوان
 * كان ثابت على الوظيفة مهما كان النوع. القاعدة هنا: كل نوع له عنوانه، وأي
 * نوع جديد بيتضاف في `when` دي وفي ملفات النصوص بس.
 */
internal fun OpportunityKind.applyTitleRes(): Int = when (this) {
    OpportunityKind.JOB -> R.string.apply_title_job
    OpportunityKind.INTERNSHIP -> R.string.apply_title_internship
    OpportunityKind.PROGRAM -> R.string.apply_title_program
}
