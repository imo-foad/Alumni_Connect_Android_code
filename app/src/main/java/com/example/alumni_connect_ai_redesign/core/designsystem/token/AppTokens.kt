package com.example.alumni_connect_ai_redesign.core.designsystem.token

import androidx.compose.ui.graphics.Color

/**
 * ألوان التصميم اللي مش موجودة في لوحة التطبيق ([LocalAppPalette]).
 *
 * اللوحة فيها الألوان الأساسية (الحبر، الورق، الكارت، الحد، الأزرق، الأحمر)،
 * والسطور دي هي الحالات والتفاصيل اللي التصميم بيعرّفها بشكل مستقل:
 * البرتقالي (معلّق/درجة المطابقة)، الأخضر (مؤكّد/موثّق)، السماوي، والفواصل
 * الخفيفة `--line-2`، وألوان الكتابة فوق الكارت الغامق.
 *
 * كل قيمة هنا منقولة من `:root` أو من قاعدة المكوّن نفسها في مستند التصميم،
 * مش بالتقدير من صورة.
 */
object AppTokens {

    /** `--line-2` — فاصل الصفوف جوه الكروت. */
    val Line2 = Color(0xFFEAF0F6)

    /** `--paper-2` — خلفية الزر المقفول والمسار الفاضي. */
    val Paper2 = Color(0xFFE4EAF2)

    /** `--blue-bg` — خلفية اللافتات الهادئة وشارة المعلومات. */
    val BlueBg = Color(0xFFE9F2FA)

    /** `--brass` — البرتقالي الأساسي (درجة المطابقة، نقطة "معلّق"). */
    val Brass = Color(0xFFB0822C)

    /** `--brass-l` — البرتقالي الفاتح فوق الكارت الغامق. */
    val BrassLight = Color(0xFFE2C07A)

    /** نص شارة "معلّق": `#7E5F1D`. */
    val BrassText = Color(0xFF7E5F1D)

    /** حد شارة "معلّق": `rgba(155,118,41,.32)`. */
    val BrassBorder = Color(0x519B7629)

    /** خلفية شارة "معلّق": `rgba(155,118,41,.08)`. */
    val BrassBg = Color(0x149B7629)

    /** `--sage` — الأخضر (مؤكّد/موثّق). */
    val Sage = Color(0xFF1C7A5E)

    /** حد الشارة الخضراء: `rgba(43,106,91,.28)`. */
    val SageBorder = Color(0x472B6A5B)

    /** خلفية الشارة الخضراء: `rgba(43,106,91,.06)`. */
    val SageBg = Color(0x0F2B6A5B)

    /** `--clay` — الأحمر الترابي (خطأ/مرفوض). */
    val Clay = Color(0xFFBE4A30)

    /** `--sky` — السماوي (نقطة معلومات). */
    val Sky = Color(0xFF2C6E9E)

    /** حد الشارة الحمراء: `rgba(162,77,56,.28)`. */
    val ClayBorder = Color(0x47A24D38)

    /** خلفية الشارة الحمراء: `rgba(162,77,56,.06)`. */
    val ClayBg = Color(0x0FA24D38)

    /** حد الشارة الزرقاء: `rgba(30,90,153,.28)`. */
    val BlueBorder = Color(0x471E5A99)

    /** نص الكارت الغامق `.card.ink` — `#EFF4FA`. */
    val InkOnDark = Color(0xFFEFF4FA)

    /** نص خفيف فوق الغامق: `rgba(245,241,230,.62)`. */
    val OnInk62 = Color(0x9EF5F1E6)

    /** نص خفيف فوق الغامق: `rgba(245,241,230,.55)`. */
    val OnInk55 = Color(0x8CF5F1E6)

    /** نص خفيف فوق الغامق: `rgba(245,241,230,.50)`. */
    val OnInk50 = Color(0x80F5F1E6)

    /** حد فوق الغامق: `rgba(245,241,230,.28)`. */
    val OnInk28 = Color(0x47F5F1E6)

    /** مسار التقدّم فوق الغامق: `rgba(245,241,230,.20)`. */
    val OnInk20 = Color(0x33F5F1E6)

    /** نص اللافتة الزرقاء `.banner` — `#274A6B`. */
    val BannerInk = Color(0xFF274A6B)

    /** حد اللافتة الزرقاء: `rgba(30,90,153,.22)`. */
    val BannerBorder = Color(0x381E5A99)

    /** خلفية صورة الطالب — `#E2DACA`. */
    val AvatarStudent = Color(0xFFE2DACA)

    /** خلفية صورة البرنامج — `#EDE6D6`. */
    val AvatarProgram = Color(0xFFEDE6D6)

    /** `#D8E4F0` — أول تدرّج رمزي في مجموعات الصور الرمزية (الإطار ٢٣). */
    val AvatarSoft = Color(0xFFD8E4F0)

    /** `#C6D6E6` — التدرّج التاني في نفس المجموعة. */
    val AvatarSoftAlt = Color(0xFFC6D6E6)

    /** بداية تدرّج بطاقة الإنجاز `.feat` (١٣٥ درجة). */
    val FeatStart = Color(0xFF123A63)

    /** وسط تدرّج `.feat` عند ٥٥٪. */
    val FeatMiddle = Color(0xFF1E5A99)

    /** نهاية تدرّج `.feat`. */
    val FeatEnd = Color(0xFF2E7FBF)

    /** نص `.feat` الأساسي `#EAF3FB`. */
    val OnFeat = Color(0xFFEAF3FB)
}
