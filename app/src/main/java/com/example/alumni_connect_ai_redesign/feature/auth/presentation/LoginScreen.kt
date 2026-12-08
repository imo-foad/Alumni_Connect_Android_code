package com.example.alumni_connect_ai_redesign.feature.auth.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppRadius
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTextStyles
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme
import com.example.alumni_connect_ai_redesign.feature.auth.domain.LoginFieldError

/**
 * توصيل الشاشة بالـ ViewModel.
 *
 * الشاشة نفسها stateless؛ هنا بس بنجمع الحالة وبنمرّر الأحداث. الانتقال بعد
 * نجاح الدخول بيحصل مرة واحدة لما `destination` تبقى غير null.
 */
@Composable
fun LoginScreenRoute(
    viewModel: LoginViewModel,
    onCreateAccount: () -> Unit,
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.destination) {
        if (state.destination != null) onSignedIn()
    }

    LoginScreen(
        state = state,
        onIdentifierChange = viewModel::onIdentifierChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onCreateAccount = onCreateAccount,
        modifier = modifier
    )
}

/**
 * شاشة تسجيل الدخول — التصميم المعتمد: شاشة ٠٢ (الحالة الافتراضية) وشاشة ٠٣ (خطأ البيانات).
 *
 * الشاشة stateless: القيم والأخطاء وحالة التحميل كلهم من [LoginUiState]، والأحداث
 * بترجع للـ ViewModel. الحالة الوحيدة الداخلية هي إظهار/إخفاء كلمة المرور
 * (تفصيل عرض بحت، تنجو من تغيير الإعدادات عبر rememberSaveable).
 *
 * المقاسات مقاسة من إطار التصميم (٣٧٣ بكسل عرض الشاشة، والبكسل = dp):
 * الشعار ٥٧×٤٨، الهامش الجانبي ١٦، المسافات الرأسية ٢٣/٣٣/٦/٢٠، وارتفاع الحقل
 * ٤٥ والزر ٤٦ من نظام التصميم.
 *
 * ملاحظة: الكود اتكتب بقراءة التصميم بالعين، من غير مترجم Android في بيئة الإعداد.
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCreateAccount: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * زر إظهار/إخفاء كلمة المرور. التصميم المعتمد مبيظهرش أي أيقونة داخل الحقول،
     * فده الخيار الوحيد المضاف لأجل الاستخدام؛ خلّيها `false` لو عايز مطابقة
     * حرفية ١٠٠٪ للتصميم.
     */
    showPasswordToggle: Boolean = true
) {
    val palette = LocalAppPalette.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val identifierErrorText = state.identifierError?.let { fieldErrorText(it) }
    val passwordErrorText = state.passwordError?.let { fieldErrorText(it) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
            .statusBarsPadding()
            // الـ activity بتستخدم enableEdgeToEdge، فالكيبورد وشريط التنقّل بيرسموا
            // فوق المحتوى؛ screenBottomInset بتاخد الأكبر منهما كحشو سفلي.
            .screenBottomInset()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LoginGutter),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(23.dp))

        Image(
            painter = painterResource(id = R.drawable.alumni_connect_logo),
            contentDescription = appString(R.string.auth_login_logo_description),
            modifier = Modifier.height(48.dp)
        )

        Spacer(modifier = Modifier.height(33.dp))

        Text(
            text = appString(R.string.auth_login_title),
            style = MaterialTheme.typography.headlineLarge,
            color = palette.ink,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = appString(R.string.auth_login_subtitle),
            style = AppTextStyles.lede,
            color = palette.inkTertiary,
            textAlign = TextAlign.Center
        )

        // `.lede` في مستند التصميم عليه `margin-bottom:22px` قبل الحقول.
        Spacer(modifier = Modifier.height(22.dp))

        if (state.banner != null) {
            LoginErrorBanner(text = bannerText(state.banner))
            Spacer(modifier = Modifier.height(14.dp))
        }

        AppTextField(
            value = state.identifier,
            onValueChange = onIdentifierChange,
            label = appString(R.string.auth_login_email_label),
            // شاشة ٠٢ فيها "إلزامي" على شمال العنوان، وشاشة ٠٣ من غيرها.
            optionalLabel = if (state.banner != null) null else appString(R.string.auth_login_required),
            // في شاشة ٠٣ (خطأ من الخادم) الحقلين الاتنين بيحمرّوا زي التصميم،
            // وفي خطأ تحقق محلي الحقل اللي فيه الخطأ بس.
            isError = state.banner != null || state.identifierError != null,
            errorMessage = identifierErrorText,
            enabled = !state.isSubmitting,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            // أيقونة الظرف في بداية الحقل (يمين في RTL) — إطار ٠٢ و٠٣.
            leadingIcon = { FieldIcon(R.drawable.ic_mail) }
        )

        // التلميح التوضيحي بيظهر في الحالة الافتراضية فقط (شاشة ٠٢) ويختفي
        // في حالة الخطأ (شاشة ٠٣) حسب التصميم.
        if (state.banner == null && state.identifierError == null) {
            // `.hint` في مستند التصميم: ١٠.٥dp بلون `--ink-3` ومسافة ٤dp فوقه.
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = appString(R.string.auth_login_email_helper),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 17.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        }

        // `.field { margin-bottom:13px }` في مستند التصميم.
        Spacer(modifier = Modifier.height(13.dp))

        AppTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = appString(R.string.auth_login_password_label),
            isError = state.banner != null || state.passwordError != null,
            errorMessage = passwordErrorText,
            enabled = !state.isSubmitting,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            leadingIcon = { FieldIcon(R.drawable.ic_lock) },
            trailingIcon = if (showPasswordToggle) {
                {
                    PasswordVisibilityToggle(
                        visible = passwordVisible,
                        enabled = !state.isSubmitting,
                        onToggle = { passwordVisible = !passwordVisible }
                    )
                }
            } else {
                null
            }
        )

        // الزر عليه `margin-top:8px` في مستند التصميم.
        Spacer(modifier = Modifier.height(8.dp))

        val loadingIndicator: (@Composable () -> Unit)? = if (state.isSubmitting) {
            { AppLoadingIndicator(size = 16.dp, color = palette.card) }
        } else {
            null
        }
        AppButton(
            text = appString(R.string.auth_login_action),
            onClick = onSubmit,
            variant = AppButtonVariant.Primary,
            fillMaxWidth = true,
            enabled = !state.isSubmitting,
            leadingIcon = loadingIndicator
        )

        if (state.banner != null) {
            // شاشة ٠٣: بعد الزر سطر واحد "ليس لديك حساب؟ إنشاء حساب جديد"
            // بدل فاصل OR والزر الثانوي والنص الطويل.
            Spacer(modifier = Modifier.height(15.dp))
            NoAccountRow(
                enabled = !state.isSubmitting,
                onCreateAccount = onCreateAccount
            )
        } else {
            // فاصل OR عليه `margin:14px 0` في مستند التصميم.
            Spacer(modifier = Modifier.height(14.dp))
            OrDivider()
            Spacer(modifier = Modifier.height(14.dp))
            AppButton(
                text = appString(R.string.auth_login_create_account),
                onClick = onCreateAccount,
                variant = AppButtonVariant.Secondary,
                fillMaxWidth = true,
                enabled = !state.isSubmitting
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = appString(R.string.auth_login_footer),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 17.sp
                ),
                color = palette.inkTertiary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

/**
 * أيقونة داخل الحقل — الظرف في حقل البريد والقفل في حقل كلمة المرور.
 *
 * المقاس ١٧dp واللون `inkQuaternary` (‎#A3B1C2‎) — من مستند التصميم
 * (`.inp .i { width:17px;height:17px;color:var(--ink-4) }`).
 */
@Composable
private fun FieldIcon(@DrawableRes id: Int) {
    val palette = LocalAppPalette.current
    Icon(
        painter = painterResource(id = id),
        contentDescription = null,
        tint = palette.inkQuaternary,
        modifier = Modifier.size(17.dp)
    )
}

/** فاصل «OR» اللاتيني كما في التصميم. */
@Composable
private fun OrDivider() {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.line)
        Text(
            text = appString(R.string.auth_login_or),
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkQuaternary,
            modifier = Modifier.padding(horizontal = AppSpacing.mdPlus)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.line)
    }
}

/** "ليس لديك حساب؟ إنشاء حساب جديد" — سطر حالة الخطأ في شاشة ٠٣. */
@Composable
private fun NoAccountRow(enabled: Boolean, onCreateAccount: () -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = appString(R.string.auth_login_no_account),
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkSecondary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = appString(R.string.auth_login_create_account),
            style = MaterialTheme.typography.bodySmall,
            color = palette.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(AppRadius.extraSmall))
                .clickable(enabled = enabled, role = Role.Button, onClick = onCreateAccount)
                .padding(horizontal = 2.dp, vertical = 2.dp)
        )
    }
}

/**
 * زر إظهار/إخفاء كلمة المرور.
 *
 * التصميم المعتمد مبيحطش أيقونات داخل الحقول، فالأيقونة هنا رفيعة وباهتة
 * (inkTertiary ٢٠dp) عشان تفضل أقرب ما يمكن للتصميم مع الحفاظ على الوظيفة.
 * هدف اللمس ٤٠dp.
 */
@Composable
private fun PasswordVisibilityToggle(
    visible: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(
                id = if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
            ),
            contentDescription = appString(
                if (visible) R.string.auth_login_hide_password else R.string.auth_login_show_password
            ),
            tint = palette.inkQuaternary,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * لافتة خطأ البيانات (شاشة ٠٣) — `.banner.bad` في مستند التصميم: خلفية
 * `rgba(162,77,56,.055)` وحد `rgba(162,77,56,.28)` ونص `#8A3F2D`، وأيقونة
 * تنبيه ١٥dp، وحشو ١١×١٢، ونص ١١.٥dp.
 */
@Composable
private fun LoginErrorBanner(text: String) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(LoginBannerBackground)
            .border(1.dp, LoginBannerBorder, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_alert),
            contentDescription = null,
            tint = LoginBannerText,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            ),
            color = LoginBannerText,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start
        )
    }
}

/** نص خطأ الحقل حسب نوعه. */
@Composable
private fun fieldErrorText(error: LoginFieldError): String = when (error) {
    LoginFieldError.EMPTY -> appString(R.string.auth_login_required)
    LoginFieldError.INVALID_IDENTIFIER -> appString(R.string.auth_login_error_identifier)
    LoginFieldError.PASSWORD_TOO_SHORT -> appString(R.string.auth_login_error_password_short)
}

/** نص اللافتة: نص التصميم لحالة البيانات الغلط، ونص الخطأ المترجم لأي حالة تانية. */
@Composable
private fun bannerText(banner: LoginBanner): String = when (banner) {
    LoginBanner.InvalidCredentials -> appString(R.string.auth_login_error_credentials)
    is LoginBanner.Failure -> appString(banner.error.messageRes())
}

/** لون خلفية لافتة الخطأ — مقاس من إطار ٠٣ (#FAF5F4). */
private val LoginBannerBackground = Color(0xFFFAF5F4)

/** لون حد لافتة الخطأ — مقاس من إطار ٠٣ (#E1C5C0). */
private val LoginBannerBorder = Color(0xFFE1C5C0)

/** لون نص اللافتة وأيقونتها — `#8A3F2D` في مستند التصميم. */
private val LoginBannerText = Color(0xFF8A3F2D)

/**
 * الهامش الجانبي.
 *
 * قيمة نظام التصميم `.bd` = ٢٠. الإطار المرسوم عرضه ٤٢٠ وعرض المحتوى داخله ٣٣٣،
 * وده يطلع ٢٠ على شاشة ٣٧٣ — فاستخدمنا التوكن بدل رقم مقاس بالعين.
 */
private val LoginGutter = AppSpacing.screenGutter

@Preview(name = "Login - default", showBackground = true, locale = "ar", widthDp = 373, heightDp = 809)
@Composable
private fun LoginScreenDefaultPreview() {
    AlumniConnectTheme {
        LoginScreen(
            state = LoginUiState(
                identifier = "sara@example.com",
                password = "password123"
            ),
            onIdentifierChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onCreateAccount = {}
        )
    }
}

@Preview(name = "Login - error", showBackground = true, locale = "ar", widthDp = 373, heightDp = 809)
@Composable
private fun LoginScreenErrorPreview() {
    AlumniConnectTheme {
        LoginScreen(
            state = LoginUiState(
                identifier = "sara@example.com",
                password = "password123",
                banner = LoginBanner.InvalidCredentials
            ),
            onIdentifierChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onCreateAccount = {}
        )
    }
}

@Preview(name = "Login - field validation", showBackground = true, locale = "ar", widthDp = 373, heightDp = 809)
@Composable
private fun LoginScreenValidationPreview() {
    AlumniConnectTheme {
        LoginScreen(
            state = LoginUiState(
                identifier = "sara@",
                password = "123",
                identifierError = LoginFieldError.INVALID_IDENTIFIER,
                passwordError = LoginFieldError.PASSWORD_TOO_SHORT
            ),
            onIdentifierChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onCreateAccount = {}
        )
    }
}
