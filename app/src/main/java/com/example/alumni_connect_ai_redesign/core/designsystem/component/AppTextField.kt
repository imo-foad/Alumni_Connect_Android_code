package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppRadius
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * حقل إدخال مشترك مطابق للتصميم:
 * `.inp` بارتفاع 45dp ونصف قطر 10dp وخلفية بيضاء وحد --line،
 * وحد أزرق عند التركيز، وحد --clay عند الخطأ.
 *
 * استخدمنا `BasicTextField` لأن `OutlinedTextField` بيفرض ارتفاعاً أدنى (~56dp)
 * وحشواً داخلياً مختلفاً عن التصميم.
 *
 * النص العربي والإنجليزي بياخد اتجاهه من `LocalLayoutDirection`، ومحاذاة
 * البداية تلقائية، ومحاذاة النص قابلة للتغيير بـ [textAlign] للحقول اللي
 * التصميم بيعرض محتواها لاتيني على الشمال (زي كود الدعوة في شاشة ٠٤).
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    optionalLabel: String? = null,
    errorMessage: String? = null,
    /**
     * حد أحمر بدون نص تحت الحقل — حالة شاشة ٠٣ (لافتة الخطأ فوق الحقول،
     * والحدود حمراء، ومفيش نص خطأ تحت أي حقل).
     */
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    /**
     * محاذاة النص داخل الحقل. الافتراضي `Start` (يمين في RTL) زي كل الحقول،
     * وحقل الكود التجريبي في شاشة ٠٤ بيلزمه `Left` لأن التصميم بيعرض الكود
     * على الشمال.
     */
    textAlign: TextAlign = TextAlign.Start,
    /**
     * لون نص التلميح. الافتراضي `inkQuaternary` (‎#A3B1C2‎) زي باقي الحقول،
     * وحقل المعرّف التجريبي في شاشة ٠٤ بيلزمه `ink` لأن التصميم بيكتبه غامق.
     */
    placeholderColor: Color? = null,
    /**
     * خط التلميح. الافتراضي نفس خط الحقل، وحقل المعرّف التجريبي في شاشة ٠٤
     * التلميح بتاعه `mono` في مستند التصميم.
     */
    placeholderFontFamily: FontFamily? = null,
    /**
     * ارتفاع الصندوق. الافتراضي 45dp (`.inp`)، وحقل الملاحظة متعدد السطور
     * في شاشة ١٢ بارتفاع 66dp.
     */
    inputHeight: androidx.compose.ui.unit.Dp = AppDimens.inputHeight
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor = when {
        isError || errorMessage != null -> palette.error
        isFocused -> palette.primary
        else -> palette.line
    }
    val shape = RoundedCornerShape(AppRadius.small)
    val inputTextStyle = TextStyle(
        fontFamily = AppFontFamily.sans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = palette.ink,
        textAlign = textAlign
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                // `.flabel` في مستند التصميم: ١١.٥dp بوزن ٦٠٠ بلون `--ink-2`.
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                // العنوان بيحمرّ مع الحقل اللي فيه خطأ بس، مش مع كل الحقول.
                color = if (isError) palette.error else palette.inkSecondary
            )
            if (optionalLabel != null) {
                Text(
                    text = optionalLabel,
                    // `.opt`: ١٠.٥dp بوزن عادي بلون `--ink-4`.
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = palette.inkQuaternary
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(inputHeight)
                .focusRing(visible = isFocused && !isError && errorMessage == null)
                .clip(shape)
                .background(palette.card)
                .border(AppDimens.borderWidth, borderColor, shape)
                .semantics { if (errorMessage != null) error(errorMessage) },
            enabled = enabled,
            singleLine = singleLine,
            textStyle = inputTextStyle,
            cursorBrush = SolidColor(palette.primary),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = FieldEdgeInset,
                            end = if (trailingIcon != null) FieldTrailingInset else FieldEdgeInset
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(FieldIconGap))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = inputTextStyle.copy(
                                    color = placeholderColor ?: palette.inkQuaternary,
                                    fontFamily = placeholderFontFamily ?: inputTextStyle.fontFamily,
                                    textAlign = textAlign
                                )
                            )
                        }
                        innerTextField()
                    }
                    if (trailingIcon != null) {
                        trailingIcon()
                    }
                }
            }
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = palette.error
            )
        }
    }
}

/**
 * حلقة التركيز: ٣dp بلون فاتح حوالين الحد الأزرق — مقاسة من إطار ٠٢ (‎#E4EBF3‎).
 *
 * مرسومة بـ `drawBehind` بحدود أوسع من الصندوق، فمش بتغيّر الارتفاع (الحقل ٤٥dp
 * زي التصميم بالظبط) ومش بتتقص لأن الـ clip بيتطبّق بعدها.
 */
private fun Modifier.focusRing(visible: Boolean): Modifier =
    if (!visible) {
        this
    } else {
        drawBehind {
            val stroke = 3.dp.toPx()
            drawRoundRect(
                color = FieldFocusRing,
                topLeft = Offset(-stroke, -stroke),
                size = Size(size.width + stroke * 2f, size.height + stroke * 2f),
                cornerRadius = CornerRadius(AppRadius.small.toPx() + stroke),
                style = Stroke(width = stroke)
            )
        }
    }

/** حشو الحقل الأفقي — `.inp` في مستند التصميم: `padding: 0 12px`. */
private val FieldEdgeInset = 12.dp

/** مسافة زر العين من الحد المقابل — بتخلي الأيقونة على ١٥ من الحد زي التصميم. */
private val FieldTrailingInset = 6.dp

/** الفجوة بين الأيقونة والنص — `.inp` في مستند التصميم: `gap: 8px`. */
private val FieldIconGap = 8.dp

/** لون حلقة التركيز — مقاس من إطار ٠٢ (‎#E4EBF3‎). */
private val FieldFocusRing = Color(0xFFE4EBF3)
