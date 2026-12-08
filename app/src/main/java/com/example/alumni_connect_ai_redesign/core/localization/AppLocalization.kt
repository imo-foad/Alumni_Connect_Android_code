package com.example.alumni_connect_ai_redesign.core.localization

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.example.alumni_connect_ai_redesign.core.platform.LocalHostRegistryOwner
import com.example.alumni_connect_ai_redesign.core.platform.findActivityResultRegistryOwner
import java.util.Locale

/** موارد اللغة المختارة؛ `null` معناها استخدام موارد السياق الحالي (المعاينات). */
val LocalAppResources = compositionLocalOf<android.content.res.Resources?> { null }

/** اللغة الفعالة، عشان أي مكوّن يحتاج يعرف الاتجاه أو اللغة الحالية. */
val LocalAppLanguage = compositionLocalOf { AppLanguage.DEFAULT }

/**
 * يوفّر اللغة المختارة لكل الشجرة.
 *
 * الطريقة: بنبني `Configuration` بلوكيل المطلوب ونعمل `Context` منه، وبنمرّره
 * عبر CompositionLocal. ميزتها إنها مش محتاجة `AppCompatDelegate` ولا أي مكتبة
 * إضافية، وبتشتغل فوراً عند تغيير اللغة بدون إعادة تشغيل التطبيق.
 *
 * [LayoutDirection] بيتحدد من اللغة نفسها (عربي = RTL، إنجليزي = LTR)،
 * وده اللي بيخلّي `start/end` و`LocalLayoutDirection` صح في كل المكوّنات.
 */
@Composable
fun AppLocalization(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val outerOwner = LocalHostRegistryOwner.current

    val localizedContext = remember(context, configuration, language) {
        createLocalizedContext(context, configuration, language)
    }
    // Must come from the ORIGINAL context: the localized one is detached from the Activity.
    val hostOwner = remember(context, outerOwner) { context.findActivityResultRegistryOwner() ?: outerOwner }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalHostRegistryOwner provides hostOwner,
        LocalAppResources provides localizedContext.resources,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

/**
 * موارد لغة محدّدة بغض النظر عن اللغة الفعّالة.
 *
 * شاشة العرض التقني (debug فقط) بتستخدمها عشان تعرض العربية والإنجليزية
 * جنب بعض في نفس الشاشة. بتشارك نفس بناء الـ Context المستخدم في [AppLocalization]
 * فمفيش مسار تاني لبناء الموارد هيتفرّق عن التطبيق الحقيقي.
 */
@Composable
fun localizedResources(language: AppLanguage): Resources {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, language) {
        createLocalizedContext(context, configuration, language).resources
    }
}

/**
 * يبني `Context` بلغة واتجاه محدّدين فوق الـ Configuration الحالي.
 *
 * الاتجاه بيتحدد من اللغة نفسها وليس من الجهاز، عشان اختيار العربية يبقى RTL
 * حتى لو الجهاز إنجليزي والعكس.
 */
private fun createLocalizedContext(
    context: Context,
    configuration: Configuration,
    language: AppLanguage
): Context {
    val locale = Locale.forLanguageTag(language.tag)
    val localizedConfiguration = Configuration(configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return context.createConfigurationContext(localizedConfiguration)
}

/**
 * بديل [stringResource] داخل مكوّنات التصميم: بيقرأ من موارد اللغة المختارة.
 *
 * استخدمنا الغلاف ده بدل الاعتماد الكامل على `stringResource` لأن سلوك الأخير
 * مع `LocalContext` المتغيّر مش مضمون في كل إصدارات Compose؛ الغلاف ده يضمن
 * إن النص بييجي من نفس الموارد اللي مرّرناها في [AppLocalization].
 */
/**
 * نسخة غير `@Composable` من [appString]، للاستخدام جوه الأحداث.
 *
 * `appString` بتقرأ CompositionLocal، فمينفعش تتنادى جوه `LaunchedEffect` ولا
 * جوه `collect` ولا أي lambda مش `@Composable`. أي حدث لمرة واحدة (توست، رسالة
 * نجاح، فشل إجراء) بيتجمع جوه `LaunchedEffect`، فبياخد النص من هنا.
 *
 * [context] لازم يكون `LocalContext.current` (اللي `AppLocalization` بتوفّره
 * بلغة المستخدم)، ولازم الـ`LaunchedEffect` تبقى متعلّقة عليه كمان
 * (`LaunchedEffect(viewModel, context)`) عشان لو المستخدم غيّر اللغة والنص
 * لسه في الطريق، النص يطلع باللغة الجديدة.
 */
fun plainString(context: Context, resId: Int, vararg formatArgs: Any): String =
    context.getString(resId, *formatArgs)

@Composable
fun appString(resId: Int, vararg formatArgs: Any): String {
    // LocalResources بتتحدث مع تغيّر Configuration، عكس LocalContext.current.resources
    // اللي ممكن ترجّع قيم قديمة (ده تحذير lint موثّق في Compose).
    val resources = LocalAppResources.current ?: LocalResources.current
    return resources.getString(resId, *formatArgs)
}
