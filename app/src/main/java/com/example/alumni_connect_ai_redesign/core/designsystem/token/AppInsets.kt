package com.example.alumni_connect_ai_redesign.core.designsystem.token

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * مساحات النظام — مصدر واحد بدل ما كل شاشة تفتكرها أو تنساها.
 *
 * التطبيق بيستخدم `enableEdgeToEdge` في [com.example.alumni_connect_ai_redesign.MainActivity]،
 * يعني النافذة بتمتد ورا شريط الحالة وشريط التنقّل، وكل شاشة مسؤولة عن
 * مساحاتها بنفسها. أي شاشة جديدة لازم تاخد [screenTopInset] على الجذر
 * و[screenBottomInset] على آخر عنصر أو شريط الإجراءات.
 *
 * الدالتين `@Composable` لأن `WindowInsets.statusBars` و`navigationBars` و`ime`
 * في Compose دوال قراءة محتاجة composition (بتقرا من WindowInsetsHolder)؛
 * عشان كده بيتنادوا جوه جسم أي composable، زي أي موديفاير تاني.
 */

/**
 * حشو علوي بمقدار شريط الحالة بس.
 *
 * بيتحط على جذر الشاشة قبل شريط العنوان، عشان شريط العنوان يبدأ تحت شريط
 * الحالة وأيقونات الوقت والشبكة تفضل ظاهرة فوقه.
 */
@Composable
fun Modifier.screenTopInset(): Modifier =
    windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))

/**
 * حشو سفلي = شريط التنقّل أو الكيبورد، أيهما أكبر (مش مجموعهما).
 *
 * بنستخدم اتحاد المساحتين ([union]) مع [WindowInsetsSides.Bottom] عشان:
 * - الكيبورد مقفول: الحشو = ارتفاع شريط التنقّل، فالمحتوى/الزرار فوقه.
 * - الكيبورد مفتوح: الحشو = ارتفاع الكيبورد (اللي بيغطي شريط التنقّل أصلاً)،
 *   فمفيش فراغ زيادة بين الزرار والكيبورد.
 */
@Composable
fun Modifier.screenBottomInset(): Modifier =
    windowInsetsPadding(
        WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
    )
