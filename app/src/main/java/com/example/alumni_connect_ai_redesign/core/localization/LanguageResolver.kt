package com.example.alumni_connect_ai_redesign.core.localization

import java.util.Locale

/**
 * ترتيب حسم اللغة:
 * 1. تفضيل المستخدم المحفوظ (أعلى أولوية وبيفضل ثابت).
 * 2. لغة النظام لو كانت عربية.
 * 3. الافتراضي: العربية ([AppLanguage.DEFAULT]).
 *
 * **ليه النظام بيتحسب بس لما يكون عربي؟** التطبيق عربي أولاً، وكان الافتراضي
 * الإنجليزي بيخلي جهاز إنجليزي يفتح التطبيق كله إنجليزي. اللي عايز إنجليزي
 * بيختارها من الإعدادات (والتفضيل المحفوظ بيكسب أي حاجة). لو رجعت لحساب أي
 * لغة نظام مدعومة، غيّر الشرط في السطر الأخير لـ
 * `return system ?: AppLanguage.DEFAULT`.
 *
 * الدالة نقية وبدون Android، فبتتختبر على JVM مباشرة.
 */
object LanguageResolver {
    fun resolve(persisted: AppLanguage?, systemLocales: List<Locale>): AppLanguage {
        if (persisted != null) return persisted

        val system = systemLocales.firstNotNullOfOrNull { AppLanguage.fromLocale(it) }
        return if (system == AppLanguage.ARABIC) system else AppLanguage.DEFAULT
    }
}
