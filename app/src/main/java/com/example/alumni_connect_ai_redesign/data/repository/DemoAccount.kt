package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind

/**
 * الديمو فقط: آخر بريد اتسجّل بيه الدخول. FakeAuthRepository بتكتبه وFakeIdentityRepository
 * بتقرأه مرة واحدة عشان تختار الهوية الافتراضية. مفيش شاشة بتحدد دور، وفي الباك إند الحقيقي
 * الهوية الافتراضية بتيجي من الحساب نفسه (AccountEntryRepository) ومفيش الكلاس ده.
 *
 * القاعدة (على أجزاء البريد المفصولة بأي حاجة غير الحروف): dr / prof / faculty / doctor ← هيئة تدريس،
 * admin ← أدمن، company / hr ← شركة، student ← طالب، غير كده ← خريج.
 */
class DemoAccount {
    @Volatile
    private var email: String? = null

    fun signedInWith(email: String) {
        this.email = email
    }

    /** بيرجّع الهوية المطلوبة للبريد الأخير ويمسحه؛ null لو مفيش دخول جديد (الهوية الحالية تفضل). */
    fun takePreferredKind(): IdentityKind? {
        val current = email ?: return null
        email = null
        return kindFor(current)
    }

    companion object {
        fun kindFor(email: String): IdentityKind {
            val tokens = email.lowercase().split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
            fun starts(vararg prefixes: String) = tokens.any { t -> prefixes.any { t.startsWith(it) } }
            fun exact(vararg words: String) = tokens.any { it in words }
            return when {
                exact("dr", "prof") || starts("faculty", "doctor") -> IdentityKind.FACULTY
                starts("admin") -> IdentityKind.ADMIN
                exact("hr") || starts("company") -> IdentityKind.COMPANY
                starts("student") -> IdentityKind.STUDENT
                else -> IdentityKind.GRADUATE
            }
        }
    }
}
