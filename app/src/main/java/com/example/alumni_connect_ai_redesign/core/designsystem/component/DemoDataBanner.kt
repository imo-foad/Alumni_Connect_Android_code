package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.localization.appString

/**
 * شريط ثابت فوق كل الشاشات: "نسخة تجريبية · بيانات وهمية".
 *
 * بيظهر لما التطبيق يشتغل على المستودعات الوهمية، يعني وقت البناء مكانش فيه
 * `SUPABASE_URL` و`SUPABASE_ANON_KEY`. الغرض إن نسخة من غير سيرفر متبانش
 * كأنها حقيقية قدام أي حد بيجرّب التطبيق.
 *
 * ده مش توست بيطير: الشريط جزء من الشجرة، ظاهر مع كل شاشة، وبياخد شريط
 * الحالة جواه عشان يبقى أعلى حاجة على الشاشة.
 */
@Composable
fun DemoDataBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTokens.BrassText)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_alert),
            contentDescription = null,
            tint = AppTokens.InkOnDark,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = appString(R.string.demo_data_banner),
            color = AppTokens.InkOnDark,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
