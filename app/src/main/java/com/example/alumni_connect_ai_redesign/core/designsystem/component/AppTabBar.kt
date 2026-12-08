package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString

/**
 * تبويبات الطالب في أسفل الشاشة — الترتيب والأيقونات والنصوص من مستند
 * التصميم نفسه (`NAVS.student`).
 *
 * التصميم بيعرّف أربع مجموعات تبويبات (طالب/شركة/شركة بثلاثة/إدارة)؛ دي
 * مجموعة الطالب، وبتتوسّع بإضافة قيم هنا لو احتجنا الباقي.
 */
enum class AppTab(
    @DrawableRes val icon: Int,
    @StringRes val label: Int
) {
    HOME(R.drawable.ic_home, R.string.tab_home),
    OPPORTUNITIES(R.drawable.ic_brief, R.string.tab_opportunities),
    COMMUNITY(R.drawable.ic_users, R.string.tab_community),
    RECOMMENDATIONS(R.drawable.ic_spark, R.string.tab_recommendations),
    PROFILE(R.drawable.ic_user, R.string.tab_profile)
}

/**
 * شريط التبويبات (`.tabbar`): حد علوي `--line`، حشو ٩dp فوق و٤dp جانبياً،
 * وكل تبويب أيقونة ٢١dp ونص ٩.٥dp. التبويب النشط نصه غامق بوزن ٦٠٠ وعليه
 * شرطة ٢٢×٢.٥dp بلون `--blue` عند الحد العلوي.
 */
@Composable
fun AppTabBar(
    active: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.card)
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp, start = 4.dp, end = 4.dp)
                .navigationBarsPadding()
        ) {
            AppTab.values().forEach { tab ->
                AppTabItem(
                    icon = tab.icon,
                    label = tab.label,
                    selected = tab == active,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * نفس الشريط لمجموعات تبويبات الأدوار الأخرى (شركة، إدارة).
 *
 * الشكل واحد؛ اللي بيتغيّر القائمة بس، وكل قائمة في ملف [RoleTabs] لوحده.
 */
@Composable
fun <T : RoleTab> RoleTabBar(
    tabs: List<T>,
    active: T,
    onTabSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.card)
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp, start = 4.dp, end = 4.dp)
                .navigationBarsPadding()
        ) {
            tabs.forEach { tab ->
                AppTabItem(
                    icon = tab.icon,
                    label = tab.label,
                    selected = tab == active,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AppTabItem(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Tab, onClick = onClick)
                .padding(bottom = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = if (selected) palette.ink else palette.inkTertiary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = appString(label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) palette.ink else palette.inkTertiary
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-9).dp)
                    .width(22.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.primary)
            )
        }
    }
}
