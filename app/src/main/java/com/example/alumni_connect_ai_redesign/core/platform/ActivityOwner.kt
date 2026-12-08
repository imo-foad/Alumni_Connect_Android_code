package com.example.alumni_connect_ai_redesign.core.platform

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * بيدوّر على [ActivityResultRegistryOwner] من أي [Context].
 *
 * ليه محتاجينها: دالة المنتقي بتاعة Compose بتقرأ
 * `LocalActivityResultRegistryOwner` من الشجرة، والـ NavHost عندنا بيمرّر
 * `null` للحزمة دي جوه وجهات التنقّل، فالنداء العادي بيرمي:
 *   IllegalStateException: No ActivityResultRegistryOwner was provided via
 *   LocalActivityResultRegistryOwner
 *
 * الحل: من الـ Context نفسه (الـ Activity اللي شايلة الشجرة) بنجيب
 * [ActivityResultRegistryOwner]، وبنسجّل المنتقي مباشرة على
 * `owner.activityResultRegistry` بـ `register(key, contract, callback)` —
 * دي أقدم واجهة في androidx.activity وموجودة في كل إصداراته، وبترجّع
 * `ActivityResultLauncher` بنستخدمه في `launch` و`unregister`.
 *
 * لو الـ Context مش تحت Activity (سياق تطبيق مثلاً) بترجّع `null`، والشاشة
 * ساعتها بتستخدم مسارها البديل بدل ما ترمي استثناء.
 */
/**
 * The Activity's registry owner, captured by AppLocalization from the original context
 * (LocalContext there is a configuration context that no longer leads back to the Activity).
 */
val LocalHostRegistryOwner = compositionLocalOf<ActivityResultRegistryOwner?> { null }

/** Registry owner for pickers: the captured host first, then the context chain. */
@Composable
fun rememberActivityResultRegistryOwner(): ActivityResultRegistryOwner? {
    val host = LocalHostRegistryOwner.current
    val context = LocalContext.current
    return host ?: context.findActivityResultRegistryOwner()
}

fun Context.findActivityResultRegistryOwner(): ActivityResultRegistryOwner? {
    var current: Context? = this
    while (current != null) {
        if (current is ActivityResultRegistryOwner) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
