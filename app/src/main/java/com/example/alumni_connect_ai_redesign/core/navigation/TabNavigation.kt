package com.example.alumni_connect_ai_redesign.core.navigation

import androidx.navigation.NavController
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab

/**
 * ربط تبويبات [AppTab] بمسارات التنقّل.
 *
 * الشاشات بتستقبل `onSelectTab` ومش عارفة مسارات؛ التحويل هنا في مكان واحد
 * عشان إضافة تبويب أو تغيير مسار ما تلمسش أي شاشة.
 */
fun routeForTab(tab: AppTab): String = when (tab) {
    AppTab.HOME -> AppRoutes.HOME
    AppTab.OPPORTUNITIES -> AppRoutes.OPPORTUNITIES
    AppTab.COMMUNITY -> AppRoutes.COMMUNITY
    AppTab.RECOMMENDATIONS -> AppRoutes.RECOMMENDATIONS
    AppTab.PROFILE -> AppRoutes.PROFILE
}

/**
 * الانتقال بين التبويبات.
 *
 * تلات حالات، وكل واحدة ليها مسار واضح:
 * 1. التبويب المطلوب هو الحالي: مفيش أي تنقّل (ما بيكرّرش الوجهة).
 * 2. التبويب المطلوب هو الرئيسية: `popBackStack(HOME)` — الرجوع للرئيسية معناه
 *    نفك اللي فوقها، مش تنقّل جديد. قبل كده كان بيعمل `navigate(HOME)` مع
 *    `restoreState = true`، والـ Navigation كان بيرجّع الـ back stack المحفوظ
 *    (اللي كان فيه شاشة الملف الشخصي) بدل ما يرجّع الرئيسية.
 * 3. أي تبويب تاني: `navigate` مع `popUpTo(HOME) { saveState = true }`،
 *    و[HOME] مضمون إنه موجود لأن التبويبات الخمسة جوه رسم [AppRoutes.MAIN]
 *    اللي بيبدأ بيه، و`restoreState` بيرجّع حالة التبويب اللي سيبته.
 *
 * النتيجة: الـ back من أي تبويب بيرجع للرئيسية، والـ back من الرئيسية بيخرج
 * من التطبيق، ومفيش نسخة مكرّرة من نفس التبويب.
 */
fun NavController.navigateToTab(tab: AppTab) {
    val route = routeForTab(tab)
    if (currentDestination?.route == route) return

    if (route == AppRoutes.HOME && popBackStack(AppRoutes.HOME, inclusive = false)) return

    navigate(route) {
        popUpTo(AppRoutes.HOME) {
            saveState = true
            inclusive = false
        }
        launchSingleTop = true
        restoreState = true
    }
}
