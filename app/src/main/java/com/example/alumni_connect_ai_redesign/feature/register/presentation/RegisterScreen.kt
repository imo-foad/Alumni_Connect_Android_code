package com.example.alumni_connect_ai_redesign.feature.register.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppRadius
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme
import com.example.alumni_connect_ai_redesign.feature.register.domain.RegisterFieldError

/**
 * توصيل الشاشة بالـ ViewModel.
 *
 * الشاشة stateless؛ هنا بس بنجمع الحالة وبنمرّر الأحداث. الانتقال بعد نجاح
 * التسجيل بيحصل مرة واحدة لما `destination` تبقى غير null.
 */
@Composable
fun RegisterScreenRoute(
    viewModel: RegisterViewModel,
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.destination) {
        // البريد بيمرّر مع الانتقال عشان شاشة ٠٥ تعرضه وتفحص حالته.
        if (state.destination != null) onCreated(state.email)
    }

    RegisterScreen(
        state = state,
        onFullNameChange = viewModel::onFullNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPhoneChange = viewModel::onPhoneChange,
        onPasswordChange = viewModel::onPasswordChange,
        onReferralChange = viewModel::onReferralChange,
        onSubmit = viewModel::submit,
        onBack = onBack,
        modifier = modifier
    )
}

/**
 * شاشة إنشاء الحساب — التصميم المعتمد: شاشة ٠٤.
 *
 * المقاسات مقاسة من إطار التصميم (الكادر ٣٧٥dp والجهاز ٢× بكسل):
 * شريط علوي ٥٤ ثم فاصل، الشعار ٣٨، فاصل ٢٥ للخطوات، ٢٠ قبل أول حقل،
 * و١٧ بين كل حقل والتاني، والزر ٤٦ من نظام التصميم.
 *
 * ملاحظة: الكود اتكتب بقراءة التصميم، من غير مترجم Android في بيئة الإعداد.
 */
@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onReferralChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * زر إظهار/إخفاء كلمة المرور — موجود في التصميم نفسه (عين على شمال الحقل)،
     * فالخيار هنا لإخفائه لو حب يطابق نسخة بدون أيقونة.
     */
    showPasswordToggle: Boolean = true
) {
    val palette = LocalAppPalette.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var helpVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
            .statusBarsPadding()
            // الـ activity بتستخدم enableEdgeToEdge، فالكيبورد بيرسم فوق المحتوى
            // من غير ما يصغّر النافذة؛ imePadding هي اللي بتخلي التمرير يوصل
            // لآخر حقل والزر.
            .screenBottomInset()
            .verticalScroll(rememberScrollState())
    ) {
        RegisterTopBar(onBack = onBack, onHelp = { helpVisible = true })

        HorizontalDivider(thickness = 1.dp, color = palette.line)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = RegisterGutter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Image(
                painter = painterResource(id = R.drawable.alumni_connect_logo),
                contentDescription = appString(R.string.auth_login_logo_description),
                modifier = Modifier.height(RegisterLogoHeight)
            )

            Spacer(modifier = Modifier.height(25.dp))

            RegisterStepper()

            Spacer(modifier = Modifier.height(20.dp))

            if (state.banner != null) {
                RegisterErrorBanner(text = bannerText(state.banner))
                Spacer(modifier = Modifier.height(14.dp))
            }

            AppTextField(
                value = state.fullName,
                onValueChange = onFullNameChange,
                label = appString(R.string.register_full_name_label),
                optionalLabel = appString(R.string.auth_login_required),
                isError = state.fullNameError != null,
                errorMessage = state.fullNameError?.let { fieldErrorText(it) },
                placeholder = appString(R.string.register_full_name_placeholder),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            Spacer(modifier = Modifier.height(FieldSpacing))

            AppTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = appString(R.string.register_email_label),
                optionalLabel = appString(R.string.auth_login_required),
                isError = state.emailError != null,
                errorMessage = state.emailError?.let { fieldErrorText(it) },
                placeholder = appString(R.string.register_email_placeholder),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            Spacer(modifier = Modifier.height(FieldSpacing))

            AppTextField(
                value = state.phone,
                onValueChange = onPhoneChange,
                label = appString(R.string.register_phone_label),
                optionalLabel = appString(R.string.register_optional),
                isError = state.phoneError != null,
                errorMessage = state.phoneError?.let { fieldErrorText(it) },
                placeholder = appString(R.string.register_phone_placeholder),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(modifier = Modifier.height(FieldSpacing))

            AppTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = appString(R.string.register_password_label),
                optionalLabel = appString(R.string.register_password_hint),
                isError = state.passwordError != null,
                errorMessage = state.passwordError?.let { fieldErrorText(it) },
                placeholder = appString(R.string.register_password_placeholder),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = if (showPasswordToggle) {
                    {
                        RegisterPasswordToggle(
                            visible = passwordVisible,
                            enabled = !state.isSubmitting,
                            onToggle = { passwordVisible = !passwordVisible }
                        )
                    }
                } else {
                    null
                }
            )

            Spacer(modifier = Modifier.height(FieldSpacing))

            AppTextField(
                value = state.referralCode,
                onValueChange = onReferralChange,
                label = appString(R.string.register_referral_label),
                // إلزامي زي إطار ٠٤ بالظبط (الوسم مرسوم جنب العنوان).
                optionalLabel = appString(R.string.register_required),
                isError = state.referralError != null,
                errorMessage = state.referralError?.let { fieldErrorText(it) },
                placeholder = appString(R.string.register_referral_placeholder),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                // التصميم بيعرض الكود على شمال الحقل (نص لاتيني).
                textAlign = TextAlign.Left,
                // التصميم بيكتب "SYNTH-…" بلون النص الغامق (‎#0F2540‎) وبخط
                // ثابت ١٢dp — مش بلون التلميح الفاتح ولا بخط الحقول العادي.
                placeholderColor = palette.ink,
                placeholderFontFamily = FontFamily.Monospace,
                leadingIcon = { RegisterFieldIcon(R.drawable.ic_badge) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = appString(R.string.register_referral_helper),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                // لون السطر المقاس من إطار ٠٤: ‎#72849A‎ = inkTertiary (مش الأفتح).
                color = palette.inkTertiary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            // `.actionbar` في مستند التصميم عليه `padding-top:10px`.
            Spacer(modifier = Modifier.height(10.dp))

            val loadingIndicator: (@Composable () -> Unit)? = if (state.isSubmitting) {
                { AppLoadingIndicator(size = 16.dp, color = palette.card) }
            } else {
                null
            }
            AppButton(
                text = appString(R.string.register_action),
                onClick = onSubmit,
                variant = AppButtonVariant.Primary,
                fillMaxWidth = true,
                enabled = !state.isSubmitting,
                leadingIcon = loadingIndicator
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (helpVisible) {
        RegisterHelpDialog(onDismiss = { helpVisible = false })
    }
}

/**
 * الشريط العلوي: سهم رجوع على اليمين، العنوان، ورابط "مساعدة" على الشمال.
 *
 * الرابط بيفتح حوار صغير لأن التصميم مفيهوش شاشة مساعدة؛ لو عايزه يفتح
 * صفحة أو بريد دعم، التغيير في مكان واحد هنا.
 */
@Composable
private fun RegisterTopBar(onBack: () -> Unit, onHelp: () -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(AppDimens.topBarHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = appString(R.string.action_back),
                tint = palette.ink,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = appString(R.string.register_title),
            style = MaterialTheme.typography.titleLarge,
            color = palette.ink
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = appString(R.string.register_help),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = palette.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(AppRadius.extraSmall))
                .clickable(role = Role.Button, onClick = onHelp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        )
    }
}

/**
 * شريط الخطوات الثلاثة: بياناتك ← تأكيد البريد ← الهوية.
 *
 * في RTL أول عنصر في الـ Row بيقع على اليمين، فترتيب الكتابة هنا هو نفس
 * ترتيب التصميم من اليمين للشمال.
 */
@Composable
private fun RegisterStepper() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RegisterStepItem(
            index = 1,
            label = appString(R.string.register_step_data),
            active = true
        )
        RegisterStepConnector()
        RegisterStepItem(
            index = 2,
            label = appString(R.string.register_step_email),
            active = false
        )
        RegisterStepConnector()
        RegisterStepItem(
            index = 3,
            label = appString(R.string.register_step_identity),
            active = false
        )
    }
}

/** خطوة واحدة: دايرة ١٦dp بالرقم، وجنبها النص. */
@Composable
private fun RegisterStepItem(index: Int, label: String, active: Boolean) {
    val palette = LocalAppPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(StepCircleSize)
                .clip(CircleShape)
                .background(if (active) palette.primary else Color.Transparent)
                .then(
                    if (active) {
                        Modifier
                    } else {
                        Modifier.border(1.dp, palette.line, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (active) palette.card else palette.inkQuaternary
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (active) palette.ink else palette.inkQuaternary
        )
    }
}

/** الخط الفاصل بين الخطوات — ١dp بلون الحدود. */
@Composable
private fun RowScope.RegisterStepConnector() {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)
            .height(1.dp)
            .background(palette.line)
    )
}

/** أيقونة داخل الحقل — ١٤dp بلون `inkQuaternary` زي شاشة الدخول. */
@Composable
private fun RegisterFieldIcon(@DrawableRes id: Int) {
    val palette = LocalAppPalette.current
    Icon(
        painter = painterResource(id = id),
        contentDescription = null,
        tint = palette.inkQuaternary,
        modifier = Modifier.size(14.dp)
    )
}

/** زر إظهار/إخفاء كلمة المرور — ٣٢dp مساحة لمس و١٤dp أيقونة. */
@Composable
private fun RegisterPasswordToggle(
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
                if (visible) {
                    R.string.auth_login_hide_password
                } else {
                    R.string.auth_login_show_password
                }
            ),
            tint = palette.inkQuaternary,
            modifier = Modifier.size(14.dp)
        )
    }
}

/** لافتة الفشل القادم من الخادم — نفس ألوان لافتة شاشة الدخول. */
@Composable
private fun RegisterErrorBanner(text: String) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(AppRadius.small)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RegisterBannerBackground)
            .border(1.dp, RegisterBannerBorder, shape)
            .padding(horizontal = AppSpacing.mdPlus, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = palette.error,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
    }
}

/**
 * حوار المساعدة.
 *
 * التصميم فيه رابط "مساعدة" من غير شاشة مساعدة، فالحوار ده أبسط حل بيخلي
 * الرابط شغّال بدل ما يكون زرار ميت.
 */
@Composable
private fun RegisterHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = appString(R.string.register_help)) },
        text = { Text(text = appString(R.string.register_help_body)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = appString(R.string.register_help_close))
            }
        }
    )
}

/** نص خطأ الحقل حسب نوعه. */
@Composable
private fun fieldErrorText(error: RegisterFieldError): String = when (error) {
    RegisterFieldError.EMPTY -> appString(R.string.register_error_required)
    RegisterFieldError.NAME_TOO_SHORT -> appString(R.string.register_error_name_short)
    RegisterFieldError.INVALID_EMAIL -> appString(R.string.register_error_email_invalid)
    RegisterFieldError.INVALID_PHONE -> appString(R.string.register_error_phone_invalid)
    RegisterFieldError.PASSWORD_TOO_SHORT -> appString(R.string.register_error_password_short)
    RegisterFieldError.INVALID_REFERRAL -> appString(R.string.register_error_referral_invalid)
}

/** نص اللافتة حسب نوع الفشل. */
@Composable
private fun bannerText(banner: RegisterBanner): String = when (banner) {
    RegisterBanner.EmailAlreadyRegistered ->
        appString(R.string.register_error_email_taken)
    is RegisterBanner.Failure -> appString(banner.error.messageRes())
}

/** الهامش الجانبي — نفس توكن `.bd` (٢٠dp). */
private val RegisterGutter = AppSpacing.screenGutter

/** ارتفاع الشعار في شاشة ٠٤ — ٣٨dp مقاسة (أصغر من شاشة الدخول). */
private val RegisterLogoHeight = 38.dp

/** المسافة بين كل حقل والتاني — `.field { margin-bottom:13px }` في مستند التصميم. */
private val FieldSpacing = 13.dp

/** قطر دايرة الخطوة — `.steps .sp i` في مستند التصميم: ١٧dp. */
private val StepCircleSize = 17.dp

/** خلفية لافتة الخطأ — مقاسة من إطار ٠٣ (‎#FAF5F4‎). */
private val RegisterBannerBackground = Color(0xFFFAF5F4)

/** حد لافتة الخطأ — مقاس من إطار ٠٣ (‎#E1C5C0‎). */
private val RegisterBannerBorder = Color(0xFFE1C5C0)

@Preview(name = "Register - default", showBackground = true, locale = "ar", widthDp = 375, heightDp = 812)
@Composable
private fun RegisterScreenDefaultPreview() {
    AlumniConnectTheme {
        RegisterScreen(
            state = RegisterUiState(),
            onFullNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onPasswordChange = {},
            onReferralChange = {},
            onSubmit = {},
            onBack = {}
        )
    }
}

@Preview(name = "Register - errors", showBackground = true, locale = "ar", widthDp = 375, heightDp = 812)
@Composable
private fun RegisterScreenErrorPreview() {
    AlumniConnectTheme {
        RegisterScreen(
            state = RegisterUiState(
                fullName = "سارة",
                email = "sara@",
                password = "123",
                referralCode = "X-1",
                fullNameError = RegisterFieldError.NAME_TOO_SHORT,
                emailError = RegisterFieldError.INVALID_EMAIL,
                passwordError = RegisterFieldError.PASSWORD_TOO_SHORT,
                referralError = RegisterFieldError.INVALID_REFERRAL
            ),
            onFullNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onPasswordChange = {},
            onReferralChange = {},
            onSubmit = {},
            onBack = {}
        )
    }
}
