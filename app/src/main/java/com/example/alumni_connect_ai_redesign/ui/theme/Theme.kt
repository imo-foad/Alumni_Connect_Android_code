package com.example.alumni_connect_ai_redesign.ui.theme

import androidx.compose.runtime.Composable
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme

/**
 * ملف القالب الأصلي بعد التعديل: الهوية البصرية كلها (ألوان وخطوط وأشكال)
 * انتقلت إلى core/designsystem، فدالة الثيم هنا تفويّض مباشرة إلى
 * [AlumniConnectTheme]. ملفا Color.kt وType.kt من القالب لم يعودا مستخدمَين
 * واحذفهما لتفادي تحذيرات الموارد غير المستخدمة.
 *
 * ملاحظة مهمة: إذا كان اسم دالة الثيم في قالب مشروعك مختلفاً عن الاسم أدناه
 * (القالب يسمّيها على اسم تطبيقك)، احتفظ باسمك الأصلي وبدّل جسم الدالة فقط إلى:
 *     AlumniConnectTheme(content = content)
 * واترك بقية الملف كما هو، حتى لا تضطر لتعديل MainActivity.
 */
@Composable
fun AlumniConnectAIRedesignTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // التصميم المعتمد فاتح فقط، والوسيطان موجودان لتوافق قالب Android Studio.
    AlumniConnectTheme(content = content)
}
