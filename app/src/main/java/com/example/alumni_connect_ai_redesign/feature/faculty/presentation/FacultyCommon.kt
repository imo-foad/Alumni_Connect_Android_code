package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle

/** صف تسمية/قيمة في كارت السجل الأكاديمي (`.lrow` بتسمية `.s` فوق القيمة `.t`). */
data class FacultyValue(val label: String, val value: String)

/** صف وصول في كارت "الوصول" (مربع أيقونة + عنوان + وصف + سهم). */
data class FacultyAccess(
    @DrawableRes val icon: Int,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)

/**
 * الكارت المشترك في حزمة هيئة التدريس: خلفية بيضاء، حد ١dp، حواف ١٤dp،
 * وحشو أفقي ١٣dp عشان الصفوف تفضل زي `.lrow` في التصميم.
 */
@Composable
fun FacultyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(palette.card, shape)
        .border(width = 1.dp, color = palette.line, shape = shape)

    Column(
        modifier = if (onClick != null) {
            base.clickable(role = Role.Button, onClick = onClick)
        } else {
            base
        }.padding(horizontal = 13.dp),
        content = content
    )
}

/** كارت صفوف القراءة: التسمية الصغيرة فوق القيمة، وفاصل خفيف بين الصفوف. */
@Composable
fun FacultyValueCard(
    rows: List<FacultyValue>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalAppPalette.current

    FacultyCard(modifier = modifier, onClick = onClick) {
        rows.forEachIndexed { index, row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = row.label,
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
                Text(
                    text = row.value,
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
            }
        }
    }
}

/** كارت "الوصول": صفوف بمربع أيقونة ٣٦dp وسهم في الطرف. */
@Composable
fun FacultyAccessCard(
    rows: List<FacultyAccess>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    FacultyCard(modifier = modifier) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = row.onClick)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.card)
                        .border(
                            width = 1.dp,
                            color = palette.line,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(row.icon),
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        fontSize = 13.5.sp,
                        lineHeight = 18.9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink
                    )
                    Text(
                        text = row.subtitle,
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp,
                        color = palette.inkTertiary
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(AppDimens.chevronSize)
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
            }
        }
    }
}

/** اسم اللقب الأكاديمي للعرض — مصدر واحد لكل شاشات هيئة التدريس. */
@Composable
fun AcademicTitle.label(): String = appString(
    when (this) {
        AcademicTitle.PROFESSOR -> R.string.fac_title_professor
        AcademicTitle.ASSOCIATE_PROFESSOR -> R.string.fac_title_associate
        AcademicTitle.ASSISTANT_PROFESSOR -> R.string.fac_title_assistant
        AcademicTitle.LECTURER -> R.string.fac_title_lecturer
        AcademicTitle.ASSISTANT_LECTURER -> R.string.fac_title_assistant_lecturer
        AcademicTitle.TEACHING_ASSISTANT -> R.string.fac_title_teaching_assistant
    }
)
