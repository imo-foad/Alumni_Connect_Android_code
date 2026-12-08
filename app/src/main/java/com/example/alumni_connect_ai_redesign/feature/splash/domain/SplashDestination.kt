package com.example.alumni_connect_ai_redesign.feature.splash.domain

import com.example.alumni_connect_ai_redesign.domain.model.SessionState

/**
 * الوجهة اللي شاشة البداية بتقررها بعد قراءة الجلسة.
 *
 * النوع ده مقصود إنه بعيد عن مسارات التنقّل: القرار قرار منتج (فيه جلسة ولا لأ)،
 * وتحويله لمسار بيحصل في طبقة `navigation` بس.
 */
enum class SplashDestination {
    /** مفيش جلسة صالحة — تسجيل الدخول. */
    SIGN_IN,

    /** فيه جلسة — المجتمع. */
    HOME
}

/**
 * قرار وجهة البداية من حالة الجلسة. دالة نقية بدون Android وبدون coroutines،
 * فبتتختبر على JVM مباشرة.
 *
 * [SessionState.RefreshRequired] بتروح لتسجيل الدخول في الوقت الحالي، لأن تجديد
 * التوكن لسه مش منفّذ: لو رحنا للمجتمع، أول طلب محمي هيفشل بـ 401. لما التجديد
 * يتنفّذ، الحالة دي هتتحوّل لـ [SplashDestination.HOME] بسطر واحد هنا.
 */
fun resolveStartDestination(session: SessionState): SplashDestination = when (session) {
    SessionState.SignedOut -> SplashDestination.SIGN_IN
    is SessionState.Authenticated -> SplashDestination.HOME
    is SessionState.RefreshRequired -> SplashDestination.SIGN_IN
}
