package com.example.alumni_connect_ai_redesign.feature.splash.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme
import com.example.alumni_connect_ai_redesign.feature.splash.domain.SplashDestination

/**
 * توصيل الشاشة بالـ ViewModel.
 *
 * مسؤولياتها تلاتة بس: تشغيل [SplashViewModel.start] مرة واحدة، تمرير نسبة
 * التقدم للرسم، والانتقال لما القرار يخلص. مفيش أي منطق قرار هنا — القرار في
 * الـ ViewModel، وتحويله لمسار في طبقة `navigation`.
 */
@Composable
fun SplashScreenRoute(
    viewModel: SplashViewModel,
    onStartDestination: (SplashDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.start() }

    LaunchedEffect(state.destination) {
        val destination = state.destination ?: return@LaunchedEffect
        onStartDestination(destination)
    }

    SplashScreen(progress = state.progress, modifier = modifier)
}

/**
 * شاشة البداية — التصميم المعتمد: شاشة ٠١ (شاشة البداية).
 *
 * الشاشة stateless: كل اللي بتعرفه هو نسبة التقدم. مفيش `ViewModel` ولا تنقّل
 * ولا قرار جوه الشاشة، عشان تفضل قابلة للمعاينة والاختبار لوحدها.
 *
 * كل لون من [LocalAppPalette]، والخطوط من [AppFontFamily]، والنصوص من
 * `appString` — مفيش لون ولا خط مخترع.
 *
 * المقاسات كلها مقاسة من صورة الشاشة في ملف التصميم (إطار الهاتف ٣٧٢×٨٠٢ بكسل،
 * والبكسل هنا = dp تقريباً)، ومكتوب جنب كل رقم من أين جاء.
 *
 * ملاحظة: الكود ده اتكتب بقراءة التصميم والكود بالعين، من غير أي مترجم
 * Android في بيئة الإعداد — يعني مش متحقَّق منه بالبناء.
 */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    /** نسبة شريط التقدم من ٠ إلى ١ — بتيجي من `SplashUiState.progress`. */
    progress: Float = 0f
) {
    val palette = LocalAppPalette.current

    // الشريط بيتحرك بنعومة بين قيم الـ ViewModel (٠٫١٥ ← ٠٫٧٥ ← ١) بدل ما ينط.
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = ProgressAnimationMillis),
        label = "splashProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.ink)
    ) {
        SplashGlow()
        SplashCampusBackdrop(modifier = Modifier.align(Alignment.BottomCenter))
        SplashIdentity(modifier = Modifier.fillMaxSize())
        SplashFooter(
            progress = animatedProgress,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// ---------------------------------------------------------------- الخلفية

/**
 * التوهج الأزرق أعلى الشاشة: دائرة تدرّج شعاعي مركزها منتصف الحافة العلوية.
 *
 * مقاس من الصورة: الإضاءة تختفي تماماً عند حوالي ٢٦٨ بكسل من الحافة العلوية،
 * ومركزها أعلى منتصف الشاشة — عشان كده نصف القطر = ٠٫٧٢ × عرض الشاشة.
 */
@Composable
private fun SplashGlow(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primaryBright.copy(alpha = 0.40f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, 0f),
                        radius = size.width * 0.72f
                    )
                )
            }
    )
}

/**
 * صورة مبنى المعهد أسفل الشاشة، شفافة جداً (٢٢٪) وفوقها تدرّج من لون الحبر
 * يخفي حافتها العلوية ويغمّق أسفلها تحت شريط التقدم.
 *
 * الأصل: `res/drawable-nodpi/alumni_connect_campus.jpg` (٨٦٠×٣٤٢) — نفس الصورة
 * المستخدمة في التصميم. الشفافية والتدرّج مقاسين من الصورة، مش قيم من التصميم.
 */
@Composable
private fun SplashCampusBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CampusBandHeight)
    ) {
        Image(
            painter = painterResource(id = R.drawable.alumni_connect_campus),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.22f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.ink,
                        0.30f to palette.ink.copy(alpha = 0.55f),
                        0.72f to palette.ink.copy(alpha = 0.45f),
                        1f to palette.ink.copy(alpha = 0.75f)
                    )
                )
        )
    }
}

// ---------------------------------------------------------------- المحتوى

/**
 * كتلة الهوية: الشعار ثم الوسم اللاتيني ثم الاسم ثم الفاصل النحاسي ثم اسم المعهد.
 *
 * التوزيع الرأسي بالأوزان مش بإزاحة ثابتة: في التصميم المسافة فوق الشعار ٢٠٦ بكسل
 * والمسافة تحته ٣٠٢ بكسل، فنسبتها ١ : ١٫٤٧ — والوزن بيحافظ على النسبة دي على أي
 * ارتفاع شاشة بدل ما المحتوى يطلع أو ينزل.
 */
@Composable
private fun SplashIdentity(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    val mutedOnInk = palette.inkQuaternary.copy(alpha = 0.72f)

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        SplashLogo()

        Spacer(modifier = Modifier.height(21.dp))

        Text(
            text = appString(R.string.splash_brand_eyebrow),
            style = MaterialTheme.typography.labelSmall,
            color = mutedOnInk
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = splashBrandTitle(),
            style = SplashTitleStyle,
            color = palette.onInk,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .width(DividerWidth)
                .height(DividerHeight)
                .background(palette.brassLight)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = appString(R.string.splash_institute_name),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onInk.copy(alpha = 0.92f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.weight(1.47f))
    }
}

/**
 * الشعار: دائرة بيضاء ١٠٤dp حوالينها حلقة أفتح من الخلفية بـ ١٢dp.
 *
 * الحلقة في التصميم لونها `#103152`، وهو نفس `--blue` فوق `--ink` بنسبة ٢٠٪،
 * فبنستخدم `primary` بشفافية بدل ما نخترع لون جديد.
 */
@Composable
private fun SplashLogo() {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(LogoRingSize)
            .clip(CircleShape)
            .background(palette.primary.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(LogoCircleSize)
                .clip(CircleShape)
                .background(palette.card),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.alumni_connect_logo),
                contentDescription = appString(R.string.splash_logo_description),
                modifier = Modifier
                    .width(LogoWidth)
                    .height(LogoHeight),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/**
 * "Alumni Connect AI" مع تلوين "AI" بالنحاسي الفاتح.
 *
 * النصوص نفسها من الموارد (مش مكتوبة في الكود) عشان تفضل قابلة للتعديل،
 * وهي أسماء علامة لاتينية مش مترجمة في التصميم.
 */
@Composable
private fun splashBrandTitle(): AnnotatedString {
    val lead = appString(R.string.splash_title_lead)
    val accent = appString(R.string.splash_title_accent)
    val accentColor = LocalAppPalette.current.brassLight
    return buildAnnotatedString {
        append(lead)
        append(' ')
        withStyle(SpanStyle(color = accentColor)) {
            append(accent)
        }
    }
}

// ---------------------------------------------------------------- الأسفل

/**
 * شريط التقدم وسطر "M.E.T / PREPARING YOUR PROFILE".
 *
 * الشريط بيتملأ من جهة البداية، ومع اتجاه RTL (العربي) بيتملأ من اليمين زي
 * التصميم بالظبط. السطر اللاتيني مثبّت على اتجاه LTR في اللغتين لأن الكلمتين
 * لاتينيتين والتصميم بيحطّ M.E.T على الشمال.
 */
@Composable
private fun SplashFooter(progress: Float, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    val mutedOnInk = palette.inkQuaternary.copy(alpha = 0.72f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = BottomGutter, end = BottomGutter, bottom = 19.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ProgressHeight)
                .clip(RoundedCornerShape(1.dp))
                .background(palette.inkQuaternary.copy(alpha = 0.40f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(palette.primaryBright.copy(alpha = 0.90f))
                    .align(Alignment.CenterStart)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = appString(R.string.splash_brand_mark),
                    style = SplashLabelStyle,
                    color = mutedOnInk
                )
                Text(
                    text = appString(R.string.splash_loading_label),
                    style = SplashLabelStyle,
                    color = mutedOnInk
                )
            }
        }
    }
}

// ---------------------------------------------------------------- مقاسات

/** القطر الخارجي للحلقة حوالين الشعار (١٢٨ = ١٠٤ + ١٢ + ١٢). */
private val LogoRingSize = 128.dp

/** قطر الدائرة البيضاء — مقاس ١٠٤ بكسل في التصميم. */
private val LogoCircleSize = 104.dp

/** عرض الشعار داخل الدائرة — ٦٣ بكسل في التصميم. */
private val LogoWidth = 63.dp

/** ارتفاع الشعار — ٥٣ بكسل، وهو نفس نسبة الأصل (١٨٢×١٥٤). */
private val LogoHeight = 53.dp

/** عرض الفاصل النحاسي تحت العنوان — ٣٤ بكسل. */
private val DividerWidth = 34.dp

/** سماكة الفاصل — ٢ بكسل. */
private val DividerHeight = 2.dp

/** الهامش الجانبي لشريط التقدم وسطر الأسفل — ٣٠ بكسل في التصميم. */
private val BottomGutter = 30.dp

/** سماكة شريط التقدم — ٢ بكسل. */
private val ProgressHeight = 2.dp

/** مدة نعومة شريط التقدم بين قيم الحالة. */
private const val ProgressAnimationMillis = 600

/** ارتفاع شريط صورة المبنى أسفل الشاشة. */
private val CampusBandHeight = 340.dp

/**
 * عنوان الغلاف: sans Bold ٢٧sp.
 * مقاس من الصورة: ارتفاع الحرف ٢١ بكسل، وعرض السطر ٢٢٥ بكسل لـ ١٧ حرفاً.
 */
private val SplashTitleStyle = TextStyle(
    fontFamily = AppFontFamily.sans,
    fontWeight = FontWeight.Bold,
    fontSize = 27.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.02).em
)

/**
 * تسميات الأسفل: mono ٨sp بتباعد ٠٫١٦em (نفس قاعدة `.sp-6` في التصميم).
 * مقاس من الصورة: عرض "M.E.T" ٢٩ بكسل.
 */
private val SplashLabelStyle = TextStyle(
    fontFamily = AppFontFamily.mono,
    fontSize = 8.sp,
    lineHeight = 12.sp,
    letterSpacing = 0.16.em
)

// ---------------------------------------------------------------- معاينات

@Preview(name = "Splash - Arabic", showBackground = true, locale = "ar", widthDp = 372, heightDp = 802)
@Composable
private fun SplashScreenArabicPreview() {
    AlumniConnectTheme {
        SplashScreen(progress = 0.42f)
    }
}

@Preview(name = "Splash - English", showBackground = true, locale = "en", widthDp = 372, heightDp = 802)
@Composable
private fun SplashScreenEnglishPreview() {
    AlumniConnectTheme {
        SplashScreen(progress = 0.42f)
    }
}
